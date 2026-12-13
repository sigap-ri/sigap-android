package id.sigapri.screens

import id.sigapri.core.model.SigapJson
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Cakupan FLOWS (prototype.jsx → tools/inventory/out/flows.json): ke-66 id punya layar View system ([ScreenCases]), atau — untuk yang bukan layar aplikasi — uji yang mencakupnya ([NonScreenFlows]).
 */
class FlowCoverageTest {
    private val ids: List<String> by lazy {
        val json = requireNotNull(javaClass.classLoader?.getResource("flows.json")).readText(Charsets.UTF_8)
        SigapJson.parseToJsonElement(json).jsonArray
            .map { it.jsonObject }
            .flatMap { f -> f["items"]!!.jsonArray.map { it.jsonObject["id"]!!.jsonPrimitive.content } }
    }

    @Test
    fun setiapIdFlowsPunyaKasusLayarAtauUji() {
        assertEquals(66, ids.size)
        assertEquals("Id FLOWS ganda", ids.size, ids.toSet().size)
        assertEquals("Id FLOWS tanpa kasus layar", emptyList<String>(), ids.filterNot { it in ScreenCases || it in NonScreenFlows })
        assertEquals("Kasus layar tanpa id FLOWS", emptyList<String>(), ScreenCases.keys.filterNot { it in ids })
        assertEquals("Id bukan-layar tanpa id FLOWS", emptyList<String>(), NonScreenFlows.keys.filterNot { it in ids })
        assertTrue("Id bukan-layar juga punya kasus layar", NonScreenFlows.keys.none { it in ScreenCases })
    }

    @Test
    fun kelasLayarAda() {
        // Setiap id menunjuk Activity / Fragment / sheet View system yang benar-benar ada (CLAUDE.md #31).
        val missing = ScreenCases.filterValues { runCatching { Class.forName(it) }.isFailure }
        assertTrue("Kelas layar tidak ditemukan: $missing", missing.isEmpty())
    }

    @Test
    fun ujiUntukIdBukanLayarAda() {
        NonScreenFlows.forEach { (id, test) ->
            val cls = runCatching { Class.forName(test) }.getOrNull()
            assertTrue("$id: kelas uji $test tidak ditemukan", cls != null && cls.methods.any { m -> m.isAnnotationPresent(Test::class.java) })
        }
    }
}
