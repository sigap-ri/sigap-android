package id.sigapri.core.data.fake

import id.sigapri.core.data.CommentRules
import id.sigapri.core.data.geo.Geo
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.IncidentBackend
import id.sigapri.core.data.remote.OfficerBackend
import id.sigapri.core.data.remote.OfficerRules
import id.sigapri.core.data.remote.ProfileRules
import id.sigapri.core.data.remote.ReportBackend
import id.sigapri.core.data.remote.ReportStatusResult
import id.sigapri.core.data.remote.SubmitReportPayload
import id.sigapri.core.data.remote.SubmitReportResult
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.data.remote.WatchAreaRules
import id.sigapri.core.location.PlaceName
import id.sigapri.core.model.AbuseReason
import id.sigapri.core.model.ActorType
import id.sigapri.core.model.AgencyApplication
import id.sigapri.core.model.AgencyApplicationStatus
import id.sigapri.core.model.AppNotification
import id.sigapri.core.model.AuditEntry
import id.sigapri.core.model.AuthorType
import id.sigapri.core.model.Category
import id.sigapri.core.model.ChangeKind
import id.sigapri.core.model.Comment
import id.sigapri.core.model.ContentTarget
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentDetail
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.MergeFeedbackReason
import id.sigapri.core.model.NotificationSettings
import id.sigapri.core.model.OfficerRole
import id.sigapri.core.model.OfficialUpdate
import id.sigapri.core.model.OwnReport
import id.sigapri.core.model.ProcessingState
import id.sigapri.core.model.SafetyContact
import id.sigapri.core.model.SearchFixture
import id.sigapri.core.model.SearchResult
import id.sigapri.core.model.SigapJson
import id.sigapri.core.model.StillHappeningAnswer
import id.sigapri.core.model.UserProfile
import id.sigapri.core.model.ViewerState
import id.sigapri.core.model.WatchArea
import id.sigapri.core.model.WatchAreaKind
import id.sigapri.core.platform.NetworkCondition
import id.sigapri.core.platform.NetworkSimulator
import id.sigapri.core.platform.SigapClock
import java.io.IOException
import java.time.Duration
import java.time.Instant
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Sumber fixture JSON (assets di aplikasi mock; file di uji). Nama = nama file di `fixtures/`. */
fun interface FixtureSource {
    fun read(name: String): String
}

/**
 * Backend palsu untuk varian mock (Tahap 3). Membaca fixture hasil `tools/fixtures/normalize.mjs`, menggeser semua
 * waktu sebesar (sekarang − jangkar fixture), dan menyimulasikan server:
 *  - submit idempoten per id klien (kirim ulang mengembalikan baris & `received_at` yang sama);
 *  - pencocokan asinkron: received → matching → merged | new_incident setelah jeda (aturan keputusan-produk §2:
 *    kategori sama, ≤ 300 m dari titik pusat, ≤ 90 menit dari aktivitas terakhir; Lainnya tidak digabung otomatis);
 *  - setiap panggilan melewati [NetworkSimulator] (offline / putus-sambung / lambat).
 */
class FakeBackend(
    fixtures: FixtureSource,
    private val clock: SigapClock,
    private val network: NetworkSimulator,
    private val config: Config = Config(),
) : IncidentBackend, ReportBackend, UserBackend, OfficerBackend {

    data class Config(
        val slowDelayMs: LongRange = 3_000L..8_000L,
        val matchingAfterMs: Long = 5_000,
        val finalAfterMs: Long = 15_000,
        val flakyFailBefore: Double = 0.35,
        val flakyFailAfter: Double = 0.25,
        val uploadSteps: Int = 4,
        val seed: Long = 42,
        /** Kode galat bila server menolak setiap unggahan foto (mis. "upload_403"); null = diterima. */
        val photoRejection: String? = null,
    )

    /** Rekaman aksi warga yang diterima server (uji). */
    data class FlagRecord(val target: ContentTarget, val targetId: String, val reason: AbuseReason, val note: String?)
    data class MergeFeedbackRecord(val incidentId: String, val reason: MergeFeedbackReason, val note: String?)
    data class DisputeRecord(val incidentId: String, val suggested: Category, val note: String?)

    /** Foto yang diterima server: id foto klien + ukuran byte. */
    data class UploadedPhoto(val photoId: String, val bytes: Int)

    private class ServerReport(val payload: SubmitReportPayload, val receivedAt: Instant) {
        var incidentId: String? = null
        var outcome: ProcessingState? = null
    }

    private enum class Phase { BEFORE, AFTER }

    private val random = Random(config.seed)
    private val mutex = Mutex()
    private val meta: FixtureMeta = SigapJson.decodeFromString(FixtureMeta.serializer(), fixtures.read("meta.json"))
    private val shift: Duration = Duration.between(meta.anchor, clock.now())
    private val incidents: MutableList<Incident>
    private val details: MutableMap<String, IncidentDetail>
    private val ownReports: List<OwnReport>
    private val serverReports = LinkedHashMap<String, ServerReport>()

    /** Jumlah panggilan submit per id (uji idempotensi). */
    val submitCalls: MutableMap<String, Int> = mutableMapOf()

    /** Id laporan yang tersimpan di server (uji: tidak boleh ada duplikat). */
    val storedReportIds: Set<String> get() = serverReports.keys.toSet()

    /** Foto yang diterima server: (reportId, posisi) → ukuran byte (uji). */
    val uploadedPhotos: MutableMap<Pair<String, Int>, UploadedPhoto> = mutableMapOf()

    // Aksi warga di Detail (Tahap 4). Daftar publik dipakai uji.
    private val following = mutableSetOf<String>()
    private val corroborated = mutableSetOf<String>()
    private val helpful = mutableSetOf<String>()
    private val commentTimes = mutableListOf<Instant>()
    private var commentSeq = 0
    val flags: MutableList<FlagRecord> = mutableListOf()
    val mergeFeedback: MutableList<MergeFeedbackRecord> = mutableListOf()
    val categoryDisputes: MutableList<DisputeRecord> = mutableListOf()
    val stillHappeningAnswers: MutableList<Pair<String, StillHappeningAnswer>> = mutableListOf()

    /** Banding yang diterima: id laporan → alasan (uji: sekali per laporan). */
    val appeals: MutableMap<String, String> = linkedMapOf()

    // Data akun (Tahap 6): diisi sekali dari fixture lalu diubah di memori.
    private val areas: MutableList<WatchArea> by lazy { decode(ListSerializer(WatchArea.serializer()), "watch_areas.json").toMutableList() }
    private val notificationList: List<AppNotification> by lazy { decode(ListSerializer(AppNotification.serializer()), "notifications.json") }
    private val readNotifications = mutableSetOf<String>()
    private var settings: NotificationSettings? = null
    private var displayName: String? = null
    private var application: AgencyApplicationStatus? = null
    private var auditSeq = 0

    /** Peran akun saat ini (menu debug mock: warga / petugas BPBD / petugas Damkar). Null = warga. */
    @Volatile var officerRole: OfficerRole? = null

    private val load: (String) -> JsonElement

    init {
        load = { name -> shiftInstants(SigapJson.parseToJsonElement(fixtures.read(name))) }
        incidents = decode(ListSerializer(Incident.serializer()), "incidents.json").toMutableList()
        details = decode(MapSerializer(String.serializer(), IncidentDetail.serializer()), "incident_details.json").toMutableMap()
        ownReports = decode(ListSerializer(OwnReport.serializer()), "my_reports.json")
    }

    val userLocation: GeoPoint get() = meta.userLocation
    val userArea: String get() = meta.userArea

    /** Id kejadian dari slug fixture (mis. "flood-jatinegara") — dipakai menu debug & uji. */
    fun incidentIdBySlug(slug: String): String? = incidents.firstOrNull { it.slug == slug }?.id

    /**
     * Geocoder palsu: jalan + wilayah kejadian fixture terdekat dalam 1 km (form Lapor, alamat laporan offline).
     * Tidak membutuhkan jaringan simulator — di prod geocode perangkat terpisah dari server SIGAP.
     */
    suspend fun placeAt(point: GeoPoint): PlaceName? = mutex.withLock { placeOf(point) }

    private fun placeOf(point: GeoPoint): PlaceName? = incidents
        .map { it to Geo.distanceM(point, it.center) }
        .filter { (_, d) -> d <= PLACE_RADIUS_M }
        .minByOrNull { (_, d) -> d }
        ?.first?.let { PlaceName(it.street, it.areaLong ?: it.areaShort) }

    /** Skenario debug: komentar ditutup sementara oleh moderator (detail-comments-closed). */
    suspend fun setCommentsOpen(incidentId: String, open: Boolean) = mutex.withLock {
        val i = incidents.indexOfFirst { it.id == incidentId }
        if (i >= 0) incidents[i] = incidents[i].copy(commentsOpen = open)
    }

    private fun <T> decode(serializer: KSerializer<T>, name: String): T = SigapJson.decodeFromJsonElement(serializer, load(name))

    private fun shiftInstants(e: JsonElement): JsonElement = when (e) {
        is JsonObject -> JsonObject(e.mapValues { shiftInstants(it.value) })
        is JsonArray -> JsonArray(e.map { shiftInstants(it) })
        is JsonPrimitive -> {
            val s = if (e.isString) e.contentOrNull else null
            if (s != null && ISO_INSTANT.matches(s)) JsonPrimitive(Instant.parse(s).plus(shift).toString()) else e
        }
    }

    private suspend fun gate(phase: Phase) {
        when (network.condition.value) {
            NetworkCondition.ONLINE -> Unit
            NetworkCondition.OFFLINE -> throw IOException("Tidak ada jaringan (simulator)")
            NetworkCondition.SERVER_DOWN -> throw IOException("Server tidak merespons (simulator)")
            NetworkCondition.SLOW -> if (phase == Phase.BEFORE) delay(config.slowDelayMs.random(random).milliseconds)
            NetworkCondition.FLAKY -> {
                val p = if (phase == Phase.BEFORE) config.flakyFailBefore else config.flakyFailAfter
                if (random.nextDouble() < p) throw IOException("Koneksi terputus (simulator)")
            }
        }
    }

    // ---------------- IncidentBackend ----------------

    override suspend fun nearbyIncidents(center: GeoPoint, radiusM: Int, includeResolved: Boolean): List<Incident> {
        gate(Phase.BEFORE)
        return mutex.withLock {
            incidents.filter { (includeResolved || it.status != IncidentStatus.RESOLVED) && Geo.distanceM(center, it.center) <= radiusM }
        }
    }

    override suspend fun incident(id: String): Incident? {
        gate(Phase.BEFORE)
        return mutex.withLock { incidents.firstOrNull { it.id == id } }
    }

    override suspend fun incidentDetail(id: String): IncidentDetail? {
        gate(Phase.BEFORE)
        return mutex.withLock {
            if (incidents.none { it.id == id }) {
                null
            } else {
                (details[id] ?: IncidentDetail()).copy(
                    viewer = ViewerState(following = id in following, corroborated = id in corroborated, helpfulComments = helpful.toList()),
                )
            }
        }
    }

    private fun updateIncident(id: String, change: (Incident) -> Incident) {
        val i = incidents.indexOfFirst { it.id == id }
        if (i < 0) throw BackendException("not_found", "Kejadian tidak ditemukan")
        incidents[i] = change(incidents[i])
    }

    override suspend fun corroborate(incidentId: String, at: GeoPoint) {
        gate(Phase.BEFORE)
        mutex.withLock {
            val inc = incidents.firstOrNull { it.id == incidentId } ?: throw BackendException("not_found", "Kejadian tidak ditemukan")
            if (Geo.distanceM(at, inc.center) > CORROBORATION_RADIUS_M) {
                throw BackendException("too_far", "Lokasi kamu lebih dari 500 m dari kejadian")
            }
            if (corroborated.add(incidentId)) {
                updateIncident(incidentId) { it.copy(corroborationCount = it.corroborationCount + 1, lastActivityAt = clock.now()) }
            }
        }
    }

    override suspend fun uncorroborate(incidentId: String) {
        gate(Phase.BEFORE)
        mutex.withLock {
            if (corroborated.remove(incidentId)) {
                updateIncident(incidentId) { it.copy(corroborationCount = (it.corroborationCount - 1).coerceAtLeast(0)) }
            }
        }
    }

    override suspend fun setFollowing(incidentId: String, following: Boolean) {
        gate(Phase.BEFORE)
        mutex.withLock { if (following) this.following += incidentId else this.following -= incidentId }
    }

    override suspend fun postComment(incidentId: String, body: String, anonymous: Boolean, at: GeoPoint?): Comment {
        gate(Phase.BEFORE)
        return mutex.withLock {
            val inc = incidents.firstOrNull { it.id == incidentId } ?: throw BackendException("not_found", "Kejadian tidak ditemukan")
            if (!inc.commentsOpen) throw BackendException("comments_closed", "Komentar ditutup sementara")
            val now = clock.now()
            val recent = commentTimes.count { Duration.between(it, now) < CommentRules.RATE_WINDOW }
            val text = body.trim()
            if (!CommentRules.canPost(text, recent)) throw BackendException("comment_rejected", "Komentar tidak memenuhi aturan")
            commentTimes += now
            val profileName = decode(UserProfile.serializer(), "profile.json").displayName
            val comment = Comment(
                id = "c-own-${++commentSeq}",
                authorType = AuthorType.CITIZEN,
                displayName = if (anonymous) ANONYMOUS_NAME else id.sigapri.core.format.SigapFormat.shortName(profileName),
                text = text,
                createdAt = now,
                authorDistanceM = at?.let { Geo.distanceM(it, inc.center).toInt() },
            )
            val detail = details[incidentId] ?: IncidentDetail()
            details[incidentId] = detail.copy(comments = detail.comments + comment)
            updateIncident(incidentId) { it.copy(commentCount = it.commentCount + 1) } // tidak menambah report_count
            comment
        }
    }

    override suspend fun setHelpful(commentId: String, helpful: Boolean) {
        gate(Phase.BEFORE)
        mutex.withLock {
            val changed = if (helpful) this.helpful.add(commentId) else this.helpful.remove(commentId)
            if (!changed) return@withLock
            for ((id, d) in details.toMap()) {
                if (d.comments.any { it.id == commentId }) {
                    details[id] = d.copy(comments = d.comments.map { c ->
                        if (c.id == commentId) c.copy(helpfulCount = (c.helpfulCount + if (helpful) 1 else -1).coerceAtLeast(0)) else c
                    })
                }
            }
        }
    }

    override suspend fun flagContent(target: ContentTarget, targetId: String, reason: AbuseReason, note: String?) {
        gate(Phase.BEFORE)
        mutex.withLock { flags += FlagRecord(target, targetId, reason, note) }
    }

    override suspend fun sendMergeFeedback(incidentId: String, reason: MergeFeedbackReason, note: String?) {
        gate(Phase.BEFORE)
        mutex.withLock { mergeFeedback += MergeFeedbackRecord(incidentId, reason, note) }
    }

    override suspend fun disputeCategory(incidentId: String, suggested: Category, note: String?) {
        gate(Phase.BEFORE)
        mutex.withLock { categoryDisputes += DisputeRecord(incidentId, suggested, note) }
    }

    override suspend fun answerStillHappening(incidentId: String, answer: StillHappeningAnswer) {
        gate(Phase.BEFORE)
        mutex.withLock { stillHappeningAnswers += incidentId to answer }
    }

    private fun candidates(location: GeoPoint, category: Category, at: Instant): List<Incident> = incidents
        .filter { it.status != IncidentStatus.RESOLVED && it.canonicalCategory == category }
        .filter { Geo.distanceM(location, it.center) <= MERGE_RADIUS_M }
        .filter { Duration.between(it.lastActivityAt, at).abs() <= MERGE_WINDOW }
        .sortedBy { Geo.distanceM(location, it.center) }

    // ---------------- ReportBackend ----------------

    override suspend fun submitReport(payload: SubmitReportPayload): SubmitReportResult {
        gate(Phase.BEFORE)
        val stored = mutex.withLock {
            submitCalls[payload.id] = (submitCalls[payload.id] ?: 0) + 1
            serverReports.getOrPut(payload.id) { ServerReport(payload, clock.now()) }
        }
        // Putus setelah server menyimpan: klien mencoba ulang dengan id yang sama → tidak ada duplikat.
        gate(Phase.AFTER)
        return SubmitReportResult(payload.id, stored.receivedAt, ProcessingState.RECEIVED)
    }

    override suspend fun uploadPhoto(reportId: String, photoId: String, position: Int, bytes: ByteArray, onProgress: suspend (Float) -> Unit) {
        gate(Phase.BEFORE)
        config.photoRejection?.let { throw BackendException(it, "Foto ditolak server (simulator)") }
        val steps = config.uploadSteps.coerceAtLeast(1)
        for (i in 1..steps) {
            if (network.condition.value == NetworkCondition.OFFLINE) throw IOException("Tidak ada jaringan (simulator)")
            onProgress(i.toFloat() / steps)
        }
        mutex.withLock { uploadedPhotos[reportId to position] = UploadedPhoto(photoId, bytes.size) }
        gate(Phase.AFTER)
    }

    override suspend fun deletePhoto(reportId: String, photoId: String) {
        gate(Phase.BEFORE)
        mutex.withLock { uploadedPhotos.entries.removeAll { it.value.photoId == photoId } }
    }

    override suspend fun reportStatus(ids: List<String>): List<ReportStatusResult> {
        gate(Phase.BEFORE)
        return mutex.withLock { ids.mapNotNull { id -> serverReports[id]?.let { statusOf(it) } } }
    }

    private fun statusOf(r: ServerReport): ReportStatusResult {
        val elapsed = Duration.between(r.receivedAt, clock.now()).toMillis()
        val state = when {
            r.outcome != null -> r.outcome!!
            elapsed < config.matchingAfterMs -> ProcessingState.RECEIVED
            elapsed < config.finalAfterMs -> ProcessingState.MATCHING
            else -> resolveMatch(r)
        }
        val incident = r.incidentId?.let { id -> incidents.firstOrNull { it.id == id } }
        val place = if (r.payload.placeStreet == null) placeOf(r.payload.location) else null
        return ReportStatusResult(
            id = r.payload.id,
            processingState = state,
            incidentId = incident?.id,
            incidentTitle = incident?.title,
            canonicalCategory = incident?.canonicalCategory,
            outcomeDetail = when (state) {
                // Copy dari design/ui_kits/android/data-2.js.
                ProcessingState.MERGED -> "Bersama ${(incident?.reportCount ?: 1) - 1} laporan warga lain"
                ProcessingState.NEW_INCIDENT -> "Laporan pertama untuk kejadian ini."
                else -> null
            },
            placeStreet = place?.street,
            placeArea = place?.area,
        )
    }

    private fun resolveMatch(r: ServerReport): ProcessingState {
        val p = r.payload
        // Penggabungan otomatis (Keputusan tambahan #22): kandidat terdekat; Lainnya tidak pernah digabung otomatis.
        val chosen = if (p.reporterCategory == Category.OTHER) null else candidates(p.location, p.reporterCategory, p.reportedAt).firstOrNull()
        if (chosen != null) {
            val updated = chosen.copy(reportCount = chosen.reportCount + 1, lastReportAt = r.receivedAt, lastActivityAt = r.receivedAt)
            incidents[incidents.indexOf(chosen)] = updated
            r.incidentId = updated.id
            r.outcome = ProcessingState.MERGED
        } else {
            val now = r.receivedAt
            val place = placeOf(p.location)
            val street = p.placeStreet ?: place?.street ?: meta.userArea
            val created = Incident(
                id = "srv-" + p.id,
                title = "${CATEGORY_TITLE.getValue(p.reporterCategory)} di $street",
                canonicalCategory = p.reporterCategory,
                subtype = p.reporterSubtype,
                status = IncidentStatus.SINGLE_REPORT,
                statusChangedAt = now,
                center = p.location,
                street = street,
                areaShort = place?.area?.substringBefore(',') ?: meta.userArea,
                areaLong = place?.area,
                startedAt = p.reportedAt,
                lastReportAt = now,
                lastActivityAt = now,
                reportCount = 1,
                corroborationCount = 0,
                mediaCount = p.photoCount,
            )
            incidents += created
            r.incidentId = created.id
            r.outcome = ProcessingState.NEW_INCIDENT
        }
        return r.outcome!!
    }

    override suspend fun myReports(): List<OwnReport> {
        gate(Phase.BEFORE)
        return ownReports
    }

    override suspend fun submitAppeal(reportId: String, body: String) {
        gate(Phase.BEFORE)
        mutex.withLock {
            if (reportId in appeals) throw BackendException("appeal_exists", "Banding hanya bisa diajukan satu kali")
            if (body.trim().length !in APPEAL_LENGTH) throw BackendException("appeal_invalid", "Alasan banding 10–400 karakter")
            appeals[reportId] = body.trim()
        }
    }

    // ---------------- UserBackend ----------------

    override suspend fun profile(): UserProfile {
        gate(Phase.BEFORE)
        val base = decode(UserProfile.serializer(), "profile.json")
        val role = officerRole
        return base.copy(
            displayName = displayName ?: base.displayName,
            roles = if (role != null) listOf("citizen", "officer") else base.roles,
            officer = role,
        )
    }

    override suspend fun watchAreas(): List<WatchArea> {
        gate(Phase.BEFORE)
        return mutex.withLock { areas.map { a -> a.copy(activeIncidentCount = activeCountIn(a)) } }
    }

    /** Jumlah kejadian yang belum selesai di dalam lingkaran area. */
    private fun activeCountIn(a: WatchArea): Int =
        incidents.count { it.status != IncidentStatus.RESOLVED && Geo.distanceM(a.center, it.center) <= a.radiusM }

    override suspend fun saveWatchArea(area: WatchArea): WatchArea {
        gate(Phase.BEFORE)
        return mutex.withLock {
            if (area.radiusM !in WatchAreaRules.MIN_RADIUS_M..WatchAreaRules.MAX_RADIUS_M) {
                throw BackendException("radius_invalid", "Radius Area Pantau 500 m–3 km")
            }
            if (area.name.isBlank()) throw BackendException("name_required", "Nama area wajib diisi")
            val i = areas.indexOfFirst { it.id == area.id }
            if (i < 0 && areas.size >= WatchAreaRules.MAX_AREAS) throw BackendException("too_many_areas", "Maksimal 5 Area Pantau")
            val saved = area.copy(name = area.name.trim(), updatedAt = if (area.kind == WatchAreaKind.CURRENT) clock.now() else area.updatedAt)
            if (i < 0) areas += saved else areas[i] = saved
            saved.copy(activeIncidentCount = activeCountIn(saved))
        }
    }

    override suspend fun deleteWatchArea(id: String) {
        gate(Phase.BEFORE)
        mutex.withLock { areas.removeAll { it.id == id } }
    }

    override suspend fun setWatchAreaEnabled(id: String, enabled: Boolean) {
        gate(Phase.BEFORE)
        mutex.withLock {
            val i = areas.indexOfFirst { it.id == id }
            if (i >= 0) areas[i] = areas[i].copy(enabled = enabled)
        }
    }

    override suspend fun notifications(): List<AppNotification> {
        gate(Phase.BEFORE)
        return mutex.withLock { notificationList.map { if (it.id in readNotifications) it.copy(read = true) else it } }
    }

    override suspend fun markNotificationsRead(ids: List<String>) {
        gate(Phase.BEFORE)
        mutex.withLock { readNotifications += ids }
    }

    override suspend fun notificationSettings(): NotificationSettings {
        gate(Phase.BEFORE)
        return mutex.withLock { settings ?: decode(NotificationSettings.serializer(), "notification_settings.json").also { settings = it } }
    }

    override suspend fun saveNotificationSettings(settings: NotificationSettings) {
        gate(Phase.BEFORE)
        if (settings.notifyRadiusM !in WatchAreaRules.MIN_RADIUS_M..WatchAreaRules.MAX_RADIUS_M) {
            throw BackendException("radius_invalid", "Jarak notifikasi 500 m–3 km")
        }
        mutex.withLock { this.settings = settings }
    }

    override suspend fun saveDisplayName(name: String) {
        gate(Phase.BEFORE)
        val n = name.trim()
        if (n.length !in ProfileRules.NAME_MIN..ProfileRules.NAME_MAX) throw BackendException("name_invalid", "Nama tampilan 3–40 karakter")
        mutex.withLock { displayName = n }
    }

    override suspend fun recentSearches(): List<String> = decode(SearchFixture.serializer(), "search.json").recent
    override suspend fun searchPlaces(query: String, near: GeoPoint): List<SearchResult> {
        gate(Phase.BEFORE)
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return decode(SearchFixture.serializer(), "search.json").results.filter {
            it.name.lowercase().contains(q) || it.adminHierarchy.lowercase().contains(q)
        }
    }
    override suspend fun safetyContacts(): List<SafetyContact> = decode(ListSerializer(SafetyContact.serializer()), "safety_contacts.json")

    /** Belum ada pengajuan sampai pengguna mengirim (fixture `agency_application.json` dipakai sebagai contoh layar). */
    override suspend fun agencyApplication(): AgencyApplicationStatus? {
        gate(Phase.BEFORE)
        return mutex.withLock { application }
    }

    override suspend fun submitAgencyApplication(application: AgencyApplication, document: ByteArray?): AgencyApplicationStatus {
        gate(Phase.BEFORE)
        if (!application.email.trim().lowercase().endsWith(".go.id")) throw BackendException("email_invalid", "Email dinas wajib .go.id")
        if (application.scopes.isEmpty()) throw BackendException("scope_required", "Pilih minimal satu kategori")
        return mutex.withLock {
            val now = clock.now()
            AgencyApplicationStatus(
                agency = application.agency,
                submittedAt = now,
                etaDate = now.atZone(java.time.ZoneId.of("Asia/Jakarta")).toLocalDate().plusDays(AGENCY_REVIEW_DAYS).toString(),
                status = "pending",
            ).also { this.application = it }
        }
    }

    // ---------------- OfficerBackend ----------------

    private fun requireOfficer(): OfficerRole = officerRole ?: throw BackendException("not_officer", "Khusus akun instansi")

    private fun audit(officer: OfficerRole, kind: ChangeKind, action: String, reason: String?) = AuditEntry(
        id = "audit-own-${++auditSeq}",
        occurredAt = clock.now(),
        actorType = ActorType.AGENCY,
        // Riwayat perubahan memakai nama ringkas petugas ("Andi P.", data-4.js) — Keputusan tambahan 2026-10-11.
        actorDisplay = "${officer.agency} · ${id.sigapri.core.format.SigapFormat.shortName(officer.officerName)}",
        official = true,
        kind = kind,
        action = action,
        reason = reason,
    )

    override suspend fun publishOfficialUpdate(incidentId: String, body: String, sourceUrl: String?, notify: Boolean) {
        gate(Phase.BEFORE)
        mutex.withLock {
            val officer = requireOfficer()
            val text = body.trim()
            if (text.length !in OfficerRules.UPDATE_MIN..OfficerRules.UPDATE_MAX) throw BackendException("update_invalid", "Isi update 20–500 karakter")
            if (incidents.none { it.id == incidentId }) throw BackendException("not_found", "Kejadian tidak ditemukan")
            val now = clock.now()
            val d = details[incidentId] ?: IncidentDetail()
            // Copy aksi dari officer.jsx `OfficerFlow`.
            val update = OfficialUpdate("ou-own-${++auditSeq}", officer.agency, body = text, publishedAt = now, sourceUrl = sourceUrl?.takeIf { it.isNotBlank() })
            val action = "Update resmi diterbitkan" + if (notify) " dan dikirim ke warga sekitar" else ""
            details[incidentId] = d.copy(
                officialUpdates = listOf(update) + d.officialUpdates,
                changes = listOf(audit(officer, ChangeKind.UPDATE, action, null)) + d.changes,
            )
            updateIncident(incidentId) { it.copy(primaryAgency = it.primaryAgency ?: officer.agency, lastActivityAt = now) }
        }
    }

    override suspend fun changeIncidentStatus(incidentId: String, status: IncidentStatus, reason: String) {
        gate(Phase.BEFORE)
        mutex.withLock {
            val officer = requireOfficer()
            val inc = incidents.firstOrNull { it.id == incidentId } ?: throw BackendException("not_found", "Kejadian tidak ditemukan")
            if (!officer.canChangeStatus(inc)) throw BackendException("out_of_scope", "Di luar kewenangan ${officer.agency}")
            val why = reason.trim()
            if (why.length < OfficerRules.REASON_MIN) throw BackendException("reason_required", "Alasan wajib diisi")
            if (status == inc.status || status == IncidentStatus.SINGLE_REPORT) throw BackendException("status_invalid", "Status tidak berubah")
            val now = clock.now()
            updateIncident(incidentId) {
                it.copy(
                    status = status,
                    statusChangedAt = now,
                    lastActivityAt = now,
                    resolvedAt = if (status == IncidentStatus.RESOLVED) now else null,
                    resolvedBy = if (status == IncidentStatus.RESOLVED) officer.agency else it.resolvedBy,
                    primaryAgency = it.primaryAgency ?: officer.agency,
                )
            }
            val d = details[incidentId] ?: IncidentDetail()
            val notice = OfficialUpdate("ou-own-${++auditSeq}", officer.agency, body = "Status diubah menjadi ${STATUS_LABEL.getValue(status)}. Alasan: $why.", publishedAt = now)
            val action = "Status diubah ${STATUS_LABEL.getValue(inc.status)} → ${STATUS_LABEL.getValue(status)}"
            details[incidentId] = d.copy(
                officialUpdates = listOf(notice) + d.officialUpdates,
                changes = listOf(audit(officer, ChangeKind.STATUS, action, why)) + d.changes,
            )
        }
    }

    override suspend fun splitReports(incidentId: String, reportIds: List<String>, reason: String) {
        gate(Phase.BEFORE)
        mutex.withLock {
            val officer = requireOfficer()
            val inc = incidents.firstOrNull { it.id == incidentId } ?: throw BackendException("not_found", "Kejadian tidak ditemukan")
            // Memisahkan laporan mengubah struktur kejadian → hanya dalam kewenangan, sama dengan ubah status.
            if (!officer.canChangeStatus(inc)) throw BackendException("out_of_scope", "Di luar kewenangan ${officer.agency}")
            val why = reason.trim()
            if (why.length < OfficerRules.REASON_MIN) throw BackendException("reason_required", "Alasan wajib diisi")
            val d = details[incidentId] ?: IncidentDetail()
            val moved = d.reports.filter { it.id in reportIds }
            if (moved.isEmpty()) throw BackendException("reports_required", "Pilih laporan yang dipisahkan")
            val now = clock.now()
            val action = "${moved.size} laporan dipisahkan menjadi kejadian baru"
            val newId = "split-${++auditSeq}-$incidentId"
            incidents += inc.copy(
                id = newId,
                slug = null,
                // Status naik setelah 3 akun berbeda (CLAUDE.md » Angka ambang); laporan publik palsu tanpa id akun → per laporan.
                status = if (moved.size >= STATUS_ACCOUNTS) IncidentStatus.ACTIVE else IncidentStatus.SINGLE_REPORT,
                statusChangedAt = now,
                startedAt = moved.minOf { it.reportedAt },
                lastReportAt = moved.maxOf { it.reportedAt },
                lastActivityAt = now,
                reportCount = moved.size,
                corroborationCount = 0,
                commentCount = 0,
                mediaCount = moved.sumOf { it.photoCount },
                aiSummary = null,
                inconsistency = null,
                mediaPreview = emptyList(),
            )
            details[newId] = IncidentDetail(reports = moved, changes = listOf(audit(officer, ChangeKind.SPLIT, action, why)))
            details[incidentId] = d.copy(reports = d.reports - moved.toSet(), changes = listOf(audit(officer, ChangeKind.SPLIT, action, why)) + d.changes)
            updateIncident(incidentId) { it.copy(reportCount = (it.reportCount - moved.size).coerceAtLeast(1), lastActivityAt = now, inconsistency = null) }
        }
    }

    companion object {
        /** Ambang penggabungan (keputusan-produk §2, CLAUDE.md » Angka ambang). */
        const val MERGE_RADIUS_M = 300.0
        val MERGE_WINDOW: Duration = Duration.ofMinutes(90)

        /** Radius "Saya melihat ini" (CLAUDE.md » Angka ambang). */
        const val CORROBORATION_RADIUS_M = 500.0

        /** Status naik dari "Belum terkonfirmasi" setelah 3 akun berbeda (CLAUDE.md » Angka ambang). */
        const val STATUS_ACCOUNTS = 3

        /** Nama komentar anonim (detail-screen.jsx `postComment`). */
        const val ANONYMOUS_NAME = "Warga (anonim)"

        /** Jangkauan geocoder palsu. */
        private const val PLACE_RADIUS_M = 1_000.0

        /** Panjang alasan banding (my-reports.jsx: min 10, TextArea maks 400; data-contract `appeals.text`). */
        val APPEAL_LENGTH = 10..400

        /** "Verifikasi manual · perkiraan 2–3 hari kerja" (agency-apply.jsx) — tenggat contoh 3 hari. */
        private const val AGENCY_REVIEW_DAYS = 3L

        /** Label status untuk teks yang dibuat server (Riwayat perubahan, update status). */
        val STATUS_LABEL = mapOf(
            IncidentStatus.SINGLE_REPORT to "Belum terkonfirmasi", IncidentStatus.ACTIVE to "Berlangsung",
            IncidentStatus.MONITORING to "Mereda", IncidentStatus.RESOLVED to "Selesai",
        )

        /**
         * Petugas contoh (officer.jsx `OFFICER`, `OFFICER_DAMKAR`); kewenangan BPBD tanpa `road` (Keputusan tambahan #5).
         * Wilayah Andi Pratama = admin/data.js `scopeText` "Jakarta Timur & Jakarta Pusat" (sama dengan panel moderasi).
         */
        val OFFICER_BPBD = OfficerRole(
            "BPBD DKI Jakarta", "Andi Pratama", listOf(Category.FLOOD, Category.LANDSLIDE, Category.OTHER), regions = listOf("Jakarta Timur", "Jakarta Pusat"),
        )
        val OFFICER_DAMKAR = OfficerRole("Damkar Jakarta Timur", "Rizal Hakim", listOf(Category.FIRE), regions = listOf("Jakarta Timur"))

        private val ISO_INSTANT = Regex("""^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(\.\d+)?Z$""")

        /** Judul kejadian baru buatan server palsu (pola judul fixture: "Banjir di Jl. …"). */
        private val CATEGORY_TITLE = mapOf(
            Category.FIRE to "Kebakaran", Category.FLOOD to "Banjir", Category.ROAD to "Jalan tertutup",
            Category.LANDSLIDE to "Longsor", Category.OTHER to "Lainnya",
        )
    }
}

@kotlinx.serialization.Serializable
internal data class FixtureMeta(
    @kotlinx.serialization.Serializable(id.sigapri.core.model.InstantSerializer::class) val anchor: Instant,
    val userLocation: GeoPoint,
    val userArea: String,
)
