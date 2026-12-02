package id.sigapri.prod.auth

import id.sigapri.core.data.remote.AuthSession
import id.sigapri.prod.net.ApiRequest
import id.sigapri.prod.net.HttpFailures
import id.sigapri.prod.net.HttpTransport
import id.sigapri.prod.net.TokenProvider
import id.sigapri.prod.net.decode
import id.sigapri.prod.net.jsonBody
import io.ktor.http.HttpMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

/**
 * Pemilik sesi warga di HP: token tersimpan ([TokenStore]), status masuk untuk UI ([session]), dan perpanjangan token
 * akses lewat V3. Perpanjangan berjalan satu-satu (single-flight): refresh token sekali pakai, jadi dua permintaan yang
 * sama-sama kena 401 tidak boleh memakai refresh token yang sama — yang kedua akan dianggap pencurian oleh server.
 */
class SessionManager(private val transport: HttpTransport, private val store: TokenStore) : TokenProvider {
    private val refreshLock = Mutex()
    @Volatile private var current: StoredSession? = store.load()
    private val _session = MutableStateFlow(current?.toAuthSession())
    val session: StateFlow<AuthSession?> = _session.asStateFlow()

    override fun accessToken(): String? = current?.accessToken

    fun refreshToken(): String? = current?.refreshToken

    override suspend fun refresh(rejected: String): Boolean = refreshLock.withLock {
        val stale = current ?: return false
        if (stale.accessToken != rejected) return true // sudah diperpanjang permintaan lain
        val response = transport.execute(ApiRequest(HttpMethod.Post, "/v1/auth/refresh", body = jsonBody(RefreshBody.serializer(), RefreshBody(stale.refreshToken))))
        when {
            response.isSuccess -> {
                val pair = response.decode(TokenPair.serializer())
                replace(stale.copy(accessToken = pair.accessToken, refreshToken = pair.refreshToken))
                true
            }
            // `refresh_invalid`: kedaluwarsa, dicabut, atau dipakai ulang → keluar, pengguna masuk lagi dengan OTP.
            response.status == UNAUTHORIZED -> {
                replace(null)
                false
            }
            // 429/5xx/jaringan: sesi tetap; permintaan asal dicoba lagi nanti.
            else -> throw HttpFailures.of(response)
        }
    }

    /** Masuk berhasil (V2). */
    suspend fun start(userId: String, phone: String, tokens: TokenPair) =
        replace(StoredSession(userId, phone, tokens.accessToken, tokens.refreshToken))

    /** Keluar / akun dihapus: token dibuang dari HP. */
    suspend fun end() = replace(null)

    private suspend fun replace(next: StoredSession?) {
        withContext(Dispatchers.IO) { store.save(next) }
        current = next
        _session.value = next?.toAuthSession()
    }

    private fun StoredSession.toAuthSession() = AuthSession(userId, phone)

    @Serializable
    private data class RefreshBody(val refreshToken: String)

    private companion object {
        const val UNAUTHORIZED = 401
    }
}

/** `TokenPair` (V3) dan bagian token `SignInResult` (V2). */
@Serializable
data class TokenPair(val accessToken: String, val refreshToken: String, val expiresIn: Int)
