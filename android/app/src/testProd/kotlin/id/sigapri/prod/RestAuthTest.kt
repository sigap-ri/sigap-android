package id.sigapri.prod

import id.sigapri.core.data.remote.AuthSession
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.OtpChannel
import id.sigapri.prod.auth.RestAuth
import io.ktor.http.HttpMethod
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.net.UnknownHostException

/** Masuk OTP (V1–V2), keluar (V4), hapus akun (V30). */
class RestAuthTest {
    private val phone = "+6281234567890"

    @Test
    fun otp_wrongCodeIsRejected_rightCodeStartsEncryptedSession() = runBlocking<Unit> {
        val server = FakeServer(session = null)
        val auth = RestAuth(server.transport, server.api, server.sessions, deviceName = "Pixel Uji")
        server.handler = { call ->
            when (call.path) {
                "/v1/auth/otp/request" -> noContent()
                "/v1/auth/otp/confirm" -> if (call.json.str("code") == "000000") {
                    apiError(422, "otp_invalid", "Kode salah.")
                } else {
                    json("""{"access_token":"access-9","refresh_token":"refresh-9","expires_in":900,"user":{"id":"user-9","phone":"$phone"}}""")
                }
                else -> throw AssertionError(call.path)
            }
        }

        auth.requestOtp(phone, OtpChannel.WHATSAPP)
        val request = server.last("/v1/auth/otp/request").json
        assertEquals(phone, request.str("phone"))
        assertEquals("whatsapp", request.str("channel"))

        assertEquals("otp_invalid", assertThrows<BackendException> { auth.confirmOtp(phone, "000000") }.code)
        assertNull(auth.session.value)

        val session = auth.confirmOtp(phone, "482193")

        assertEquals(AuthSession("user-9", phone), session)
        assertEquals(session, auth.session.value)
        assertEquals("refresh-9", server.store.stored?.refreshToken)
        assertEquals("Pixel Uji", server.last("/v1/auth/otp/confirm").json.str("device_name"))
        assertNull("permintaan masuk tanpa token", server.last("/v1/auth/otp/confirm").bearer)
    }

    @Test
    fun signOut_clearsDeviceEvenWhenServerUnreachable() = runBlocking<Unit> {
        val server = FakeServer()
        val auth = RestAuth(server.transport, server.api, server.sessions, deviceName = "")
        server.handler = { throw UnknownHostException("api.sigap.uji") }

        auth.signOut()

        assertNull(auth.session.value)
        assertNull(server.store.stored)
        assertEquals("refresh-1", server.last("/v1/auth/sign-out").json.str("refresh_token"))
    }

    @Test
    fun deleteAccount_deletesOnServerThenEndsSession_officerAccountIsKept() = runBlocking<Unit> {
        val server = FakeServer()
        val auth = RestAuth(server.transport, server.api, server.sessions, deviceName = "")
        server.handler = { apiError(409, "officer_account", "Akun instansi aktif dinonaktifkan admin lebih dulu.") }

        assertEquals("officer_account", assertThrows<BackendException> { auth.deleteAccount() }.code)
        assertEquals("sesi tetap bila server menolak", "user-1", auth.session.value?.userId)

        server.handler = { noContent() }
        auth.deleteAccount()

        val delete = server.last("/v1/me")
        assertEquals(HttpMethod.Delete, delete.method)
        assertEquals("access-1", delete.bearer)
        assertNull(auth.session.value)
        assertNull(server.store.stored)
    }
}
