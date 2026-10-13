package id.sigapri.designsystem.catalog

import id.sigapri.designsystem.theme.CssTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Gerbang Tahap 2: setiap komponen di design/components punya padanan Compose bernama SAMA
 * (CLAUDE.md » Cara kerja), dan setiap padanan muncul di katalog komponen.
 */
class ComponentCoverageTest {
    private val repo = CssTokens.repoRoot()
    private val designNames = File(repo, "design/components").walkTopDown()
        .filter { it.name.endsWith(".d.ts") }
        .map { it.name.removeSuffix(".d.ts") }
        .toSortedSet()
    private val kotlinSources = File(repo, "android/designsystem/src/main/kotlin").walkTopDown()
        .filter { it.extension == "kt" }
        .toList()
    private val allKotlin = kotlinSources.joinToString("\n") { it.readText() }

    @Test
    fun setiapKomponenDesignAdaPadananCompose() {
        assertEquals("jumlah komponen di design/components", 46, designNames.size)
        val missing = designNames.filterNot { Regex("""@Composable\s+(?:internal\s+)?fun\s+$it\s*\(""").containsMatchIn(allKotlin) }
        assertTrue("Komponen tanpa padanan Compose: $missing", missing.isEmpty())
    }

    @Test
    fun setiapKomponenMunculDiKatalog() {
        val catalog = File(repo, "android/designsystem/src/main/kotlin/id/sigapri/designsystem/catalog").walkTopDown()
            .filter { it.extension == "kt" }.joinToString("\n") { it.readText() }
        val absent = designNames.filterNot { Regex("""\b$it\s*[({]""").containsMatchIn(catalog) }
        assertTrue("Komponen tidak ditampilkan di katalog: $absent", absent.isEmpty())
    }
}
