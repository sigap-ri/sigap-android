package id.sigapri.prod.api

import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.model.AgencyApplication
import id.sigapri.core.model.AgencyApplicationStatus
import id.sigapri.core.model.AppNotification
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.NotificationSettings
import id.sigapri.core.model.SafetyContact
import id.sigapri.core.model.SearchResult
import id.sigapri.core.model.SigapJson
import id.sigapri.core.model.UserProfile
import id.sigapri.core.model.WatchArea
import id.sigapri.prod.net.ApiClient
import id.sigapri.prod.net.ApiRequest
import id.sigapri.prod.net.asPathSegment
import id.sigapri.prod.net.asQueryValue
import id.sigapri.prod.net.decode
import id.sigapri.prod.net.jsonBody
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.nullable

/**
 * Akun warga: profil (V28–V29), notifikasi & pengaturannya (V31–V34), Area Pantau (V35–V38), pengajuan akun instansi
 * (V39–V40), pencarian tempat (V9), dan token push (V5). Pencarian terakhir dan kontak "Saya aman" adalah data perangkat
 * yang tidak pernah dikirim ke server.
 */
class UserApi(private val api: ApiClient) : UserBackend {

    override suspend fun profile(): UserProfile = api.signedIn(ApiRequest(HttpMethod.Get, "/v1/me")).decode(UserProfile.serializer())

    override suspend fun watchAreas(): List<WatchArea> =
        api.signedIn(ApiRequest(HttpMethod.Get, "/v1/me/watch-areas")).decode(ListSerializer(WatchArea.serializer()))

    override suspend fun notifications(): List<AppNotification> =
        api.signedIn(ApiRequest(HttpMethod.Get, "/v1/me/notifications")).decode(ListSerializer(AppNotification.serializer()))

    override suspend fun notificationSettings(): NotificationSettings =
        api.signedIn(ApiRequest(HttpMethod.Get, "/v1/me/notification-settings")).decode(NotificationSettings.serializer())

    override suspend fun recentSearches(): List<String> = emptyList()

    /** Kata kunci < 2 huruf tidak dicari (batas V9). */
    override suspend fun searchPlaces(query: String, near: GeoPoint): List<SearchResult> {
        val q = query.trim().take(MAX_QUERY)
        if (q.length < MIN_QUERY) return emptyList()
        val params = listOf("q" to q, "lat" to near.lat.asQueryValue(), "lng" to near.lng.asQueryValue())
        return api.guestAllowed(ApiRequest(HttpMethod.Get, "/v1/places/search", params)).decode(ListSerializer(SearchResult.serializer()))
    }

    override suspend fun safetyContacts(): List<SafetyContact> = emptyList()

    /** JSON `null` bila belum pernah mengajukan. */
    override suspend fun agencyApplication(): AgencyApplicationStatus? =
        api.signedIn(ApiRequest(HttpMethod.Get, "/v1/me/agency-application")).decode(AgencyApplicationStatus.serializer().nullable)

    override suspend fun saveWatchArea(area: WatchArea): WatchArea =
        api.signedIn(ApiRequest(HttpMethod.Put, areaPath(area.id), body = jsonBody(WatchArea.serializer(), area))).decode(WatchArea.serializer())

    override suspend fun deleteWatchArea(id: String) {
        api.signedIn(ApiRequest(HttpMethod.Delete, areaPath(id)))
    }

    override suspend fun setWatchAreaEnabled(id: String, enabled: Boolean) {
        api.signedIn(ApiRequest(HttpMethod.Patch, areaPath(id), body = jsonBody(EnabledBody.serializer(), EnabledBody(enabled))))
    }

    /** Maks 200 id per permintaan (V34). */
    override suspend fun markNotificationsRead(ids: List<String>) {
        ids.chunked(MAX_READ_IDS).forEach { batch ->
            api.signedIn(ApiRequest(HttpMethod.Post, "/v1/me/notifications/read", body = jsonBody(IdsBody.serializer(), IdsBody(batch))))
        }
    }

    override suspend fun saveNotificationSettings(settings: NotificationSettings) {
        api.signedIn(ApiRequest(HttpMethod.Put, "/v1/me/notification-settings", body = jsonBody(NotificationSettings.serializer(), settings)))
    }

    override suspend fun saveDisplayName(name: String) {
        api.signedIn(ApiRequest(HttpMethod.Patch, "/v1/me", body = jsonBody(NameBody.serializer(), NameBody(name))))
    }

    /**
     * Multipart: bagian `application` (JSON) + `document` (surat tugas PDF/JPEG/PNG maks 5 MB). Jenis file diperiksa
     * server dari isinya; tipe di sini hanya petunjuk.
     */
    override suspend fun submitAgencyApplication(application: AgencyApplication, document: ByteArray?): AgencyApplicationStatus {
        val form = formData {
            append("application", SigapJson.encodeToString(AgencyApplication.serializer(), application), Headers.build { append(HttpHeaders.ContentType, JSON) })
            if (document != null) {
                append(
                    "document",
                    document,
                    Headers.build {
                        append(HttpHeaders.ContentType, documentType(document))
                        append(HttpHeaders.ContentDisposition, "filename=\"${safeFileName(application.documentName)}\"")
                    },
                )
            }
        }
        return api.signedIn(ApiRequest(HttpMethod.Post, "/v1/me/agency-application", body = MultiPartFormDataContent(form)))
            .decode(AgencyApplicationStatus.serializer())
    }

    /** V5 — dipanggil `PushTokenSync` setelah masuk dan setiap FCM memberi token baru. */
    suspend fun savePushToken(token: String) {
        api.signedIn(ApiRequest(HttpMethod.Put, "/v1/me/push-token", body = jsonBody(PushTokenBody.serializer(), PushTokenBody(token))))
    }

    private fun areaPath(id: String) = "/v1/me/watch-areas/${id.asPathSegment()}"

    private fun documentType(bytes: ByteArray): String = when {
        bytes.startsWith(PDF_MAGIC) -> "application/pdf"
        bytes.startsWith(JPEG_MAGIC) -> "image/jpeg"
        bytes.startsWith(PNG_MAGIC) -> "image/png"
        else -> "application/octet-stream"
    }

    private fun ByteArray.startsWith(prefix: ByteArray) = size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }

    private fun safeFileName(name: String) = name.replace(Regex("[^A-Za-z0-9._ -]"), "_").take(MAX_FILE_NAME).ifBlank { "dokumen" }

    @Serializable private data class EnabledBody(val enabled: Boolean)
    @Serializable private data class IdsBody(val ids: List<String>)
    @Serializable private data class NameBody(val displayName: String)
    @Serializable private data class PushTokenBody(val token: String, val platform: String = "android")

    private companion object {
        const val MIN_QUERY = 2
        const val MAX_QUERY = 80
        const val MAX_READ_IDS = 200
        const val MAX_FILE_NAME = 120
        const val JSON = "application/json"
        val PDF_MAGIC = "%PDF".encodeToByteArray()
        val JPEG_MAGIC = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())
        val PNG_MAGIC = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)
    }
}
