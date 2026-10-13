package id.sigapri.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import id.sigapri.designsystem.testing.SnapVariant
import id.sigapri.designsystem.testing.auditSemantics
import id.sigapri.designsystem.testing.setSigapContent
import id.sigapri.feature.profile.ProfileActions
import id.sigapri.feature.profile.ProfileScreen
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
 * Profil tamu (temuan smoke test emulator): ajakan masuk dengan copy layar Masuk; tanpa data akun, Area Pantau,
 * notifikasi, dan tombol keluar (docs/visual-diff.md V57). Bukan id FLOWS, jadi tidak ada di [ScreenCases].
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class GuestProfileTest {
    @get:Rule
    val compose = createComposeRule()

    private var signIns = 0
    private val guest = ProfileUiState(profile = null, signedIn = false, version = "0.1.0")

    @Test
    fun tamuMelihatAjakanMasukTanpaBarisAkun() {
        compose.setSigapContent(SnapVariant.Light, padded = false) { ProfileScreen(guest, ProfileActions(onSignIn = { signIns++ })) }
        compose.onNodeWithText("Masuk dengan nomor HP").assertIsDisplayed()
        compose.onNodeWithText("Masuk").performClick()
        assertEquals(1, signIns)
        // "Area Pantau" tetap ada di navigasi bawah; yang hilang baris pengaturan akun.
        listOf("Keluar", "Notifikasi", "Nama tampilan", "Kontribusi kamu").forEach { label ->
            assertTrue("$label tidak boleh tampil untuk tamu", compose.onAllNodes(hasText(label)).fetchSemanticsNodes().isEmpty())
        }
        compose.onNodeWithText("Kebijakan privasi").performScrollTo().assertIsDisplayed()
    }

    @Test fun aturanAksesibilitasTamu() = audit(SnapVariant.Light)

    @Test fun aturanAksesibilitasTamuSkala13() = audit(SnapVariant.Font13)

    @Test fun aturanAksesibilitasTamuSkala2() = audit(SnapVariant.Font20)

    private fun audit(v: SnapVariant) {
        compose.setSigapContent(v, padded = false) { ProfileScreen(guest, ProfileActions()) }
        val problems = compose.auditSemantics("profile-guest/${v.suffix}")
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }
}
