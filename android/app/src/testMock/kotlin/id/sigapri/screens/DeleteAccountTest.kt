package id.sigapri.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import id.sigapri.designsystem.testing.SnapVariant
import id.sigapri.designsystem.testing.auditSemantics
import id.sigapri.designsystem.testing.setSigapContent
import id.sigapri.designsystem.testing.snap
import id.sigapri.feature.profile.ProfileActions
import id.sigapri.feature.profile.ProfileScreen
import id.sigapri.feature.profile.ProfileSheet
import id.sigapri.feature.profile.ProfileUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * "Hapus akun" di Profil (V30, kebijakan Google Play). Bukan dari design dan bukan id FLOWS — pola lembar konfirmasi
 * "Keluar" (docs/visual-diff.md), jadi diuji di sini, bukan di [ScreenCases].
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class DeleteAccountTest {
    @get:Rule
    val compose = createComposeRule()

    private var deletes = 0
    private val signedIn = ScreenFixtures.profile()

    @Test
    fun barisHapusAkun_membukaKonfirmasi_laluMemanggilHapus() {
        compose.setSigapContent(SnapVariant.Light, padded = false) { ProfileScreen(signedIn, ProfileActions(onDeleteAccount = { deletes++ })) }

        compose.onNodeWithText("Hapus akun").performScrollTo().performClick()
        compose.onNodeWithText("Hapus akun?").assertIsDisplayed()
        compose.onNodeWithText("Laporan yang belum terkirim di HP ini ikut dihapus.", substring = true).assertIsDisplayed()
        assertEquals("belum dihapus sebelum dikonfirmasi", 0, deletes)

        compose.onAllNodesWithText("Hapus akun")[1].performClick()
        assertEquals(1, deletes)
    }

    @Test
    fun tamuTidakMelihatHapusAkun() {
        compose.setSigapContent(SnapVariant.Light, padded = false) {
            ProfileScreen(ProfileUiState(profile = null, signedIn = false, version = "0.1.0"), ProfileActions())
        }
        assertTrue(compose.onAllNodes(hasText("Hapus akun")).fetchSemanticsNodes().isEmpty())
    }

    @Test fun screenshotTerang() = compose.snap("layar_profile-delete", SnapVariant.Light, padded = false) { DeleteSheetOpen() }

    @Test fun screenshotGelap() = compose.snap("layar_profile-delete", SnapVariant.Dark, padded = false) { DeleteSheetOpen() }

    @Test fun aturanAksesibilitas() = audit(SnapVariant.Light)

    @Test fun aturanAksesibilitasSkala13() = audit(SnapVariant.Font13)

    @Test fun aturanAksesibilitasSkala2() = audit(SnapVariant.Font20)

    @Composable
    private fun DeleteSheetOpen() = ProfileScreen(signedIn, ProfileActions(), initialSheet = ProfileSheet.DeleteAccount)

    private fun audit(v: SnapVariant) {
        compose.setSigapContent(v, padded = false) { DeleteSheetOpen() }
        val problems = compose.auditSemantics("profile-delete/${v.suffix}")
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }
}
