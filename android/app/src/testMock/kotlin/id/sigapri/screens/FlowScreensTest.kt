package id.sigapri.screens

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
 * Setiap id FLOWS yang sudah dibangun ([ScreenCases]) direkam terang + gelap (layar terpadat juga skala font 1,3) di
 * frame 360×800 dp, lalu diaudit (sentuh ≥ 48 dp, teks ≥ 12 sp, judul ≤ 22 sp, tanpa teks terpotong/kata patah) pada
 * skala 1,0/1,3 dan 2,0. Peta memakai [id.sigapri.map.StaticMapRenderer] (MapLibre diverifikasi di emulator).
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class FlowScreensTest(private val screen: String, private val variant: SnapVariant) {

    companion object {
        // Dipanggil runner parameterized lewat refleksi.
        @Suppress("unused")
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}_{1}")
        fun params(): List<Array<Any>> = ScreenCases.keys.flatMap { id ->
            val variants = if (id in DenseScreens) listOf(SnapVariant.Light, SnapVariant.Dark, SnapVariant.Font13) else listOf(SnapVariant.Light, SnapVariant.Dark)
            variants.map { arrayOf(id, it) }
        }
    }

    @get:Rule
    val compose = createComposeRule()

    private val content get() = ScreenCases.getValue(screen)

    @Test
    fun screenshot() = compose.snap("layar_$screen", variant, padded = false) { content() }

    @Test
    fun aturanAksesibilitas() {
        // Mode gelap tidak mengubah tata letak; audit pada terang dan skala font.
        if (variant == SnapVariant.Dark) return
        compose.setSigapContent(variant, padded = false) { content() }
        val problems = compose.auditSemantics("$screen/${variant.suffix}")
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    /** Skala font 2,0 (guidelines/accessibility.html) untuk semua layar — audit saja, sekali per layar. */
    @Test
    fun aturanAksesibilitasSkala2() {
        if (variant != SnapVariant.Light) return
        compose.setSigapContent(SnapVariant.Font20, padded = false) { content() }
        val problems = compose.auditSemantics("$screen/font20")
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }
}
