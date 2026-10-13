package id.sigapri.prod

import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.AuthSession
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.OtpChannel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.auth.providers.builtin.Phone
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.HttpRequestTimeoutException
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
 * Masuk dengan nomor HP lewat Supabase Auth (OTP SMS, atau WhatsApp bila penyedia diaktifkan — api-gaps G13).
 * Penyedia SMS diatur pemilik proyek di dasbor Supabase (docs/setup-supabase.md); tanpa itu permintaan kode gagal
 * dengan pesan dari server.
 */
class SupabaseAuth(private val client: SupabaseClient) : AuthBackend {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val session: StateFlow<AuthSession?> = client.auth.sessionStatus
        .map { status ->
            (status as? SessionStatus.Authenticated)?.session?.user?.let { u -> AuthSession(u.id, u.phone.orEmpty()) }
        }
        .stateIn(scope, SharingStarted.Eagerly, null)

    private suspend fun <T> call(block: suspend () -> T): T = try {
        block()
    } catch (e: RestException) {
        // 4xx dari Auth: kode salah/kedaluwarsa, nomor tidak valid, penyedia SMS belum diatur.
        if (e.statusCode >= 500) throw IOException(e.message, e)
        throw BackendException(if (e.statusCode == 403 || e.statusCode == 401) "otp_invalid" else "auth_${e.statusCode}", e.error)
    } catch (e: HttpRequestException) {
        throw IOException(e.message, e)
    } catch (e: HttpRequestTimeoutException) {
        throw IOException(e.message, e)
    }

    override suspend fun requestOtp(phone: String, channel: OtpChannel) = call {
        client.auth.signInWith(OTP) {
            this.phone = phone
            this.channel = if (channel == OtpChannel.WHATSAPP) Phone.Channel.WHATSAPP else Phone.Channel.SMS
        }
    }

    override suspend fun confirmOtp(phone: String, code: String): AuthSession = call {
        client.auth.verifyPhoneOtp(type = OtpType.Phone.SMS, phone = phone, token = code)
        session.value ?: client.auth.currentUserOrNull()?.let { AuthSession(it.id, it.phone ?: phone) }
            ?: throw BackendException("otp_invalid", "Sesi tidak terbentuk")
    }

    override suspend fun signOut() = call { client.auth.signOut() }
}

/** Tanpa kredensial Supabase: tidak bisa masuk (aplikasi tetap bisa dipakai sebagai tamu). */
class UnconfiguredAuth : AuthBackend {
    override val session: StateFlow<AuthSession?> = MutableStateFlow<AuthSession?>(null).asStateFlow()
    override suspend fun requestOtp(phone: String, channel: OtpChannel) = throw IOException("Supabase belum dikonfigurasi")
    override suspend fun confirmOtp(phone: String, code: String): AuthSession = throw IOException("Supabase belum dikonfigurasi")
    override suspend fun signOut() = Unit
}
