package id.sigapri.navigation

import kotlinx.serialization.Serializable

/*
 * Route type-safe Navigation Compose. Varian keadaan layar (offline, kosong, error, di luar radius, …) berasal dari
 * DATA, bukan dari route — sehingga setiap id FLOWS di prototype.jsx dicapai lewat route + keadaan data
 * (lihat FlowCoverageTest).
 */

/**
 * Beranda. [stillHappening] = id kejadian untuk sheet "Masih terjadi?"; [safety] membuka "Kabari orang terdekat";
 * [focusIncident] memusatkan peta ke kejadian (aksi "Lihat di peta" notifikasi sistem).
 */
@Serializable
data class HomeRoute(
    val stillHappening: String? = null,
    val safety: Boolean = false,
    val focusIncident: String? = null,
    /** Sheet "Masih terjadi?" versi pelapor (pengingat 3 jam, Keputusan tambahan #22). */
    val stillReporter: Boolean = false,
)

@Serializable
data object SearchRoute

/**
 * Detail kejadian. [focusComments] menggulir ke bagian Komentar (dibuka dari tombol Komentar di Feed);
 * [categorySheet] membuka sheet "Kategori ini keliru" (dari catatan penyesuaian kategori di Laporan Saya).
 */
@Serializable
data class DetailRoute(val id: String, val focusComments: Boolean = false, val categorySheet: Boolean = false)

@Serializable
data class ViewerRoute(val incidentId: String, val index: Int = 0)

/** Form Lapor (report-form.jsx). Keadaan offline/Lainnya/serupa berasal dari data, bukan route. */
@Serializable
data object ReportFormRoute

/** Kamera mode foto; [count] = jumlah foto yang sudah ada di form ("Foto N dari 3"). */
@Serializable
data class CameraRoute(val count: Int)

/** "Laporan tersimpan" untuk laporan [reportId] yang baru masuk outbox. */
@Serializable
data class SavedRoute(val reportId: String)

/** Tab "Laporan Saya". */
@Serializable
data object ReportsRoute

// ---------------- Onboarding & masuk (onboarding.jsx, permissions.jsx) ----------------

/** Tujuan setelah masuk berhasil. */
object LoginNext {
    /** Onboarding pertama: lanjut ke izin lokasi lalu Beranda. */
    const val ONBOARDING = "onboarding"
    /** Tombol Lapor saat belum masuk: lanjut ke Form Lapor. */
    const val REPORT = "report"
    /** Aksi lain (konfirmasi, komentar, ganti nomor): kembali ke layar sebelumnya. */
    const val BACK = "back"
}

@Serializable
data class OnboardingRoute(val page: Int = 0)

@Serializable
data class LoginRoute(val next: String = LoginNext.BACK)

@Serializable
data class OtpRoute(val phone: String, val next: String)

/** Penjelasan izin. [step] 0 = di luar onboarding (tanpa label "Langkah N dari 2"); [onboarding] = bagian alur pertama. */
@Serializable
data class PermissionRoute(val kind: String, val step: Int = 0, val onboarding: Boolean = false)

@Serializable
data class PermissionDeniedRoute(val kind: String, val onboarding: Boolean = false)

// ---------------- Area Pantau & notifikasi ----------------

@Serializable
data object WatchAreasRoute

/** Ubah area [id]; null = tambah area. */
@Serializable
data class WatchAreaEditRoute(val id: String? = null)

@Serializable
data object NotificationsRoute

@Serializable
data object NotifSettingsRoute

// ---------------- Profil & dokumen ----------------

@Serializable
data object ProfileRoute

@Serializable
data object HistoryRoute

@Serializable
data object PrivacySettingsRoute

@Serializable
data object HelpRoute

@Serializable
data object RulesRoute

@Serializable
data object PrivacyPolicyRoute

@Serializable
data class AgencyApplyRoute(val step: Int = 0)

@Serializable
data object AgencyPendingRoute

// ---------------- Mode petugas ----------------

@Serializable
data class OfficialUpdateRoute(val incidentId: String)

/** Kunci tab BottomNav (navigation/BottomNav.jsx DEFAULT_NAV). */
object Destinations {
    const val HOME = "home"
    const val REPORTS = "reports"
    const val WATCH = "watch"
    const val PROFILE = "profile"
}

/** Deep link aplikasi (notifikasi sistem, berbagi). */
object DeepLinks {
    const val SCHEME = "sigapri"
    const val MAP = "$SCHEME://map"
    const val AREAS = "$SCHEME://areas"
    const val NOTIFICATIONS = "$SCHEME://notifications"
}
