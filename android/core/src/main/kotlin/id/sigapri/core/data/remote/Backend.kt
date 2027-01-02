package id.sigapri.core.data.remote

import id.sigapri.core.model.AbuseReason
import id.sigapri.core.model.AgencyApplication
import id.sigapri.core.model.AgencyApplicationStatus
import id.sigapri.core.model.AppNotification
import id.sigapri.core.model.CategoryAdjustment
import id.sigapri.core.model.Category
import id.sigapri.core.model.Comment
import id.sigapri.core.model.ContentTarget
import id.sigapri.core.model.MergeFeedbackReason
import id.sigapri.core.model.StillHappeningAnswer
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentDetail
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.InstantSerializer
import id.sigapri.core.model.NotificationSettings
import id.sigapri.core.model.OtherSubtype
import id.sigapri.core.model.OwnReport
import id.sigapri.core.model.ProcessingState
import id.sigapri.core.model.ReportModeration
import id.sigapri.core.model.SafetyContact
import id.sigapri.core.model.SearchResult
import id.sigapri.core.model.UserProfile
import id.sigapri.core.model.WatchArea
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import java.time.Instant

/*
 * Kontrak backend sisi klien (docs/data-contract.md §3). Diimplementasikan oleh FakeBackend (varian mock) dan
 * klien sigap-be (varian prod, :app/src/prod). Aturan kesalahan:
 *  - kegagalan jaringan / timeout → java.io.IOException  (worker mencoba ulang dengan backoff)
 *  - penolakan server (validasi, izin) → [BackendException] (teks laporan: permanen, tidak dicoba ulang;
 *    foto & cek status tetap dicoba ulang dengan backoff — CLAUDE.md » Keputusan tambahan #12)
 */

/** Penolakan server yang tidak akan berubah bila dicoba ulang (mis. 4xx validasi). */
class BackendException(val code: String, message: String) : Exception(message)

/** Isi RPC `submit_report`. [id] UUID klien = kunci idempotensi; kirim ulang mengembalikan baris yang sama. */
@Serializable
data class SubmitReportPayload(
    val id: String,
    val reporterCategory: Category,
    val reporterSubtype: OtherSubtype? = null,
    val text: String,
    val location: GeoPoint,
    val gpsAccuracyM: Int? = null,
    val pinShiftM: Int = 0,
    val isAnonymous: Boolean = false,
    @Serializable(InstantSerializer::class) val reportedAt: Instant,
    val photoCount: Int = 0,
    /** Nama jalan hasil geocode di HP (petunjuk; server tetap menghitung `place_*`, api-gaps G5). */
    val placeStreet: String? = null,
)

@Serializable
data class SubmitReportResult(
    val id: String,
    @Serializable(InstantSerializer::class) val receivedAt: Instant,
    val processingState: ProcessingState,
)

/** Hasil RPC `report_status` untuk satu laporan milik sendiri. */
@Serializable
data class ReportStatusResult(
    val id: String,
    val processingState: ProcessingState,
    val incidentId: String? = null,
    val incidentTitle: String? = null,
    val canonicalCategory: Category? = null,
    val outcomeDetail: String? = null,
    val moderation: ReportModeration? = null,
    val adjustment: CategoryAdjustment? = null,
    /** Alamat hasil geocode server — melengkapi laporan yang dikirim tanpa alamat (form offline, api-gaps G5). */
    val placeStreet: String? = null,
    val placeArea: String? = null,
)

interface IncidentBackend {
    /** RPC `nearby_incidents`. */
    suspend fun nearbyIncidents(center: GeoPoint, radiusM: Int, includeResolved: Boolean = false): List<Incident>

    /** Satu kejadian (mis. dibuka dari notifikasi walau di luar radius cache); null bila tidak ada. */
    suspend fun incident(id: String): Incident?

    /** RPC `incident_detail`; null bila kejadian tidak ada. */
    suspend fun incidentDetail(id: String): IncidentDetail?

    // ---- Aksi warga di Detail (data-contract §3). Butuh jaringan; UI menonaktifkannya saat offline. ----

    /** "Saya melihat ini" — server menolak bila > 500 m dari titik pusat ([BackendException]). */
    suspend fun corroborate(incidentId: String, at: GeoPoint)
    suspend fun uncorroborate(incidentId: String)
    suspend fun setFollowing(incidentId: String, following: Boolean)

    /** Komentar warga (flag `citizenComments`): masuk wajib, 5/jam, tanpa tautan/nomor HP — ditegakkan server juga. */
    suspend fun postComment(incidentId: String, body: String, anonymous: Boolean, at: GeoPoint?): Comment
    suspend fun setHelpful(commentId: String, helpful: Boolean)

    suspend fun flagContent(target: ContentTarget, targetId: String, reason: AbuseReason, note: String?)
    suspend fun sendMergeFeedback(incidentId: String, reason: MergeFeedbackReason, note: String?)
    suspend fun disputeCategory(incidentId: String, suggested: Category, note: String?)
    suspend fun answerStillHappening(incidentId: String, answer: StillHappeningAnswer)
}

interface ReportBackend {
    suspend fun submitReport(payload: SubmitReportPayload): SubmitReportResult

    /** Unggah satu foto. Idempoten per (reportId, position); [photoId] = `media_id` di sigap-be. */
    suspend fun uploadPhoto(reportId: String, photoId: String, position: Int, bytes: ByteArray, onProgress: suspend (Float) -> Unit)

    /** Hapus satu foto laporan sendiri dari server. */
    suspend fun deletePhoto(reportId: String, photoId: String)

    suspend fun reportStatus(ids: List<String>): List<ReportStatusResult>

    /** Laporan milik sendiri yang sudah ada di server (dipakai mengisi "Laporan Saya" di perangkat baru / mock). */
    suspend fun myReports(): List<OwnReport>

    /**
     * Banding atas laporan sendiri yang dihapus moderator (RPC `submit_report_appeal`): sekali per laporan, ditinjau
     * moderator lain paling lambat 3×24 jam kerja. Ditolak server ([BackendException]) bila sudah pernah banding.
     */
    suspend fun submitAppeal(reportId: String, body: String)
}

interface UserBackend {
    suspend fun profile(): UserProfile
    suspend fun watchAreas(): List<WatchArea>
    suspend fun notifications(): List<AppNotification>
    suspend fun notificationSettings(): NotificationSettings
    suspend fun recentSearches(): List<String>
    suspend fun searchPlaces(query: String, near: GeoPoint): List<SearchResult>
    suspend fun safetyContacts(): List<SafetyContact>
    suspend fun agencyApplication(): AgencyApplicationStatus?

    /** Tambah/ubah Area Pantau (id baru = UUID klien). Server menegakkan maks 5 area & radius 500 m–3 km. */
    suspend fun saveWatchArea(area: WatchArea): WatchArea
    suspend fun deleteWatchArea(id: String)
    suspend fun setWatchAreaEnabled(id: String, enabled: Boolean)

    suspend fun markNotificationsRead(ids: List<String>)
    suspend fun saveNotificationSettings(settings: NotificationSettings)
    suspend fun saveDisplayName(name: String)

    /**
     * Pengajuan akun instansi; diperiksa manual admin (2 persetujuan admin berbeda). [document] = isi surat tugas /
     * kartu pegawai (PDF atau foto, maks 5 MB), disimpan di bucket privat `agency-docs`.
     */
    suspend fun submitAgencyApplication(application: AgencyApplication, document: ByteArray? = null): AgencyApplicationStatus
}

/** Sesi masuk. Email tidak pernah ditampilkan ke warga lain. */
@Serializable
data class AuthSession(val userId: String, val email: String)

/**
 * Masuk / daftar dengan email + kata sandi (sigap-be `/api/auth`). Ditolak server → [BackendException]
 * ([AuthErrors]); jaringan → IOException.
 */
interface AuthBackend {
    val session: StateFlow<AuthSession?>
    suspend fun signIn(email: String, password: String): AuthSession
    suspend fun signUp(name: String, email: String, password: String): AuthSession
    suspend fun signOut()
}

object AuthErrors {
    const val INVALID_CREDENTIALS = "invalid_credentials"
    const val EMAIL_TAKEN = "email_taken"
}

/** Batas akun di sigap-be (`auth.controller.ts`). */
object AuthRules {
    const val PASSWORD_MIN = 8
    private val EMAIL = Regex("""[^\s@]+@[^\s@]+\.[^\s@]+""")
    fun isEmail(value: String): Boolean = EMAIL.matches(value.trim())
}

/**
 * Aksi mode petugas (officer.jsx). Setiap aksi tercatat di Riwayat perubahan atas nama instansi + petugas; ubah status
 * dan pisahkan laporan WAJIB alasan; ubah status hanya di dalam kategori & wilayah kewenangan (ditolak server dengan
 * [BackendException] `out_of_scope`).
 */
interface OfficerBackend {
    suspend fun publishOfficialUpdate(incidentId: String, body: String, sourceUrl: String?, notify: Boolean)
    suspend fun changeIncidentStatus(incidentId: String, status: IncidentStatus, reason: String)
    suspend fun splitReports(incidentId: String, reportIds: List<String>, reason: String)
}

/** Batas Area Pantau (keputusan-produk §3, CLAUDE.md » Angka ambang). */
object WatchAreaRules {
    const val MAX_AREAS = 5
    const val MIN_RADIUS_M = 500
    const val MAX_RADIUS_M = 3_000
    const val STEP_M = 500
    const val DEFAULT_RADIUS_M = 1_000
}

/** Nama tampilan profil (minimal 3 = aturan `nama` sigap-be). */
object ProfileRules {
    const val NAME_MIN = 3
    const val NAME_MAX = 40
}

/**
 * Batas isi aksi petugas (officer.jsx: update ≥ 20 karakter, alasan ≥ 5; data-contract `official_updates.body`).
 * Batas atas alasan (200) = `android:maxLength` di sheet petugas.
 */
object OfficerRules {
    const val UPDATE_MIN = 20
    const val UPDATE_MAX = 500
    const val REASON_MIN = 5
}
