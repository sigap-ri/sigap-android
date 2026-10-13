package id.sigapri.designsystem.catalog

import androidx.compose.ui.test.junit4.v2.createComposeRule
import id.sigapri.designsystem.testing.SnapVariant
import id.sigapri.designsystem.testing.auditSemantics
import id.sigapri.designsystem.testing.setSigapContent
import id.sigapri.designsystem.testing.snap
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Katalog komponen Tahap 2: setiap seksi direkam dalam empat varian (terang, gelap, fontScale 1,3 dan 2,0) dan
 * diaudit semantics-nya (target sentuh ≥ 48 dp, teks ≥ 12 sp, judul ≤ 22 sp, tanpa label meluber/teks terpotong).
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h3000dp-xxhdpi")
class ComponentCatalogTest(private val section: String, private val variant: SnapVariant) {

    companion object {
        // Dipanggil runner parameterized lewat refleksi.
        @Suppress("unused")
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}_{1}")
        fun params(): List<Array<Any>> =
            ComponentCatalogSections.flatMap { (name, _) -> SnapVariant.entries.map { arrayOf(name, it) } }
    }

    @get:Rule
    val compose = createComposeRule()

    private val content get() = ComponentCatalogSections.first { it.first == section }.second

    @Test
    fun screenshot() = compose.snap("komponen_$section", variant) { content() }

    @Test
    fun aturanAksesibilitas() {
        compose.setSigapContent(variant) { content() }
        val problems = compose.auditSemantics("$section/${variant.suffix}")
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }
}
