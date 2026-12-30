package id.sigapri.core.model

import kotlinx.serialization.Serializable
import java.time.Instant

/** Titik lokasi WGS84 (derajat desimal). */
@Serializable
data class GeoPoint(val lat: Double, val lng: Double)

@Serializable
data class AiSummary(
    val summary: String,
    @Serializable(InstantSerializer::class) val generatedAt: Instant,
    val basisReportCount: Int,
)

@Serializable
data class MediaPreview(val kind: MediaKind = MediaKind.PHOTO, val sensitive: Boolean = false, val thumbUrl: String? = null)

/** Penanda inkonsistensi di level KEJADIAN (warna netral), tidak pernah per laporan. */
@Serializable
data class Inconsistency(
    val title: String,
    val body: String? = null,
    @Serializable(InstantSerializer::class) val detectedAt: Instant,
)

/** Satu kejadian (Incident) — gabungan banyak laporan, satu pin di peta. */
@Serializable
data class Incident(
    val id: String,
    val slug: String? = null,
    val title: String,
    val canonicalCategory: Category,
    val subtype: OtherSubtype? = null,
    val status: IncidentStatus,
    @Serializable(InstantSerializer::class) val statusChangedAt: Instant,
    val center: GeoPoint,
    val street: String,
    val areaShort: String,
    val areaLong: String? = null,
    @Serializable(InstantSerializer::class) val startedAt: Instant,
    @Serializable(InstantSerializer::class) val lastReportAt: Instant,
    @Serializable(InstantSerializer::class) val lastActivityAt: Instant,
    @Serializable(InstantSerializer::class) val resolvedAt: Instant? = null,
    val resolvedBy: String? = null,
    val reportCount: Int,
    val corroborationCount: Int,
    val commentCount: Int = 0,
    val mediaCount: Int = 0,
    val primaryAgency: String? = null,
    val commentsOpen: Boolean = true,
    val inconsistency: Inconsistency? = null,
    val aiSummary: AiSummary? = null,
    val mediaPreview: List<MediaPreview> = emptyList(),
    /** Pengguna pernah melapor/mengonfirmasi kejadian ini (filter "Laporan saya" di Riwayat). */
    val viewerParticipated: Boolean = false,
)

/** Imbauan instansi — sumber GuidanceBar. Tidak pernah dari ringkasan AI. */
@Serializable
data class Guidance(val text: String, val agency: String, @Serializable(InstantSerializer::class) val issuedAt: Instant)

@Serializable
data class OfficialUpdate(
    val id: String,
    val agency: String,
    val title: String? = null,
    val body: String,
    @Serializable(InstantSerializer::class) val publishedAt: Instant,
    val sourceUrl: String? = null,
)

/** Laporan warga seperti terlihat publik di Detail (tanpa identitas akun). */
@Serializable
data class PublicReport(
    val id: String,
    val displayName: String,
    val distanceM: Int? = null,
    val text: String,
    @Serializable(InstantSerializer::class) val reportedAt: Instant,
    @Serializable(InstantSerializer::class) val receivedAt: Instant,
    val photoCount: Int = 0,
)

@Serializable
data class Comment(
    val id: String,
    val authorType: AuthorType,
    val displayName: String? = null,
    val agency: String? = null,
    val text: String,
    @Serializable(InstantSerializer::class) val createdAt: Instant,
    val helpfulCount: Int = 0,
    val authorDistanceM: Int? = null,
)

/** Satu entri "Riwayat perubahan" publik. Setiap perubahan status & update resmi wajib aktor + alasan. */
@Serializable
data class AuditEntry(
    val id: String,
    @Serializable(InstantSerializer::class) val occurredAt: Instant,
    val actorType: ActorType,
    val actorDisplay: String,
    val official: Boolean = false,
    val kind: ChangeKind,
    val action: String,
    val reason: String? = null,
)

@Serializable
data class MediaItem(
    val id: String,
    val kind: MediaKind = MediaKind.PHOTO,
    val sensitive: Boolean = false,
    @Serializable(InstantSerializer::class) val capturedAt: Instant? = null,
    val reporterName: String? = null,
    /** Alamat foto di server; null = belum ada gambar (data contoh varian mock). */
    val url: String? = null,
    val thumbUrl: String? = null,
)

@Serializable
data class MergedFrom(val title: String)

/**
 * Keadaan pengguna terhadap satu kejadian (data-contract `incident_detail.viewer`, api-gaps G16). Jarak ke lokasi
 * dihitung klien dari lokasi perangkat; server tetap memeriksa radius 500 m saat konfirmasi.
 */
@Serializable
data class ViewerState(
    val following: Boolean = false,
    val corroborated: Boolean = false,
    val helpfulComments: List<String> = emptyList(),
)

@Serializable
data class IncidentDetail(
    val guidance: Guidance? = null,
    val officialUpdates: List<OfficialUpdate> = emptyList(),
    val aiSummary: AiSummary? = null,
    val reports: List<PublicReport> = emptyList(),
    val comments: List<Comment> = emptyList(),
    val changes: List<AuditEntry> = emptyList(),
    val media: List<MediaItem> = emptyList(),
    val mergedFrom: MergedFrom? = null,
    val viewer: ViewerState = ViewerState(),
)

/** Foto milik laporan sendiri, status per file (terpisah dari status teks). */
@Serializable
data class OwnPhoto(
    val id: String,
    val position: Int,
    val name: String,
    val state: PhotoUploadState,
    val progress: Float = 0f,
    val bytesTotal: Long? = null,
    val bytesUploaded: Long? = null,
)

@Serializable
data class ReportModeration(
    val state: ModerationState,
    @Serializable(InstantSerializer::class) val at: Instant? = null,
    @Serializable(InstantSerializer::class) val dueAt: Instant? = null,
    val reason: String? = null,
    val appealed: Boolean = false,
)

/** Catatan "Kategori disesuaikan" — kategori pelapor tetap disimpan, kanonik di field terpisah. */
@Serializable
data class CategoryAdjustment(
    val title: String,
    val body: String? = null,
    @Serializable(InstantSerializer::class) val at: Instant? = null,
)

/** Laporan milik sendiri seperti di "Laporan Saya" (gabungan outbox lokal + status server). */
@Serializable
data class OwnReport(
    val id: String,
    val reporterCategory: Category,
    val reporterSubtype: OtherSubtype? = null,
    val canonicalCategory: Category? = null,
    val text: String,
    val placeStreet: String? = null,
    val placeArea: String? = null,
    val location: GeoPoint,
    @Serializable(InstantSerializer::class) val reportedAt: Instant,
    @Serializable(InstantSerializer::class) val receivedAt: Instant? = null,
    val syncState: ReportSyncState,
    val incidentId: String? = null,
    val incidentTitle: String? = null,
    val outcomeDetail: String? = null,
    val photos: List<OwnPhoto> = emptyList(),
    val moderation: ReportModeration? = null,
    val adjustment: CategoryAdjustment? = null,
)

@Serializable
data class AppNotification(
    val id: String,
    val type: NotificationType,
    val incidentId: String? = null,
    val category: Category? = null,
    val status: IncidentStatus? = null,
    val icon: String? = null,
    val agency: String? = null,
    val context: String? = null,
    val title: String,
    val body: String? = null,
    @Serializable(InstantSerializer::class) val createdAt: Instant,
    val read: Boolean = false,
)

@Serializable
data class WatchArea(
    val id: String,
    val kind: WatchAreaKind,
    val name: String,
    val address: String? = null,
    val center: GeoPoint,
    val radiusM: Int,
    val enabled: Boolean = true,
    val activeIncidentCount: Int = 0,
    @Serializable(InstantSerializer::class) val updatedAt: Instant? = null,
)

@Serializable
data class ProfileStats(val reportsSent: Int = 0, val reportsMerged: Int = 0, val confirmationsGiven: Int = 0)

/**
 * Keanggotaan akun instansi (officer_memberships): instansi, nama petugas, kategori + wilayah kewenangan.
 * [regions] kosong = seluruh wilayah instansi. Mode petugas hanya tampil bila profil memuat peran ini.
 */
@Serializable
data class OfficerRole(
    val agency: String,
    val officerName: String,
    val scope: List<Category>,
    val regions: List<String> = emptyList(),
) {
    fun inScope(incident: Incident): Boolean = incident.canonicalCategory in scope

    /** Wilayah dari `area_long` ("…, Jakarta Timur"); wilayah tidak diketahui → diserahkan ke pemeriksaan server. */
    fun inRegion(incident: Incident): Boolean {
        if (regions.isEmpty()) return true
        val area = incident.areaLong ?: return true
        return regions.any { area.contains(it, ignoreCase = true) }
    }

    /** Ubah status hanya di dalam kategori DAN wilayah kewenangan (prompt Tahap 6). Update resmi tetap boleh. */
    fun canChangeStatus(incident: Incident): Boolean = inScope(incident) && inRegion(incident)
}

@Serializable
data class UserProfile(
    val displayName: String,
    val email: String,
    @Serializable(InstantSerializer::class) val joinedAt: Instant,
    val homeAreaLabel: String? = null,
    val anonDefault: Boolean = false,
    val stats: ProfileStats = ProfileStats(),
    val roles: List<String> = listOf("citizen"),
    val officer: OfficerRole? = null,
)

/** Isi pengajuan akun instansi (agency-apply.jsx, 3 langkah). Email wajib berdomain `.go.id` (Keputusan tambahan #9). */
@Serializable
data class AgencyApplication(
    val agency: String,
    val scopes: List<Category>,
    val email: String,
    val employeeId: String,
    val documentName: String,
)

@Serializable
data class NotificationSettings(
    val types: Map<String, Boolean>,
    val quietEnabled: Boolean,
    val quietFrom: String,
    val quietTo: String,
    /** Default = nilai awal settings.jsx (jarak 2 km, konten sensitif disembunyikan); server mengisi nilai pengguna. */
    val notifyRadiusM: Int = 2000,
    val sensitiveMedia: SensitiveMediaMode = SensitiveMediaMode.HIDE,
    val wifiOnlyMedia: Boolean = true,
)

@Serializable
data class SearchResult(
    val kind: SearchResultKind,
    val name: String,
    val adminHierarchy: String,
    val distanceM: Int? = null,
    val activeIncidentCount: Int = 0,
    val activeCategory: Category? = null,
    /** Titik tempat untuk memusatkan peta (api-gaps G18). */
    val center: GeoPoint? = null,
    /** Kejadian berlangsung utama di tempat ini — dibuka langsung saat hasil dipilih (api-gaps G18). */
    val incidentId: String? = null,
)

@Serializable
data class SearchFixture(val recent: List<String>, val results: List<SearchResult>)

@Serializable
data class SafetyContact(val name: String, val channel: ContactChannel, val emergency: Boolean = false, val selected: Boolean = false)

@Serializable
data class AgencyApplicationStatus(
    val agency: String,
    @Serializable(InstantSerializer::class) val submittedAt: Instant,
    val etaDate: String,
    val status: String,
)
