package id.sigapri.prod

import android.content.Context
import androidx.core.content.edit
import id.sigapri.core.data.geo.Geo
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.IncidentBackend
import id.sigapri.core.data.remote.OfficerBackend
import id.sigapri.core.data.remote.ReportBackend
import id.sigapri.core.data.remote.ReportStatusResult
import id.sigapri.core.data.remote.SubmitReportPayload
import id.sigapri.core.data.remote.SubmitReportResult
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.data.remote.WatchAreaRules
import id.sigapri.core.data.repository.ReportLimits
import id.sigapri.core.model.AbuseReason
import id.sigapri.core.model.AgencyApplication
import id.sigapri.core.model.AgencyApplicationStatus
import id.sigapri.core.model.AppNotification
import id.sigapri.core.model.AuthorType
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
import id.sigapri.core.model.ProcessingState
import id.sigapri.core.model.ProfileStats
import id.sigapri.core.model.SafetyContact
import id.sigapri.core.model.SearchResult
import id.sigapri.core.model.SigapJson
import id.sigapri.core.model.StillHappeningAnswer
import id.sigapri.core.model.UserProfile
import id.sigapri.core.model.ViewerState
import id.sigapri.core.model.WatchArea
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.IOException
import java.time.Duration
import java.time.Instant

/** Backend gabungan varian prod. */
interface ProdBackend : IncidentBackend, ReportBackend, UserBackend, OfficerBackend

/** Pencarian tempat (prod: `Geocoder` perangkat; sigap-be tidak punya pencarian tempat). */
fun interface PlaceSearch {
    suspend fun search(query: String, near: GeoPoint): List<SearchResult>
}

/** Area Pantau per akun, disimpan di perangkat: sigap-be hanya mengenal daftar kota. */
interface AreaStore {
    fun load(userId: String): List<WatchArea>
    fun save(userId: String, areas: List<WatchArea>)
}

class PrefsAreaStore(context: Context) : AreaStore {
    private val prefs = context.getSharedPreferences("sigap_watch_areas", Context.MODE_PRIVATE)
    private val serializer = ListSerializer(WatchArea.serializer())
    override fun load(userId: String): List<WatchArea> = prefs.getString(userId, null)?.let { SigapJson.decodeFromString(serializer, it) }.orEmpty()
    override fun save(userId: String, areas: List<WatchArea>) = prefs.edit { putString(userId, SigapJson.encodeToString(serializer, areas)) }
}

/**
 * Kontrak backend aplikasi di atas REST sigap-be (openapi.yaml). Galat: lihat [call].
 * Fitur tanpa endpoint di sigap-be ditolak [unsupported] dan tidak ditampilkan (`FeatureFlags.fullBackend = false`).
 */
class SigapBeBackend(
    private val clients: SigapBeClients,
    private val areas: AreaStore,
    private val places: PlaceSearch,
    private val clock: () -> Instant = Instant::now,
) : ProdBackend {
    private val api get() = clients.api

    private fun unsupported(): Nothing = throw BackendException("unsupported", "Fitur ini belum tersedia")

    private suspend fun <T> orNull(block: suspend () -> T): T? = try {
        block()
    } catch (e: BackendException) {
        if (e.code == "NOT_FOUND") null else throw e
    }

    // ---------------- IncidentBackend ----------------

    /**
     * Kejadian dari peta + laporan yang belum dikelompokkan sigap-ai (siklusnya bisa sejam), supaya laporan baru tidak
     * hilang dari peta. shortcut: hanya 50 laporan terbaru se-Jakarta, tambah parameter bbox di `GET /api/reports` bila ramai.
     */
    override suspend fun nearbyIncidents(center: GeoPoint, radiusM: Int, includeResolved: Boolean): List<Incident> = coroutineScope {
        val kejadian = async { mapAround(center, radiusM) }
        val laporan = async { clients.call { api.feed(FEED_LIMIT) }.data }
        val oldest = clock().minus(UNGROUPED_MAX_AGE)
        (kejadian.await() + laporan.await().filter { it.kejadian == null }.map { it.toIncident() }.filter { it.startedAt > oldest })
            .filter { (includeResolved || it.status != IncidentStatus.RESOLVED) && Geo.distanceM(center, it.center) <= radiusM }
    }

    private suspend fun mapAround(center: GeoPoint, radiusM: Int): List<Incident> {
        val r = radiusM.toDouble()
        val (north, east, south, west) = listOf(0.0, 90.0, 180.0, 270.0).map { Geo.offset(center, it, r) }
        return clients.call { api.map("${west.lng},${south.lat},${east.lng},${north.lat}", semua = true) }.data.features.map { it.properties.toIncident() }
    }

    override suspend fun incident(id: String): Incident? = orNull {
        if (id.startsWith(REPORT_PREFIX)) report(id).toIncident() else kejadian(id).toIncident()
    }

    private suspend fun report(id: String): ReportDto = clients.call { api.report(id.removePrefix(REPORT_PREFIX)) }.data
    private suspend fun kejadian(id: String): KejadianDto = clients.call { api.kejadian(id) }.data

    override suspend fun incidentDetail(id: String): IncidentDetail? = orNull {
        if (id.startsWith(REPORT_PREFIX)) {
            val r = report(id)
            IncidentDetail(
                reports = listOf(publicReport(r.reportId, r.deskripsi, r.user, r.createdAt, r.mediaCount)),
                comments = if (r.commentCount > 0) comments(r.reportId) else emptyList(),
                media = r.media.orEmpty().map { it.toMedia(r.user, r.createdAt) },
                viewer = ViewerState(corroborated = r.myVote == 1),
            )
        } else {
            val k = kejadian(id)
            val laporan = k.laporan.orEmpty()
            IncidentDetail(
                aiSummary = k.aiSummary(),
                reports = laporan.map { publicReport(it.reportId, it.deskripsi, it.user, it.createdAt, it.media.size) },
                comments = commentsOf(laporan),
                changes = k.changes(),
                media = laporan.flatMap { r -> r.media.map { it.toMedia(r.user, r.createdAt) } },
                viewer = ViewerState(corroborated = k.myVote == 1),
            )
        }
    }

    /** Komentar sigap-be menempel di laporan, jadi komentar kejadian = gabungan komentar laporannya. */
    private suspend fun commentsOf(laporan: List<KejadianReportDto>): List<Comment> = coroutineScope {
        // shortcut: 10 laporan pertama yang berkomentar, tambah endpoint komentar per kejadian bila sering terlampaui.
        laporan.filter { it.commentCount > 0 }.take(COMMENTED_REPORTS).map { r -> async { comments(r.reportId) } }.awaitAll().flatten().sortedByDescending { it.createdAt }
    }

    private suspend fun comments(reportId: String): List<Comment> =
        clients.call { api.comments(reportId, sort = "terbaru", limit = PAGE) }.data.map { it.toComment() }

    private suspend fun vote(incidentId: String, value: Int) {
        clients.call {
            if (incidentId.startsWith(REPORT_PREFIX)) api.voteReport(incidentId.removePrefix(REPORT_PREFIX), VoteBody(value)) else api.voteKejadian(incidentId, VoteBody(value))
        }.close()
    }

    override suspend fun corroborate(incidentId: String, at: GeoPoint) = vote(incidentId, 1)
    override suspend fun uncorroborate(incidentId: String) = vote(incidentId, 0)
    override suspend fun answerStillHappening(incidentId: String, answer: StillHappeningAnswer) = vote(incidentId, if (answer == StillHappeningAnswer.YES) 1 else -1)

    /** Komentar untuk kejadian ditempel ke laporan pertamanya. */
    override suspend fun postComment(incidentId: String, body: String, anonymous: Boolean, at: GeoPoint?): Comment {
        val reportId = if (incidentId.startsWith(REPORT_PREFIX)) incidentId.removePrefix(REPORT_PREFIX) else {
            kejadian(incidentId).laporan?.firstOrNull()?.reportId ?: throw BackendException("NOT_FOUND", "Laporan tidak ditemukan")
        }
        val created = clients.call { api.postComment(reportId, CommentBody(body, anonymous)) }.data
        return Comment(created.commentId, AuthorType.CITIZEN, text = body, createdAt = clock())
    }

    override suspend fun setFollowing(incidentId: String, following: Boolean) = unsupported()
    override suspend fun setHelpful(commentId: String, helpful: Boolean) = unsupported()
    override suspend fun flagContent(target: ContentTarget, targetId: String, reason: AbuseReason, note: String?) = unsupported()
    override suspend fun sendMergeFeedback(incidentId: String, reason: MergeFeedbackReason, note: String?) = unsupported()
    override suspend fun disputeCategory(incidentId: String, suggested: Category, note: String?) = unsupported()

    // ---------------- ReportBackend ----------------

    override suspend fun submitReport(payload: SubmitReportPayload): SubmitReportResult {
        val fields = listOfNotNull(
            "report_id" to payload.id,
            "kategori" to kategoriOf(payload.reporterCategory, payload.reporterSubtype),
            "urgensi" to urgensiOf(payload.reporterCategory, payload.reporterSubtype),
            "deskripsi" to deskripsiOf(payload.reporterCategory, payload.reporterSubtype, payload.text),
            payload.placeStreet?.takeIf { it.isNotBlank() }?.let { "alamat" to it.take(ALAMAT_MAX) },
            "lat" to payload.location.lat.toString(),
            "lng" to payload.location.lng.toString(),
            // shortcut: titik pilihan di peta tidak punya akurasi GPS, dikirim sebagai batas terlonggar; pisahkan bila sigap-be punya penandanya.
            "accuracy_m" to (payload.gpsAccuracyM ?: ReportLimits.MAX_ACCURACY_M).toString(),
            "anonim" to payload.isAnonymous.toString(),
        )
        val created = clients.call { api.createReport(fields.map { (k, v) -> MultipartBody.Part.createFormData(k, v) }) }.data
        return SubmitReportResult(created.reportId, Instant.parse(created.createdAt), ProcessingState.MATCHING)
    }

    override suspend fun uploadPhoto(reportId: String, photoId: String, position: Int, bytes: ByteArray, onProgress: suspend (Float) -> Unit) {
        val progress = MutableStateFlow(0f)
        withContext(Dispatchers.IO) {
            val reporter = launch { progress.collect { onProgress(it) } }
            try {
                val parts = listOf(
                    MultipartBody.Part.createFormData("media_id", photoId),
                    MultipartBody.Part.createFormData("images", "$position.jpg", ProgressBody(bytes, JPEG) { progress.value = it }),
                )
                clients.call { api.addMedia(reportId, parts) }.close()
            } finally {
                reporter.cancel()
            }
        }
        onProgress(1f)
    }

    override suspend fun deletePhoto(reportId: String, photoId: String) = clients.call { api.deleteMedia(reportId, photoId) }.close()

    /** Halaman `GET /api/me/reports` dibaca sampai [done] atau habis. */
    private suspend fun readMyReports(done: (List<MyReportDto>) -> Boolean = { false }): List<MyReportDto> {
        val all = mutableListOf<MyReportDto>()
        var page = 1
        do {
            val res = clients.call { api.myReports(page++, PAGE) }
            all += res.data
        } while (res.meta.hasNext && !done(all))
        return all
    }

    override suspend fun reportStatus(ids: List<String>): List<ReportStatusResult> {
        val wanted = ids.toSet()
        return readMyReports { list -> list.count { it.reportId in wanted } == wanted.size }.filter { it.reportId in wanted }.map { r ->
            ReportStatusResult(
                id = r.reportId,
                processingState = r.processingState,
                incidentId = r.kejadian?.kejadianId,
                incidentTitle = r.kejadian?.judul,
                placeStreet = r.alamat,
            )
        }
    }

    override suspend fun myReports(): List<OwnReport> = readMyReports().map { r ->
        val (category, subtype) = r.kind()
        val at = Instant.parse(r.createdAt)
        OwnReport(
            id = r.reportId, reporterCategory = category, reporterSubtype = subtype, text = r.text(), placeStreet = r.alamat,
            location = GeoPoint(r.lat, r.lng), reportedAt = at, receivedAt = at, syncState = r.processingState.toSyncState(),
            incidentId = r.kejadian?.kejadianId, incidentTitle = r.kejadian?.judul,
        )
    }

    override suspend fun submitAppeal(reportId: String, body: String) = unsupported()

    // ---------------- UserBackend ----------------

    private val userId: String get() = clients.sessions.session.value?.userId ?: throw IOException("Belum masuk")

    override suspend fun profile(): UserProfile = clients.call { api.me() }.data.let { me ->
        UserProfile(
            displayName = me.nama,
            email = me.email,
            joinedAt = Instant.parse(me.createdAt),
            homeAreaLabel = me.wilayahPantauan.joinToString(", ") { it.nama }.ifEmpty { null },
            anonDefault = true,
            stats = ProfileStats(me.totalLaporan, me.laporanTergabung, me.totalKonfirmasi),
        )
    }

    override suspend fun saveDisplayName(name: String) = clients.call { api.updateMe(MultipartBody.Part.createFormData("nama", name)) }.close()

    override suspend fun watchAreas(): List<WatchArea> = coroutineScope {
        areas.load(userId).map { a ->
            async {
                // Hitungan hanya pelengkap: gagal jaringan tidak menyembunyikan daftar yang tersimpan di perangkat.
                val active = try { mapAround(a.center, a.radiusM) } catch (_: IOException) { emptyList() }
                a.copy(activeIncidentCount = active.count { it.status == IncidentStatus.ACTIVE && Geo.distanceM(a.center, it.center) <= a.radiusM })
            }
        }.awaitAll()
    }

    override suspend fun saveWatchArea(area: WatchArea): WatchArea {
        if (area.radiusM !in WatchAreaRules.MIN_RADIUS_M..WatchAreaRules.MAX_RADIUS_M) throw BackendException("radius_invalid", "Radius Area Pantau 500 m–3 km")
        val current = areas.load(userId)
        if (current.none { it.id == area.id } && current.size >= WatchAreaRules.MAX_AREAS) throw BackendException("too_many_areas", "Maksimal 5 Area Pantau")
        val saved = area.copy(name = area.name.trim(), updatedAt = clock())
        storeAreas(current.filterNot { it.id == area.id } + saved)
        return saved
    }

    override suspend fun deleteWatchArea(id: String) = storeAreas(areas.load(userId).filterNot { it.id == id })
    override suspend fun setWatchAreaEnabled(id: String, enabled: Boolean) = storeAreas(areas.load(userId).map { if (it.id == id) it.copy(enabled = enabled) else it })

    /**
     * Kota dari area yang menyala dikirim ke sigap-be dulu (titik di luar Jakarta ditolak di sini), baru disimpan.
     * shortcut: sigap-be mewajibkan minimal 1 kota, jadi mematikan semua area belum menghentikan ringkasan kota terakhir.
     */
    private suspend fun storeAreas(next: List<WatchArea>) {
        val kota = next.filter { it.enabled }.map { a -> clients.call { api.resolveWilayah(a.center.lat, a.center.lng) }.data.wilayahId }.distinct()
        if (kota.isNotEmpty()) clients.call { api.setWilayah(WilayahBody(kota)) }.close()
        areas.save(userId, next)
    }

    override suspend fun notifications(): List<AppNotification> = clients.call { api.notifications(PAGE) }.data.map { it.toNotification() }
    override suspend fun markNotificationsRead(ids: List<String>) {
        clients.call { if (ids.size == 1) api.readNotification(ids.single()) else api.readAllNotifications() }.close()
    }

    /** sigap-be tidak punya pengaturan notifikasi; layarnya tidak ditampilkan. */
    override suspend fun notificationSettings(): NotificationSettings = NotificationSettings(emptyMap(), quietEnabled = false, quietFrom = "22:00", quietTo = "05:00")
    override suspend fun saveNotificationSettings(settings: NotificationSettings) = unsupported()

    /** Pencarian terakhir & kontak "Saya aman" adalah data perangkat; tidak pernah lewat server. */
    override suspend fun recentSearches(): List<String> = emptyList()
    override suspend fun safetyContacts(): List<SafetyContact> = emptyList()
    override suspend fun searchPlaces(query: String, near: GeoPoint): List<SearchResult> = places.search(query, near)

    override suspend fun agencyApplication(): AgencyApplicationStatus? = null
    override suspend fun submitAgencyApplication(application: AgencyApplication, document: ByteArray?): AgencyApplicationStatus = unsupported()

    // ---------------- OfficerBackend ----------------

    override suspend fun publishOfficialUpdate(incidentId: String, body: String, sourceUrl: String?, notify: Boolean) = unsupported()
    override suspend fun changeIncidentStatus(incidentId: String, status: IncidentStatus, reason: String) = unsupported()
    override suspend fun splitReports(incidentId: String, reportIds: List<String>, reason: String) = unsupported()

    private companion object {
        /** Batas `limit` per halaman di sigap-be. */
        const val PAGE = 50
        const val FEED_LIMIT = 50
        const val COMMENTED_REPORTS = 10
        const val ALAMAT_MAX = 255

        /** Laporan yang tetap sendirian setelah ini tidak lagi ditampilkan (sama dengan masa hidup kejadian). */
        val UNGROUPED_MAX_AGE: Duration = Duration.ofDays(3)
        val JPEG = "image/jpeg".toMediaType()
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
