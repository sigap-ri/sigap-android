package id.sigapri.prod

import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.AuthSession
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.OtpChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.io.IOException

/**
 * Masuk dengan nomor HP lewat Supabase Auth REST (Retrofit, S10): OTP SMS, atau WhatsApp bila penyedia diaktifkan
 * (api-gaps G13). Penyedia SMS diatur pemilik proyek di dasbor Supabase (docs/setup-supabase.md); tanpa itu permintaan
 * kode gagal dengan pesan dari server. Sesi disimpan di [SessionStore] dan dipakai semua permintaan RPC/Storage.
 */
class SupabaseAuth(
    private val api: SupabaseClients,
    private val clock: () -> Long = { System.currentTimeMillis() / 1000 },
) : AuthBackend {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val session: StateFlow<AuthSession?> = api.sessions.session
        .map { s -> s?.takeIf { it.userId.isNotBlank() }?.let { AuthSession(it.userId, it.phone) } }
        .stateIn(scope, SharingStarted.Eagerly, api.sessions.session.value?.let { AuthSession(it.userId, it.phone) })

    /** 5xx → IOException (coba lagi); 401/403 = kode salah/kedaluwarsa; 4xx lain mis. nomor tidak valid / SMS belum diatur. */
    private suspend fun <T> call(block: suspend () -> retrofit2.Response<T>): retrofit2.Response<T> {
        val response = block()
        if (response.isSuccessful) return response
        val code = response.code()
        val raw = response.errorBody()?.string().orEmpty()
        val message = runCatching { api.gson.fromJson(raw, AuthError::class.java)?.text }.getOrNull().orEmpty().ifBlank { "HTTP $code" }
        if (code >= 500 || code == 408 || code == 429) throw IOException("Auth $code: $message")
        throw BackendException(if (code == 403 || code == 401) "otp_invalid" else "auth_$code", message)
    }

    override suspend fun requestOtp(phone: String, channel: OtpChannel) {
        call { api.auth.requestOtp(OtpRequest(phone, if (channel == OtpChannel.WHATSAPP) "whatsapp" else "sms")) }.body()?.close()
    }

    override suspend fun confirmOtp(phone: String, code: String): AuthSession {
        val dto = call { api.auth.confirmOtp(OtpConfirmRequest(phone, code)) }.body()
        val stored = dto?.let { StoredSession(it, phone, clock()) }?.takeIf { it.userId.isNotBlank() }
            ?: throw BackendException("otp_invalid", "Sesi tidak terbentuk")
        api.sessions.save(stored)
        return AuthSession(stored.userId, stored.phone)
    }

    /** Sesi lokal selalu dihapus; pencabutan token di server sebisanya (offline tetap bisa keluar). */
    override suspend fun signOut() {
        runCatching { api.auth.logout().body()?.close() }
        api.sessions.save(null)
    }
}

/** Tanpa kredensial Supabase: tidak bisa masuk (aplikasi tetap bisa dipakai sebagai tamu). */
class UnconfiguredAuth : AuthBackend {
    override val session: StateFlow<AuthSession?> = MutableStateFlow<AuthSession?>(null).asStateFlow()
    override suspend fun requestOtp(phone: String, channel: OtpChannel) = throw IOException("Supabase belum dikonfigurasi")
    override suspend fun confirmOtp(phone: String, code: String): AuthSession = throw IOException("Supabase belum dikonfigurasi")
    override suspend fun signOut() = Unit
}
