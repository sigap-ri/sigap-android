package id.sigapri.designsystem.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

/**
 * Setiap token di design/tokens/(*.css) harus identik dengan resource XML hasil tools/tokens/gen-tokens.mjs:
 * `values/colors.xml` (terang), `values-night/colors.xml` (gelap), `values/dimens.xml`, `values/integers.xml`
 * (CLAUDE.md #31 — UI View system memakai resource, bukan tabel Kotlin Compose).
 */
class TokenParityTest {
    private val css = CssTokens.load()
    private val res = File(CssTokens.repoRoot(), "android/designsystem/src/main/res")

    private fun values(file: String, tag: String): Map<String, String> =
        Regex("""<$tag name="([^"]+)">([^<]+)</$tag>""").findAll(File(res, file).readText())
            .associate { it.groupValues[1] to it.groupValues[2].trim() }

    /** `--brand-800` → `sigap_brand_800`. */
    private fun resName(token: String) = "sigap_" + token.removePrefix("--").replace('-', '_')

    private fun argbOf(hex: String): Long {
        val h = hex.removePrefix("#")
        return if (h.length == 6) 0xFF000000L or h.toLong(16) else h.toLong(16)
    }

    @Test
    fun warnaTerangDanGelapIdentik() {
        listOf(
            Triple("terang", css.light, values("values/colors.xml", "color")),
            Triple("gelap", css.dark, values("values-night/colors.xml", "color")),
        ).forEach { (theme, source, xml) ->
            source.forEach { (name, value) ->
                val expected = CssTokens.argb(value) ?: return@forEach
                val key = resName(name)
                if (key !in xml) return@forEach // token khusus logo/peta yang tidak dipakai UI View
                val actual = argbOf(xml.getValue(key))
                val rgbOk = (expected and 0xFFFFFF) == (actual and 0xFFFFFF)
                val alphaOk = abs((expected ushr 24) - (actual ushr 24)) <= 1
                assertTrue("$theme $name: CSS $value ≠ XML ${xml.getValue(key)}", rgbOk && alphaOk)
            }
            assertEquals("jumlah warna $theme di XML", 96, xml.size)
        }
    }

    @Test
    fun setiapWarnaXmlPunyaSumberCss() {
        val names = css.light.keys.map(::resName).toSet()
        val orphan = values("values/colors.xml", "color").keys - names
        assertTrue("Warna XML tanpa token CSS: $orphan", orphan.isEmpty())
    }

    @Test
    fun dimensiDanDurasiIdentik() {
        values("values/dimens.xml", "dimen").forEach { (k, v) ->
            val token = css.light.entries.firstOrNull { resName(it.key) == k } ?: return@forEach
            val num = v.removeSuffix("dp").removeSuffix("sp").toFloat()
            assertEquals(k, CssTokens.px(token.value), num, 0f)
        }
        values("values/integers.xml", "integer").forEach { (k, v) ->
            val token = css.light.entries.first { resName(it.key) == k }
            assertEquals(k, token.value.removeSuffix("ms").toInt(), v.toInt())
        }
    }

    @Test
    fun aliasGelapDihitungDiBloknya() {
        val dark = values("values-night/colors.xml", "color")
        val light = values("values/colors.xml", "color")
        // Alias diulang di blok gelap sehingga memakai nilai dasar gelap (catatan colors.css).
        assertEquals(dark.getValue("sigap_paper"), dark.getValue("sigap_surface_app"))
        assertEquals(dark.getValue("sigap_brand_800"), dark.getValue("sigap_action_primary"))
        // on-action berbalik gelap di mode gelap (README: jangan tulis #FFFFFF di atas warna aksi).
        assertEquals(0xFF000000L, argbOf(dark.getValue("sigap_on_action")))
        assertEquals(0xFFFFFFFFL, argbOf(light.getValue("sigap_on_action")))
    }
}
