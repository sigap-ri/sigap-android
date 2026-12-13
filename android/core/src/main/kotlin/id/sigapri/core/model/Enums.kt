package id.sigapri.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Kategori kejadian (docs/data-contract.md §1). Kategori pelapor dan kategori kanonik disimpan terpisah. */
@Serializable
enum class Category {
    @SerialName("fire") FIRE,
    @SerialName("flood") FLOOD,
    @SerialName("road") ROAD,
    @SerialName("landslide") LANDSLIDE,
    @SerialName("other") OTHER,
}

/** Subtipe wajib untuk kategori Lainnya (components/incident/categories.js). */
@Serializable
enum class OtherSubtype {
    @SerialName("pohon_tumbang") POHON_TUMBANG,
    @SerialName("listrik_padam") LISTRIK_PADAM,
    @SerialName("gempa") GEMPA,
    @SerialName("angin_kencang") ANGIN_KENCANG,
    @SerialName("kecelakaan") KECELAKAAN,
    @SerialName("lain_lain") LAIN_LAIN,
}

/** Status kejadian — label UI: Belum terkonfirmasi · Berlangsung · Mereda · Selesai. Dihitung server, bukan klien. */
@Serializable
enum class IncidentStatus {
    @SerialName("single_report") SINGLE_REPORT,
    @SerialName("active") ACTIVE,
    @SerialName("monitoring") MONITORING,
    @SerialName("resolved") RESOLVED,
}

/** Status teks laporan milik sendiri: queued (hanya lokal) → sent → matching → merged | new_incident. */
@Serializable
enum class ReportSyncState {
    @SerialName("queued") QUEUED,
    @SerialName("sent") SENT,
    @SerialName("matching") MATCHING,
    @SerialName("merged") MERGED,
    @SerialName("new_incident") NEW_INCIDENT,
    ;

    val isFinal: Boolean get() = this == MERGED || this == NEW_INCIDENT
}

/** Status pemrosesan laporan di server (report_processing_state). */
@Serializable
enum class ProcessingState {
    @SerialName("received") RECEIVED,
    @SerialName("matching") MATCHING,
    @SerialName("merged") MERGED,
    @SerialName("new_incident") NEW_INCIDENT,
    ;

    fun toSyncState(): ReportSyncState = when (this) {
        RECEIVED -> ReportSyncState.SENT
        MATCHING -> ReportSyncState.MATCHING
        MERGED -> ReportSyncState.MERGED
        NEW_INCIDENT -> ReportSyncState.NEW_INCIDENT
    }
}

/** Status unggah per foto. Tidak ada state gagal permanen — dicoba ulang otomatis (Keputusan tambahan, resolusi #12). */
@Serializable
enum class PhotoUploadState {
    @SerialName("waiting") WAITING,
    @SerialName("uploading") UPLOADING,
    @SerialName("retrying") RETRYING,
    @SerialName("done") DONE,
}

@Serializable
enum class ModerationState {
    @SerialName("visible") VISIBLE,
    @SerialName("hidden_pending") HIDDEN_PENDING,
    @SerialName("removed") REMOVED,
    @SerialName("restored") RESTORED,
}

@Suppress("unused") // Semua nilai dikirim server; dipakai saat decode JSON walau tidak dirujuk kode.
@Serializable
enum class ActorType {
    @SerialName("system") SYSTEM,
    @SerialName("agency") AGENCY,
    @SerialName("moderator") MODERATOR,
    @SerialName("account_admin") ACCOUNT_ADMIN,
    @SerialName("citizen") CITIZEN,
}

/** Jenis entri "Riwayat perubahan" yang tampil ke warga (AuditItem). */
@Serializable
enum class ChangeKind {
    @SerialName("status") STATUS,
    @SerialName("update") UPDATE,
    @SerialName("merge") MERGE,
    @SerialName("split") SPLIT,
    @SerialName("create") CREATE,
}

@Suppress("unused") // Semua nilai dikirim server; dipakai saat decode JSON walau tidak dirujuk kode.
@Serializable
enum class NotificationType {
    @SerialName("area_new_incident") AREA_NEW_INCIDENT,
    @SerialName("area_status_change") AREA_STATUS_CHANGE,
    @SerialName("official_update") OFFICIAL_UPDATE,
    @SerialName("following_merged") FOLLOWING_MERGED,
    @SerialName("following_status") FOLLOWING_STATUS,
    @SerialName("my_report_merged") MY_REPORT_MERGED,
    @SerialName("my_report_new_incident") MY_REPORT_NEW_INCIDENT,
    @SerialName("still_happening_ask") STILL_HAPPENING_ASK,
    /** Pengingat "Masih terjadi?" ke pelapor tiap 3 jam (Keputusan tambahan #22, 2026-10-11). */
    @SerialName("my_report_still_happening") MY_REPORT_STILL_HAPPENING,
}

@Serializable
enum class WatchAreaKind {
    @SerialName("current") CURRENT,
    @SerialName("home") HOME,
    @SerialName("work") WORK,
    @SerialName("other") OTHER,
}

@Serializable
enum class MediaKind {
    @SerialName("photo") PHOTO,
    @SerialName("video") VIDEO,
}

@Serializable
enum class SensitiveMediaMode {
    @SerialName("hide") HIDE,
    @SerialName("ask") ASK,
    @SerialName("show") SHOW,
}

/** Tampilan aplikasi (Profil » Tampilan): ikuti pengaturan HP, atau paksa terang/gelap. Disimpan di perangkat. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Serializable
enum class AuthorType {
    @SerialName("citizen") CITIZEN,
    @SerialName("agency") AGENCY,
}

@Serializable
enum class SearchResultKind {
    @SerialName("street") STREET,
    @SerialName("area") AREA,
    @SerialName("place") PLACE,
}

/** Sasaran laporan penyalahgunaan: laporan atau komentar (Detail), foto (penampil foto, bendera di app bar). */
@Serializable
enum class ContentTarget {
    @SerialName("report") REPORT,
    @SerialName("comment") COMMENT,
    @SerialName("photo") PHOTO,
}

/** Alasan penyalahgunaan (detail-screen.jsx sheet `abuse`; data-contract `abuse_reason`). */
@Serializable
enum class AbuseReason {
    @SerialName("misleading") MISLEADING,
    @SerialName("spam") SPAM,
    @SerialName("victim_face_or_child") VICTIM_FACE_OR_CHILD,
    @SerialName("abusive") ABUSIVE,
    @SerialName("other") OTHER,
}

/** Alasan koreksi penggabungan (detail-screen.jsx sheet `merge`; data-contract `merge_feedback_reason`). */
@Serializable
enum class MergeFeedbackReason {
    @SerialName("different_event") DIFFERENT_EVENT,
    @SerialName("too_far") TOO_FAR,
    @SerialName("wrong_category") WRONG_CATEGORY,
    @SerialName("irrelevant_report") IRRELEVANT_REPORT,
}

/** Jawaban "Masih terjadi?" (still-happening.jsx). "Tidak tahu" tidak dikirim, jadi tidak punya nilai. */
@Serializable
enum class StillHappeningAnswer {
    @SerialName("yes") YES,
    @SerialName("no") NO,
}

@Suppress("unused") // Nilai dari data kontak (fixture/server); dipakai saat decode JSON.
@Serializable
enum class ContactChannel {
    @SerialName("whatsapp") WHATSAPP,
    @SerialName("sms") SMS,
}
