package id.sigapri.designsystem.model

/** Jenis media laporan (foto; video untuk fase 2). */
enum class MediaKind { Photo, Video }

/** State unggah per file (UploadProgress.jsx `UPLOAD_STATES`). Tidak ada state gagal permanen (Keputusan, resolusi #12). */
enum class UploadState { Waiting, Uploading, Retrying, Done }

/** Hasil pencocokan laporan: tergabung ke kejadian yang ada, atau membentuk kejadian baru. */
enum class ReportOutcome { Merged, New }

/** Data satu baris unggah di [MyReportCard] (props UploadProgress). */
data class UploadItem(
    val name: String,
    val kind: MediaKind = MediaKind.Photo,
    val state: UploadState = UploadState.Waiting,
    val progress: Float = 0f,
    val sizeText: String? = null,
    /** Id foto untuk tombol hapus; null = baris tanpa tombol. */
    val id: String? = null,
)

/** Catatan "Kategori disesuaikan sistem" yang menempel di kartu laporan terkait. */
data class CategoryAdjustment(val title: String, val body: String? = null, val time: String? = null)

/** Keadaan moderasi laporan milik sendiri: disembunyikan sementara, atau dihapus (bisa banding sekali). */
data class ReportModeration(
    val time: String? = null,
    val due: String? = null,
    val removed: Boolean = false,
    val reason: String? = null,
    val appealed: Boolean = false,
)
