package id.sigapri.prod.auth

import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.AuthSession
import id.sigapri.core.data.remote.OtpChannel
import id.sigapri.prod.net.ApiClient
import id.sigapri.prod.net.ApiRequest
import id.sigapri.prod.net.HttpTransport
import id.sigapri.prod.net.decode
import id.sigapri.prod.net.jsonBody
import id.sigapri.prod.net.orThrow
import io.ktor.http.HttpMethod
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import java.io.IOException

/**
 * Masuk warga dengan nomor HP + OTP ke backend NestJS (V1–V4) dan hapus akun (V30). Kode salah, kedaluwarsa, atau
 * dikunci → `BackendException` (`otp_invalid`, `otp_expired`, `locked`); jaringan → `IOException`.
 * [deviceName] (mis. "Pixel 8") membantu pengguna mengenali sesi perangkatnya.
 */
class RestAuth(
    private val transport: HttpTransport,
    private val api: ApiClient,
    private val sessions: SessionManager,
    private val deviceName: String,
) : AuthBackend {
    override val session: StateFlow<AuthSession?> = sessions.session

    override suspend fun requestOtp(phone: String, channel: OtpChannel) {
        val body = OtpRequestBody(phone, channel.name.lowercase())
        transport.execute(ApiRequest(HttpMethod.Post, "/v1/auth/otp/request", body = jsonBody(OtpRequestBody.serializer(), body))).orThrow()
    }

    override suspend fun confirmOtp(phone: String, code: String): AuthSession {
        val body = OtpConfirmBody(phone, code, deviceName.take(DEVICE_NAME_MAX).ifBlank { null })
        val result = transport.execute(ApiRequest(HttpMethod.Post, "/v1/auth/otp/confirm", body = jsonBody(OtpConfirmBody.serializer(), body)))
            .orThrow()
            .decode(SignInResult.serializer())
        sessions.start(result.user.id, result.user.phone, TokenPair(result.accessToken, result.refreshToken, result.expiresIn))
        return AuthSession(result.user.id, result.user.phone)
    }

    /** Sesi lokal dihapus dulu; pencabutan di server sebaik mungkin (offline → refresh token kedaluwarsa sendiri). */
    override suspend fun signOut() {
        val refreshToken = sessions.refreshToken() ?: return
        sessions.end()
        try {
            transport.execute(ApiRequest(HttpMethod.Post, "/v1/auth/sign-out", body = jsonBody(SignOutBody.serializer(), SignOutBody(refreshToken))))
        } catch (e: IOException) {
            // Tidak terjangkau: tidak apa-apa, HP ini sudah tidak menyimpan token.
        }
    }

    override suspend fun deleteAccount() {
        api.signedIn(ApiRequest(HttpMethod.Delete, "/v1/me"))
        sessions.end()
    }

    @Serializable
    private data class OtpRequestBody(val phone: String, val channel: String)

    @Serializable
    private data class OtpConfirmBody(val phone: String, val code: String, val deviceName: String?)

    @Serializable
    private data class SignOutBody(val refreshToken: String)

    @Serializable
    private data class SignInResult(val accessToken: String, val refreshToken: String, val expiresIn: Int, val user: SignedInUser)

    @Serializable
    private data class SignedInUser(val id: String, val phone: String)

    private companion object {
        /** `device_name` maks 60 karakter (V2). */
        const val DEVICE_NAME_MAX = 60
    }
}
