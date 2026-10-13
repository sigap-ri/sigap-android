package id.sigapri.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import id.sigapri.core.model.StillHappeningAnswer
import id.sigapri.designsystem.testing.SnapVariant
import id.sigapri.designsystem.testing.auditSemantics
import id.sigapri.designsystem.testing.setSigapContent
import id.sigapri.feature.home.StillHappeningSheet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import id.sigapri.screens.ScreenFixtures as F

/**
 * Pengingat "Masih terjadi?" untuk pelapor tiap 3 jam (Keputusan tambahan #22, 2026-10-11): sheet yang sama dengan id
 * FLOWS `still-happening`, dengan kalimat untuk pelapor. Bukan id FLOWS, jadi tidak ada di [ScreenCases].
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class ReporterReminderTest {
    @get:Rule
    val compose = createComposeRule()

    private val item = F.items().first { it.incident.slug == "slide-ciliwung" }
    private var answer: StillHappeningAnswer? = null

    private fun show(v: SnapVariant) = compose.setSigapContent(v, padded = false) {
        Box(Modifier.fillMaxSize()) { StillHappeningSheet(item.incident, null, F.ANCHOR, asReporter = true) { answer = it } }
    }

    @Test
    fun kalimatPelaporDanJawabanSelesai() {
        show(SnapVariant.Light)
        compose.onNodeWithText("Kamu melaporkan kejadian ini", substring = true).assertIsDisplayed()
        compose.onNodeWithText("dikirim setiap 3 jam", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Sudah selesai").performClick()
        assertEquals(StillHappeningAnswer.NO, answer)
    }

    @Test fun aturanAksesibilitas() = audit(SnapVariant.Light)

    @Test fun aturanAksesibilitasSkala2() = audit(SnapVariant.Font20)

    private fun audit(v: SnapVariant) {
        show(v)
        val problems = compose.auditSemantics("still-reporter/${v.suffix}")
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }
}
