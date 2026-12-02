package id.sigapri.prod

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.AuthSession
import id.sigapri.core.data.remote.OtpChannel
import id.sigapri.core.notifications.PushContentBuilder
import id.sigapri.core.notifications.PushTarget
import id.sigapri.prod.api.UserApi
import id.sigapri.prod.auth.EncryptedTokenStore
import id.sigapri.prod.auth.StoredSession
import id.sigapri.prod.auth.TokenCipher
import id.sigapri.prod.push.PushPayload
import id.sigapri.prod.push.PushTokenSync
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException

/** Push FCM (payload data dari backend, pendaftaran token V5) dan penyimpanan sesi terenkripsi. */
@RunWith(RobolectricTestRunner::class)
class PushAndTokenStoreTest {

    @Test
    fun payload_isServerNotification_builtWithoutAnyAiText() {
        val data = mapOf(
            PushPayload.KEY to """{"id":"n-1","type":"official_update","incident_id":"inc-1","status":"active","agency":"BPBD DKI Jakarta",
                "title":"Update resmi: Banjir Jl. Jatinegara Barat","body":"Posko GOR Jatinegara buka 24 jam.","created_at":"2026-10-03T07:05:00Z"}""",
        )

        val content = PushContentBuilder.build(PushPayload.parse(data)!!)

        assertEquals("Resmi · BPBD DKI Jakarta", content.title)
        assertEquals("Banjir Jl. Jatinegara Barat: Posko GOR Jatinegara buka 24 jam.", content.text)
        assertEquals(PushTarget.Incident("inc-1"), content.target)
        assertFalse(content.text.orEmpty().contains("SIGAP AI"))
    }

    @Test
    fun payload_missingOrBroken_isIgnored() {
        assertNull(PushPayload.parse(emptyMap()))
        assertNull(PushPayload.parse(mapOf(PushPayload.KEY to "{rusak")))
    }

    @Test
    fun tokenSync_registersOnSignIn_sendsTokensOnlyWhileSignedIn() = runBlocking<Unit> {
        val server = FakeServer()
        server.handler = { noContent() }
        val auth = FakeSessionAuth()
        var registrations = 0
        lateinit var sync: PushTokenSync
        // FCM tiruan: setiap pendaftaran berbalas token lewat onRegistered, seperti SigapMessagingService.
        sync = PushTokenSync(auth, UserApi(server.api), enabled = true, requestRegistration = {
            registrations++
            sync.onRegistered("fcm-awal")
        })

        sync.start()
        delay(100)
        assertEquals("tamu: belum mendaftar", 0, registrations)

        auth.state.value = AuthSession("user-1", "+6281234567890")
        awaitCalls(server, 1)
        sync.onRegistered("fcm-baru")
        awaitCalls(server, 2)

        auth.state.value = null
        sync.onRegistered("fcm-tamu")
        delay(100)
        assertEquals("token baru saat keluar tidak dikirim", 2, server.calls.size)

        auth.state.value = AuthSession("user-2", "+6281234567891")
        awaitCalls(server, 3)

        assertEquals(listOf("fcm-awal", "fcm-baru", "fcm-tamu"), server.calls.map { it.json.str("token") })
        assertEquals("akun kedua memakai token terakhir tanpa mendaftar ulang", 1, registrations)
    }

    @Test
    fun tokenSync_serverRejection_doesNotStopLaterRegistrations() = runBlocking<Unit> {
        val server = FakeServer()
        var reject = true
        server.handler = { if (reject) apiError(400, "invalid_request") else noContent() }
        val auth = FakeSessionAuth()
        lateinit var sync: PushTokenSync
        sync = PushTokenSync(auth, UserApi(server.api), enabled = true, requestRegistration = { sync.onRegistered("fcm-1") })
        sync.start()

        auth.state.value = AuthSession("user-1", "+6281234567890")
        awaitCalls(server, 1)
        reject = false
        auth.state.value = null
        auth.state.value = AuthSession("user-2", "+6281234567891")

        awaitCalls(server, 2)
        assertEquals("pengamatan sesi tetap hidup setelah ditolak server", 2, server.calls.count { it.path == "/v1/me/push-token" })
    }

    @Test
    fun tokenSync_registrationFailure_isSwallowed() = runBlocking<Unit> {
        val server = FakeServer()
        server.handler = { noContent() }
        val auth = FakeSessionAuth()
        val sync = PushTokenSync(auth, UserApi(server.api), enabled = true, requestRegistration = {
            throw IOException("Play Services tidak tersedia")
        })
        sync.start()

        auth.state.value = AuthSession("user-1", "+6281234567890")
        delay(100)
        sync.onRegistered("fcm-belakangan")

        awaitCalls(server, 1)
        assertEquals("fcm-belakangan", server.calls.single().json.str("token"))
    }

    @Test
    fun tokenStore_persistsOnlyCiphertext_andCorruptDataMeansSignedOut() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = EncryptedTokenStore(context, ReversingCipher)
        val session = StoredSession("user-1", "+6281234567890", "access-rahasia", "refresh-rahasia")

        store.save(session)

        val raw = context.getSharedPreferences("sigap_session", Context.MODE_PRIVATE).all.values.joinToString()
        assertFalse("token & nomor HP tidak tersimpan polos", raw.contains("rahasia") || raw.contains("81234567890"))
        assertEquals(session, EncryptedTokenStore(context, ReversingCipher).load())

        context.getSharedPreferences("sigap_session", Context.MODE_PRIVATE).edit().putString("session", "bukan-base64!").commit()
        assertNull(EncryptedTokenStore(context, ReversingCipher).load())
        assertTrue("isi rusak dibuang", context.getSharedPreferences("sigap_session", Context.MODE_PRIVATE).all.isEmpty())

        store.save(session)
        store.save(null)
        assertNull(store.load())
    }

    private suspend fun awaitCalls(server: FakeServer, count: Int) = withTimeout(5_000) {
        while (server.calls.size < count) delay(10)
    }

    /** Pengganti Android Keystore di JVM (Robolectric tidak menyediakannya): membalik byte + penanda. */
    private object ReversingCipher : TokenCipher {
        override fun encrypt(plain: ByteArray): ByteArray = byteArrayOf(MARK) + plain.reversedArray()
        override fun decrypt(sealed: ByteArray): ByteArray {
            require(sealed.firstOrNull() == MARK) { "bukan hasil enkripsi" }
            return sealed.copyOfRange(1, sealed.size).reversedArray()
        }
        private const val MARK: Byte = 0x5A
    }

    private class FakeSessionAuth : AuthBackend {
        val state = MutableStateFlow<AuthSession?>(null)
        override val session = state
        override suspend fun requestOtp(phone: String, channel: OtpChannel) = Unit
        override suspend fun confirmOtp(phone: String, code: String): AuthSession = throw UnsupportedOperationException()
        override suspend fun signOut() = Unit
        override suspend fun deleteAccount() = Unit
    }
}
