package id.sigapri.prod.push

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import id.sigapri.core.model.AppNotification
import id.sigapri.core.model.SigapJson
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Proyek Firebase dari `local.properties` (`sigap.firebase.*`, disalin dari google-services.json). Tanpa plugin
 * google-services: tidak ada file konfigurasi di repo dan varian mock tidak butuh proyek Firebase. Nilai kosong → push
 * nonaktif, aplikasi lain tetap jalan (notifikasi tetap tampil di daftar notifikasi aplikasi).
 */
data class FirebaseConfig(val appId: String, val apiKey: String, val projectId: String, val senderId: String) {
    val isComplete: Boolean get() = listOf(appId, apiKey, projectId, senderId).all { it.isNotBlank() }
}

object FirebasePush {
    /** Inisialisasi sinkron saat aplikasi mulai (sebelum layanan FCM bisa menerima pesan). true bila push aktif. */
    fun initialize(context: Context, config: FirebaseConfig): Boolean {
        if (!config.isComplete) return false
        if (FirebaseApp.getApps(context).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setApplicationId(config.appId)
                .setApiKey(config.apiKey)
                .setProjectId(config.projectId)
                .setGcmSenderId(config.senderId)
                .build()
            FirebaseApp.initializeApp(context, options)
        }
        return true
    }

    /**
     * Minta FCM mendaftarkan HP ini (firebase-messaging 25+). Tokennya tidak dikembalikan di sini, tetapi dikirim ke
     * `SigapMessagingService.onRegistered`. Gagal (mis. Google Play Services tidak tersedia) → [IOException].
     */
    suspend fun register(): Unit = suspendCancellableCoroutine { continuation ->
        FirebaseMessaging.getInstance().register().addOnCompleteListener { task ->
            if (task.isSuccessful) {
                continuation.resume(Unit)
            } else {
                continuation.resumeWithException(IOException("Pendaftaran FCM gagal", task.exception))
            }
        }
    }
}

/**
 * Isi pesan FCM dari backend: data saja, `notification` = JSON [AppNotification] buatan server (fakta mekanis atau
 * kutipan resmi, tidak pernah ringkasan AI). Tampilan dibangun di HP oleh `PushContentBuilder`.
 */
object PushPayload {
    const val KEY = "notification"

    /** Pesan tanpa/berisi JSON rusak → null (diabaikan, bukan crash). */
    fun parse(data: Map<String, String>): AppNotification? =
        data[KEY]?.let { json -> runCatching { SigapJson.decodeFromString(AppNotification.serializer(), json) }.getOrNull() }
}
