package id.sigapri.prod

import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.IncidentBackend
import id.sigapri.core.data.remote.OfficerBackend
import id.sigapri.core.data.remote.ReportBackend
import id.sigapri.core.data.remote.ReportStatusResult
import id.sigapri.core.data.remote.SubmitReportPayload
import id.sigapri.core.data.remote.SubmitReportResult
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.model.AbuseReason
import id.sigapri.core.model.AgencyApplication
import id.sigapri.core.model.AgencyApplicationStatus
import id.sigapri.core.model.AppNotification
import id.sigapri.core.model.Category
import id.sigapri.core.model.Comment
import id.sigapri.core.model.ContentTarget
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentDetail
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.MergeFeedbackReason
import id.sigapri.core.model.NotificationSettings
import id.sigapri.core.model.OwnReport
import id.sigapri.core.model.SafetyContact
import id.sigapri.core.model.SearchResult
import id.sigapri.core.model.SigapJson
import id.sigapri.core.model.StillHappeningAnswer
import id.sigapri.core.model.UserProfile
import id.sigapri.core.model.WatchArea
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import java.io.IOException

/** Backend gabungan varian prod. */
interface ProdBackend : IncidentBackend, ReportBackend, UserBackend, OfficerBackend

/**
 * Implementasi kontrak backend di atas REST Supabase lewat Retrofit (S10), mengikuti usulan docs/data-contract.md
 * §3 (RPC) & §4 (Storage).
 * Kesalahan: jaringan/timeout/5xx → IOException (worker mencoba ulang); 4xx → [BackendException] (permanen).
 * Data perangkat (pencarian terakhir, kontak "Saya aman") tidak pernah dikirim ke server.
 */
class SupabaseBackend(private val api: SupabaseClients) : ProdBackend {

    /**
     * Jalankan permintaan Retrofit lalu petakan status: jaringan/timeout (IOException dari OkHttp), 5xx, 408, 429,
     * 401 dan SQLSTATE 28000 → IOException (dicoba ulang); 4xx lain → [BackendException] permanen.
     */
    private suspend fun <T> call(block: suspend () -> retrofit2.Response<T>): retrofit2.Response<T> {
        val response = block()
        if (response.isSuccessful) return response
        val code = response.code()
        val raw = response.errorBody()?.string().orEmpty()
        val error = runCatching { api.gson.fromJson(raw, PostgrestError::class.java) }.getOrNull()
        val message = error?.message ?: raw.ifBlank { "HTTP $code" }
        if (code >= 500 || code == 408 || code == 429) throw IOException("Server $code: $message")
        // Belum masuk / sesi kedaluwarsa (401, atau RAISE 28000 di RPC): bukan penolakan isi — laporan menunggu di outbox
        // dan dicoba lagi setelah pengguna masuk (offline-first: "Kirim Laporan" tidak pernah gagal permanen).
        if (code == 401 || error?.code == AUTH_REQUIRED) throw IOException("Belum masuk / sesi berakhir: $message")
        throw BackendException(error?.code ?: "http_$code", message)
    }

    private fun json(value: JsonObject): RequestBody = value.toString().toRequestBody(JSON)

    private suspend fun <T> rpc(function: String, params: JsonObject, serializer: KSerializer<T>): T {
        val body = call { api.rest.rpc(function, json(params)) }.body()?.string().orEmpty()
        return SigapJson.decodeFromString(serializer, body)
    }

    /** RPC `returns void` — PostgREST menjawab tanpa isi, jadi tidak di-decode. */
    private suspend fun rpcUnit(function: String, params: JsonObject) {
        call { api.rest.rpc(function, json(params)) }.body()?.close()
    }

    private inline fun <reified P> params(value: P, serializer: KSerializer<P>): JsonObject =
        SigapJson.encodeToJsonElement(serializer, value).jsonObject

    @Serializable private data class NearbyParams(val lat: Double, val lng: Double, val radiusM: Int, val includeResolved: Boolean)
    @Serializable private data class IdParams(val incidentId: String)
    @Serializable private data class IdsParams(val ids: List<String>)
    @Serializable private data class PhotoParams(val reportId: String, val photoId: String, val position: Int, val storagePath: String, val bytes: Int)
    @Serializable private data class SearchParams(val query: String, val lat: Double, val lng: Double)

    // ---------------- IncidentBackend ----------------

    override suspend fun nearbyIncidents(center: GeoPoint, radiusM: Int, includeResolved: Boolean): List<Incident> =
        rpc("nearby_incidents", params(NearbyParams(center.lat, center.lng, radiusM, includeResolved), NearbyParams.serializer()), ListSerializer(Incident.serializer()))

    override suspend fun incident(id: String): Incident? =
        rpc("incident_summary", params(IdParams(id), IdParams.serializer()), ListSerializer(Incident.serializer())).firstOrNull()

    override suspend fun incidentDetail(id: String): IncidentDetail? =
        rpc("incident_detail", params(IdParams(id), IdParams.serializer()), ListSerializer(IncidentDetail.serializer())).firstOrNull()

    @Serializable private data class CorroborateParams(val incidentId: String, val lat: Double, val lng: Double)
    @Serializable private data class CommentParams(val incidentId: String, val body: String, val isAnonymous: Boolean, val lat: Double?, val lng: Double?)
    @Serializable private data class HelpfulParams(val commentId: String, val helpful: Boolean)
    @Serializable private data class FlagParams(val targetType: ContentTarget, val targetId: String, val reason: AbuseReason, val note: String?)
    @Serializable private data class MergeFeedbackParams(val incidentId: String, val reason: MergeFeedbackReason, val note: String?)
    @Serializable private data class DisputeParams(val incidentId: String, val suggested: Category, val note: String?)
    @Serializable private data class StillParams(val incidentId: String, val answer: StillHappeningAnswer)

    override suspend fun corroborate(incidentId: String, at: GeoPoint) =
        rpcUnit("corroborate", params(CorroborateParams(incidentId, at.lat, at.lng), CorroborateParams.serializer()))

    override suspend fun uncorroborate(incidentId: String) = rpcUnit("uncorroborate", params(IdParams(incidentId), IdParams.serializer()))

    override suspend fun setFollowing(incidentId: String, following: Boolean) =
        rpcUnit(if (following) "follow" else "unfollow", params(IdParams(incidentId), IdParams.serializer()))

    override suspend fun postComment(incidentId: String, body: String, anonymous: Boolean, at: GeoPoint?): Comment =
        rpc("post_comment", params(CommentParams(incidentId, body, anonymous, at?.lat, at?.lng), CommentParams.serializer()), Comment.serializer())

    override suspend fun setHelpful(commentId: String, helpful: Boolean) =
        rpcUnit("mark_helpful", params(HelpfulParams(commentId, helpful), HelpfulParams.serializer()))

    override suspend fun flagContent(target: ContentTarget, targetId: String, reason: AbuseReason, note: String?) =
        rpcUnit("flag_content", params(FlagParams(target, targetId, reason, note), FlagParams.serializer()))

    override suspend fun sendMergeFeedback(incidentId: String, reason: MergeFeedbackReason, note: String?) =
        rpcUnit("send_merge_feedback", params(MergeFeedbackParams(incidentId, reason, note), MergeFeedbackParams.serializer()))

    override suspend fun disputeCategory(incidentId: String, suggested: Category, note: String?) =
        rpcUnit("dispute_category", params(DisputeParams(incidentId, suggested, note), DisputeParams.serializer()))

    override suspend fun answerStillHappening(incidentId: String, answer: StillHappeningAnswer) =
        rpcUnit("answer_still_happening", params(StillParams(incidentId, answer), StillParams.serializer()))

    // ---------------- ReportBackend ----------------

    override suspend fun submitReport(payload: SubmitReportPayload): SubmitReportResult =
        rpc("submit_report", params(payload, SubmitReportPayload.serializer()), SubmitReportResult.serializer())

    override suspend fun uploadPhoto(reportId: String, photoId: String, position: Int, bytes: ByteArray, onProgress: suspend (Float) -> Unit) {
        val owner = api.sessions.session.value?.userId?.takeIf { it.isNotBlank() } ?: throw BackendException("unauthenticated", "Sesi berakhir")
        val path = "$owner/$reportId/$position.jpg"
        upload(PHOTO_BUCKET, path, bytes, JPEG, onProgress)
        rpcUnit("register_report_photo", params(PhotoParams(reportId, photoId, position, path, bytes.size), PhotoParams.serializer()))
        onProgress(1f)
    }

    /**
     * Unggah satu objek (POST Storage, `x-upsert: false`). Objek yang sudah ada (percobaan sebelumnya sampai) dihitung
     * berhasil. Kemajuan dilaporkan dari jumlah byte yang ditulis OkHttp; koneksi macet > batas waktu tulis → IOException.
     */
    private suspend fun upload(bucket: String, path: String, bytes: ByteArray, type: MediaType, onProgress: suspend (Float) -> Unit) {
        val progress = MutableStateFlow(0f)
        val response = withContext(Dispatchers.IO) {
            val reporter = CoroutineScope(coroutineContext).launch { progress.collect { onProgress(it) } }
            try {
                api.rest.upload(bucket, path, ProgressBody(bytes, type) { progress.value = it })
            } finally {
                reporter.cancel()
            }
        }
        if (response.isSuccessful) return
        val code = response.code()
        val raw = response.errorBody()?.string().orEmpty()
        val error = runCatching { api.gson.fromJson(raw, StorageError::class.java) }.getOrNull()
        if (code == 409 || error?.statusCode == "409" || error?.error == "Duplicate") return
        val message = error?.message ?: raw.ifBlank { "HTTP $code" }
        if (code >= 500 || code == 408 || code == 429 || code == 401) throw IOException("Unggah gagal $code: $message")
        throw BackendException("upload_$code", message)
    }

    override suspend fun reportStatus(ids: List<String>): List<ReportStatusResult> =
        rpc("report_status", params(IdsParams(ids), IdsParams.serializer()), ListSerializer(ReportStatusResult.serializer()))

    override suspend fun myReports(): List<OwnReport> = rpc("my_reports", JsonObject(emptyMap()), ListSerializer(OwnReport.serializer()))

    @Serializable private data class AppealParams(val reportId: String, val body: String)

    override suspend fun submitAppeal(reportId: String, body: String) =
        rpcUnit("submit_report_appeal", params(AppealParams(reportId, body), AppealParams.serializer()))

    // ---------------- UserBackend ----------------

    override suspend fun profile(): UserProfile = rpc("my_profile", JsonObject(emptyMap()), UserProfile.serializer())
    override suspend fun watchAreas(): List<WatchArea> = rpc("my_watch_areas", JsonObject(emptyMap()), ListSerializer(WatchArea.serializer()))
    override suspend fun notifications(): List<AppNotification> =
        rpc("my_notifications", JsonObject(emptyMap()), ListSerializer(AppNotification.serializer()))
    override suspend fun notificationSettings(): NotificationSettings =
        rpc("my_notification_settings", JsonObject(emptyMap()), NotificationSettings.serializer())
    /** Pencarian terakhir disimpan di perangkat, bukan di server. */
    override suspend fun recentSearches(): List<String> = emptyList()
    override suspend fun searchPlaces(query: String, near: GeoPoint): List<SearchResult> =
        rpc("search_places", params(SearchParams(query, near.lat, near.lng), SearchParams.serializer()), ListSerializer(SearchResult.serializer()))
    /** Kontak "Saya aman" diambil dari buku kontak perangkat; tidak pernah lewat server SIGAP. */
    override suspend fun safetyContacts(): List<SafetyContact> = emptyList()
    override suspend fun agencyApplication(): AgencyApplicationStatus? =
        rpc("my_agency_application", JsonObject(emptyMap()), ListSerializer(AgencyApplicationStatus.serializer())).firstOrNull()

    @Serializable private data class AreaParams(val area: WatchArea)
    @Serializable private data class AreaIdParams(val areaId: String)
    @Serializable private data class AreaEnabledParams(val areaId: String, val enabled: Boolean)
    @Serializable private data class SettingsParams(val settings: NotificationSettings)
    @Serializable private data class NameParams(val name: String)
    @Serializable private data class ApplicationParams(val application: AgencyApplication, val documentPath: String?)

    override suspend fun saveWatchArea(area: WatchArea): WatchArea =
        rpc("save_watch_area", params(AreaParams(area), AreaParams.serializer()), WatchArea.serializer())

    override suspend fun deleteWatchArea(id: String) = rpcUnit("delete_watch_area", params(AreaIdParams(id), AreaIdParams.serializer()))

    override suspend fun setWatchAreaEnabled(id: String, enabled: Boolean) =
        rpcUnit("set_watch_area_enabled", params(AreaEnabledParams(id, enabled), AreaEnabledParams.serializer()))

    override suspend fun markNotificationsRead(ids: List<String>) = rpcUnit("mark_notifications_read", params(IdsParams(ids), IdsParams.serializer()))

    override suspend fun saveNotificationSettings(settings: NotificationSettings) =
        rpcUnit("save_notification_settings", params(SettingsParams(settings), SettingsParams.serializer()))

    override suspend fun saveDisplayName(name: String) = rpcUnit("save_display_name", params(NameParams(name), NameParams.serializer()))

    /** Lampiran (surat tugas) diunggah dulu ke bucket privat `agency-docs/{uid}/…`, lalu path-nya ikut pengajuan. */
    override suspend fun submitAgencyApplication(application: AgencyApplication, document: ByteArray?): AgencyApplicationStatus {
        val owner = api.sessions.session.value?.userId?.takeIf { it.isNotBlank() } ?: throw IOException("Belum masuk")
        val path = document?.let { bytes ->
            val p = "$owner/${java.util.UUID.randomUUID()}-${application.documentName.replace(Regex("[^A-Za-z0-9._-]"), "_")}"
            upload(AGENCY_DOCS_BUCKET, p, bytes, OCTET_STREAM) {}
            p
        }
        return rpc(
            "submit_agency_application",
            params(ApplicationParams(application, path), ApplicationParams.serializer()),
            AgencyApplicationStatus.serializer(),
        )
    }

    // ---------------- OfficerBackend (mode petugas) ----------------

    @Serializable private data class UpdateParams(val incidentId: String, val body: String, val sourceUrl: String?, val notify: Boolean)
    @Serializable private data class StatusParams(val incidentId: String, val status: IncidentStatus, val reason: String)
    @Serializable private data class SplitParams(val incidentId: String, val reportIds: List<String>, val reason: String)

    override suspend fun publishOfficialUpdate(incidentId: String, body: String, sourceUrl: String?, notify: Boolean) =
        rpcUnit("officer_publish_update", params(UpdateParams(incidentId, body, sourceUrl, notify), UpdateParams.serializer()))

    override suspend fun changeIncidentStatus(incidentId: String, status: IncidentStatus, reason: String) =
        rpcUnit("officer_change_status", params(StatusParams(incidentId, status, reason), StatusParams.serializer()))

    override suspend fun splitReports(incidentId: String, reportIds: List<String>, reason: String) =
        rpcUnit("officer_split", params(SplitParams(incidentId, reportIds, reason), SplitParams.serializer()))

    companion object {
        /** Bucket privat foto laporan (docs/data-contract.md §4). */
        const val PHOTO_BUCKET = "report-photos"

        /** Bucket privat lampiran pengajuan akun instansi. */
        const val AGENCY_DOCS_BUCKET = "agency-docs"

        /** SQLSTATE `invalid_authorization_specification` — dipakai RPC usulan saat `auth.uid()` kosong. */
        const val AUTH_REQUIRED = "28000"

        private val JSON = "application/json".toMediaType()
        private val JPEG = "image/jpeg".toMediaType()
        private val OCTET_STREAM = "application/octet-stream".toMediaType()
    }
}

/** Isi unggahan yang melaporkan kemajuan (0..1) per potongan 8 KB yang ditulis OkHttp. */
private class ProgressBody(private val bytes: ByteArray, private val type: MediaType, private val onProgress: (Float) -> Unit) : RequestBody() {
    override fun contentType(): MediaType = type
    override fun contentLength(): Long = bytes.size.toLong()
    override fun writeTo(sink: BufferedSink) {
        var written = 0
        while (written < bytes.size) {
            val n = minOf(CHUNK, bytes.size - written)
            sink.write(bytes, written, n)
            written += n
            onProgress(written.toFloat() / bytes.size)
        }
    }
    private companion object { const val CHUNK = 8 * 1024 }
}

/**
 * Dipakai bila kredensial Supabase belum diisi di local.properties: semua panggilan gagal sebagai IOException,
 * sehingga outbox tetap menyimpan laporan dan mencoba ulang nanti (tidak ada laporan yang hilang).
 */
class UnconfiguredBackend : ProdBackend {
    private fun fail(): Nothing = throw IOException("Supabase belum dikonfigurasi (sigap.supabase.url di local.properties)")
    override suspend fun nearbyIncidents(center: GeoPoint, radiusM: Int, includeResolved: Boolean): List<Incident> = fail()
    override suspend fun incident(id: String): Incident? = fail()
    override suspend fun incidentDetail(id: String): IncidentDetail? = fail()
    override suspend fun corroborate(incidentId: String, at: GeoPoint) = fail()
    override suspend fun uncorroborate(incidentId: String) = fail()
    override suspend fun setFollowing(incidentId: String, following: Boolean) = fail()
    override suspend fun postComment(incidentId: String, body: String, anonymous: Boolean, at: GeoPoint?): Comment = fail()
    override suspend fun setHelpful(commentId: String, helpful: Boolean) = fail()
    override suspend fun flagContent(target: ContentTarget, targetId: String, reason: AbuseReason, note: String?) = fail()
    override suspend fun sendMergeFeedback(incidentId: String, reason: MergeFeedbackReason, note: String?) = fail()
    override suspend fun disputeCategory(incidentId: String, suggested: Category, note: String?) = fail()
    override suspend fun answerStillHappening(incidentId: String, answer: StillHappeningAnswer) = fail()
    override suspend fun submitReport(payload: SubmitReportPayload): SubmitReportResult = fail()
    override suspend fun uploadPhoto(reportId: String, photoId: String, position: Int, bytes: ByteArray, onProgress: suspend (Float) -> Unit) = fail()
    override suspend fun reportStatus(ids: List<String>): List<ReportStatusResult> = fail()
    override suspend fun myReports(): List<OwnReport> = fail()
    override suspend fun submitAppeal(reportId: String, body: String) = fail()
    override suspend fun profile(): UserProfile = fail()
    override suspend fun watchAreas(): List<WatchArea> = fail()
    override suspend fun notifications(): List<AppNotification> = fail()
    override suspend fun notificationSettings(): NotificationSettings = fail()
    override suspend fun recentSearches(): List<String> = emptyList()
    override suspend fun searchPlaces(query: String, near: GeoPoint): List<SearchResult> = fail()
    override suspend fun safetyContacts(): List<SafetyContact> = emptyList()
    override suspend fun agencyApplication(): AgencyApplicationStatus? = fail()
    override suspend fun saveWatchArea(area: WatchArea): WatchArea = fail()
    override suspend fun deleteWatchArea(id: String) = fail()
    override suspend fun setWatchAreaEnabled(id: String, enabled: Boolean) = fail()
    override suspend fun markNotificationsRead(ids: List<String>) = fail()
    override suspend fun saveNotificationSettings(settings: NotificationSettings) = fail()
    override suspend fun saveDisplayName(name: String) = fail()
    override suspend fun submitAgencyApplication(application: AgencyApplication, document: ByteArray?): AgencyApplicationStatus = fail()
    override suspend fun publishOfficialUpdate(incidentId: String, body: String, sourceUrl: String?, notify: Boolean) = fail()
    override suspend fun changeIncidentStatus(incidentId: String, status: IncidentStatus, reason: String) = fail()
    override suspend fun splitReports(incidentId: String, reportIds: List<String>, reason: String) = fail()
}
