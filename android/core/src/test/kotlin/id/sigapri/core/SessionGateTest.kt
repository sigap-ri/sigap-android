package id.sigapri.core

import androidx.test.ext.junit.runners.AndroidJUnit4
import id.sigapri.core.data.fake.FakeAuth
import id.sigapri.core.data.fake.FakeBackend
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.SessionGatedUserBackend
import id.sigapri.core.platform.NetworkSimulator
import id.sigapri.core.testing.MemorySessionStore
import id.sigapri.core.testing.FakeClock
import id.sigapri.core.testing.RepoFixtureSource
import id.sigapri.core.testing.SequentialIds
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

/** Tamu ("Lihat peta tanpa masuk"): tanpa data akun; setelah masuk data akun tersedia (mock = prod). */
@RunWith(AndroidJUnit4::class)
class SessionGateTest {
    private val network = NetworkSimulator()
    private val fake = FakeBackend(RepoFixtureSource(), FakeClock(), network)
    private val auth = FakeAuth(network, MemorySessionStore(), SequentialIds())
    private val users = SessionGatedUserBackend(fake, auth)

    @Test
    fun tamuTanpaDataAkunDanTidakBisaMenulis() = runTest {
        assertTrue(users.watchAreas().isEmpty())
        assertTrue(users.notifications().isEmpty())
        assertNull(users.agencyApplication())
        // Data perangkat & publik tetap tersedia.
        assertTrue(users.recentSearches().isNotEmpty())
        for (block in listOf<suspend () -> Unit>({ users.profile() }, { users.saveDisplayName("Rina S.") }, { users.markNotificationsRead(listOf("x")) })) {
            try {
                block()
                fail("tamu harus ditolak")
            } catch (e: BackendException) {
                assertEquals(SessionGatedUserBackend.UNAUTHENTICATED, e.code)
            }
        }
    }

    @Test
    fun setelahMasukDataAkunTersedia() = runTest {
        auth.signIn("rina@contoh.id", "rahasia123")
        assertEquals(fake.watchAreas().size, users.watchAreas().size)
        assertTrue(users.notifications().isNotEmpty())
        assertEquals("Rina Saraswati", users.profile().displayName)
        auth.signOut()
        assertTrue(users.watchAreas().isEmpty())
    }
}
