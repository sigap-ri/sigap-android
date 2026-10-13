package id.sigapri.screens

import id.sigapri.content.AppContent
import id.sigapri.core.data.fake.FakeBackend
import id.sigapri.core.data.geo.Geo
import id.sigapri.core.location.UserLocation
import id.sigapri.core.model.AgencyApplicationStatus
import id.sigapri.core.model.AppNotification
import id.sigapri.core.model.Category
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentDetail
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.NotificationSettings
import id.sigapri.core.model.OwnReport
import id.sigapri.core.model.SafetyContact
import id.sigapri.core.model.SearchResult
import id.sigapri.core.model.SigapJson
import id.sigapri.core.model.UserProfile
import id.sigapri.core.model.WatchArea
import id.sigapri.core.platform.NetworkSimulator
import id.sigapri.core.platform.SigapClock
import id.sigapri.feature.detail.DetailUiState
import id.sigapri.feature.home.HomeUiState
import id.sigapri.feature.home.IncidentItem
import id.sigapri.feature.profile.AgencyDocument
import id.sigapri.feature.profile.AgencyFormState
import id.sigapri.feature.profile.ProfileUiState
import id.sigapri.feature.report.FormDraft
import id.sigapri.feature.report.FormPhoto
import id.sigapri.feature.report.ReportFormUiState
import id.sigapri.feature.reports.MyReportsUiState
import kotlinx.coroutines.runBlocking
import java.io.File
import java.time.Duration
import java.time.Instant

/**
 * Data layar untuk screenshot test, dari fixture yang sama dengan varian mock (tools/fixtures). Jam dibekukan di
 * jangkar fixture (2026-09-26 17.30 WIB) sehingga waktu relatif stabil antar-run.
 */
object ScreenFixtures {
    private val root = File(System.getProperty("sigap.repoRoot") ?: error("sigap.repoRoot tidak diset"))
    private val dir = File(root, "android/app/src/mock/assets/fixtures")
    val ANCHOR: Instant = Instant.parse("2026-09-26T10:30:00Z")
    private val clock = SigapClock { ANCHOR }
    val backend: FakeBackend by lazy { FakeBackend({ File(dir, it).readText() }, clock, NetworkSimulator()) }

    val user: UserLocation by lazy { UserLocation(backend.userLocation, backend.userArea, 15) }
    val bandung = UserLocation(GeoPoint(-6.9175, 107.6191), "Braga", 25)

    fun id(slug: String): String = backend.incidentIdBySlug(slug) ?: error("slug tak dikenal: $slug")
    fun incident(slug: String): Incident = runBlocking { backend.incident(id(slug))!! }
    fun detail(slug: String): IncidentDetail = runBlocking { backend.incidentDetail(id(slug))!! }

    fun items(at: UserLocation? = user): List<IncidentItem> {
        val all = runBlocking { backend.nearbyIncidents(user.point, 50_000, includeResolved = true) }
        return all.map { inc ->
            IncidentItem(inc, at?.let { Geo.distanceM(it.point, inc.center) }, at?.let { Geo.bearingDeg(it.point, inc.center) })
        }.sortedBy { it.distanceM ?: Double.MAX_VALUE }
    }

    /** "Offline · data terakhir 10.32" (home-screen.jsx `lastSync`). */
    val lastSyncOffline: Instant = Instant.parse("2026-09-26T03:32:00Z")

    fun home(
        online: Boolean = true,
        at: UserLocation? = user,
        incidents: List<IncidentItem> = items(at),
        loading: Boolean = false,
        failed: Boolean = false,
        lastSync: Instant? = ANCHOR,
        pending: Int = 0,
    ) = HomeUiState(
        now = ANCHOR,
        online = online,
        loading = loading,
        loadFailed = failed,
        lastSync = lastSync,
        pendingReports = pending,
        user = at,
        incidents = incidents,
        unread = 3,
    )

    fun detailState(
        slug: String,
        distanceM: Double? = null,
        tip: Boolean = false,
        incident: Incident = incident(slug),
        detail: IncidentDetail? = detail(slug),
        loading: Boolean = false,
        failed: Boolean = false,
        online: Boolean = true,
        adjustment: id.sigapri.core.model.CategoryAdjustment? = null,
    ) = DetailUiState(
        now = ANCHOR,
        incident = incident,
        detail = detail,
        loading = loading,
        failed = failed,
        online = online,
        lastSync = Instant.parse("2026-09-26T09:40:00Z"),
        distanceM = distanceM ?: Geo.distanceM(user.point, incident.center),
        tipVisible = tip,
        adjustment = adjustment,
        myName = "Rina S.",
        anonDefault = true,
    )

    val ownReports: List<OwnReport> by lazy { runBlocking { backend.myReports() } }

    // ---------------- Membuat laporan (Tahap 5) ----------------

    /** Lokasi form di design (data-2.js `place`): Jl. Kemanggisan Raya · -6,1912, 106,7879. */
    val kemanggisan = UserLocation(GeoPoint(-6.1912, 106.7879), "Kemanggisan", 15)

    /** Satu foto draf "17.10" ±1,1 MB (report-form.jsx `media`); berkas tidak ada → ubin placeholder. */
    val formPhoto = FormPhoto("/tidak-ada/foto-1.jpg", 1_153_434, Instant.parse("2026-09-26T10:10:00Z"))

    fun form(
        online: Boolean = true,
        user: UserLocation? = kemanggisan,
        draft: FormDraft = FormDraft(photos = listOf(formPhoto)),
    ) = ReportFormUiState(
        now = ANCHOR,
        draft = draft,
        user = user,
        online = online,
        lastSync = lastSyncOffline,
        place = if (online && user != null) runBlocking { backend.placeAt(user.point) } else null,
    )

    /** Sheet serupa: pengguna ±120 m dari "Banjir Jalan Kemanggisan Raya" (report-form.jsx "120 m darimu"). */
    fun reports(list: List<OwnReport> = ownReports) = MyReportsUiState(now = ANCHOR, reports = list, loaded = true)
    val searchRecent: List<String> by lazy { runBlocking { backend.recentSearches() } }
    fun search(q: String): List<SearchResult> = runBlocking { backend.searchPlaces(q, user.point) }
    val contacts: List<SafetyContact> by lazy { runBlocking { backend.safetyContacts() } }

    // ---------------- Onboarding, Area Pantau, notifikasi, profil, petugas (Tahap 6) ----------------

    /** Isi statis aplikasi (assets/content) — berkas yang sama dengan yang dibundel. */
    val content: AppContent by lazy { AppContent { File(root, "android/app/src/main/assets/content/$it").readText() } }

    val watchAreas: List<WatchArea> by lazy { runBlocking { backend.watchAreas() } }
    val notifications: List<AppNotification> by lazy { runBlocking { backend.notifications() } }
    val notifSettings: NotificationSettings by lazy { runBlocking { backend.notificationSettings() } }
    val userProfile: UserProfile by lazy { runBlocking { backend.profile() } }

    /** Profil seperti ProfileViewModel: 3 area (semua memberi notifikasi), belum ada pengajuan instansi. */
    fun profile() = ProfileUiState(
        profile = userProfile,
        anonDefault = true,
        areaCount = watchAreas.size,
        areasNotifying = watchAreas.any { it.enabled },
        hasApplication = false,
        version = "0.1.0",
    )

    /** Riwayat seperti HistoryViewModel: kejadian selesai ≤ 90 hari, terbaru dulu. */
    fun history(): List<Incident> = runBlocking { backend.nearbyIncidents(user.point, 20_000, includeResolved = true) }
        .filter { it.status == IncidentStatus.RESOLVED && Duration.between(it.resolvedAt ?: it.lastActivityAt, ANCHOR) <= Duration.ofDays(90) }
        .sortedByDescending { it.resolvedAt ?: it.lastActivityAt }

    /** Pengajuan akun instansi terisi seperti agency-apply.jsx (nilai awal tiap langkah). */
    fun agencyForm(step: Int) = AgencyFormState(
        step = step,
        agency = content.agencyForm.agencies.first(),
        scopes = setOf(Category.FLOOD, Category.LANDSLIDE),
        email = "andi.pratama@bpbd.jakarta.go.id",
        employeeId = "198703142010011007",
        document = if (step >= 1) AgencyDocument("surat-tugas.pdf", 480L * 1024) else null,
        agree = step >= 2,
    )

    /** Contoh layar "Pengajuan diperiksa" (fixture `agency_application.json`). */
    val agencyPending: AgencyApplicationStatus by lazy {
        SigapJson.decodeFromString(AgencyApplicationStatus.serializer(), File(dir, "agency_application.json").readText())
    }

    /** Isi contoh "Tulis Update Resmi" (officer.jsx `OfficialUpdateForm`). */
    const val OFFICIAL_UPDATE_SAMPLE =
        "Tinggi muka air Pos Manggarai turun ke Siaga 3 pukul 17.00. Posko GOR Jatinegara tetap buka untuk warga Kampung Melayu dan Bukit Duri."
}
