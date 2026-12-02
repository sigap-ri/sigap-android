package id.sigapri.prod.push

import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.BackendException
import id.sigapri.prod.api.UserApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * Mendaftarkan token FCM HP ini ke akun yang sedang masuk (V5). Saat pengguna masuk, token terakhir dari FCM langsung
 * dikirim; bila belum ada (aplikasi baru dibuka), HP meminta pendaftaran FCM ([requestRegistration]) dan FCM memberi
 * token lewat [onRegistered] — juga saat tokennya berganti — yang dikirim ke server selama ada yang masuk. Saat keluar
 * tidak ada yang perlu dihapus di sini: server mencabut token push sesi itu (V4). Gagal jaringan diabaikan; token
 * dikirim lagi pada kesempatan berikutnya (PUT idempoten).
 */
class PushTokenSync(
    private val auth: AuthBackend,
    private val users: UserApi,
    private val enabled: Boolean,
    private val requestRegistration: suspend () -> Unit = FirebasePush::register,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Token terakhir dari FCM (hanya di memori): dikirim langsung saat akun lain masuk tanpa mendaftar ulang. */
    @Volatile private var lastToken: String? = null

    fun start() {
        if (!enabled) return
        scope.launch {
            auth.session.map { it?.userId }.distinctUntilChanged().filterNotNull().collect {
                val token = lastToken
                if (token != null) send(token) else register()
            }
        }
    }

    /** Dipanggil `SigapMessagingService.onRegistered`: token saat ini atau token baru dari FCM. */
    fun onRegistered(token: String) {
        lastToken = token
        if (!enabled || auth.session.value == null) return
        scope.launch { send(token) }
    }

    /**
     * Push adalah pelengkap: kegagalan di [register] dan [send] tidak boleh lolos dari [scope] (tanpa handler → aplikasi
     * crash). Offline / Play Services belum siap → dicoba lagi saat aplikasi dibuka berikutnya; ditolak server → diabaikan.
     */
    private suspend fun register() {
        try {
            requestRegistration()
        } catch (e: IOException) {
            // Dicoba lagi saat aplikasi dibuka berikutnya.
        }
    }

    private suspend fun send(token: String) {
        try {
            users.savePushToken(token)
        } catch (e: IOException) {
            // Dicoba lagi pada kesempatan berikutnya.
        } catch (e: BackendException) {
            // Mis. token tidak sah menurut server: tidak ada yang bisa dilakukan HP.
        }
    }
}
