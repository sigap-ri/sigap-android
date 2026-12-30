package id.sigapri.screens

/**
 * Satu layar View system per id FLOWS (design/ui_kits/android/prototype.jsx): nama kelas Activity / Fragment / sheet
 * yang menampilkannya (CLAUDE.md #31). Keadaan (offline, kosong, error, di luar radius, …) berasal dari data, bukan dari
 * kelas berbeda — sama seperti di aplikasi. `push` bukan layar aplikasi (notifikasi sistem) → [NonScreenFlows].
 */
val ScreenCases: Map<String, String> = linkedMapOf(
    // Beranda & Feed
    "home" to "id.sigapri.feature.home.HomeFragment",
    "feed" to "id.sigapri.feature.home.HomeFragment",
    "home-offline" to "id.sigapri.feature.home.HomeFragment",
    "home-dense" to "id.sigapri.feature.home.HomeFragment",
    "home-full" to "id.sigapri.feature.home.HomeFragment",
    "home-loading" to "id.sigapri.feature.home.HomeFragment",
    "home-empty" to "id.sigapri.feature.home.HomeFragment",
    "home-error" to "id.sigapri.feature.home.HomeFragment",
    "search" to "id.sigapri.feature.search.SearchActivity",
    "search-results" to "id.sigapri.feature.search.SearchActivity",
    "search-empty" to "id.sigapri.feature.search.SearchActivity",
    // Detail
    "detail" to "id.sigapri.feature.detail.DetailActivity",
    "detail-tip" to "id.sigapri.feature.detail.DetailActivity",
    "detail-outside" to "id.sigapri.feature.detail.DetailActivity",
    "detail-merged" to "id.sigapri.feature.detail.DetailActivity",
    "detail-merge-sheet" to "id.sigapri.designsystem.view.ReasonSheetFragment",
    "detail-abuse" to "id.sigapri.designsystem.view.ReasonSheetFragment",
    "detail-comments" to "id.sigapri.feature.detail.DetailActivity",
    "detail-comments-closed" to "id.sigapri.feature.detail.DetailActivity",
    "detail-inconsistent" to "id.sigapri.feature.detail.DetailActivity",
    "detail-adjusted" to "id.sigapri.feature.detail.DetailActivity",
    "viewer" to "id.sigapri.feature.viewer.PhotoViewerActivity",
    "still-happening" to "id.sigapri.feature.home.StillHappeningSheet",
    "safety" to "id.sigapri.feature.home.SafetySheet",
    "detail-loading" to "id.sigapri.feature.detail.DetailActivity",
    "detail-sparse" to "id.sigapri.feature.detail.DetailActivity",
    "detail-error" to "id.sigapri.feature.detail.DetailActivity",
    // Membuat laporan
    "form" to "id.sigapri.feature.report.ReportFormActivity",
    "form-offline" to "id.sigapri.feature.report.ReportFormActivity",
    "form-other" to "id.sigapri.feature.report.ReportFormActivity",
    "camera" to "id.sigapri.feature.report.CameraActivity",
    "saved" to "id.sigapri.feature.report.ReportSavedActivity",
    "reports" to "id.sigapri.feature.reports.MyReportsFragment",
    "reports-empty" to "id.sigapri.feature.reports.MyReportsFragment",
    // Onboarding & masuk
    "onboard-1" to "id.sigapri.feature.onboarding.OnboardingActivity",
    "onboard-2" to "id.sigapri.feature.onboarding.OnboardingActivity",
    "onboard-3" to "id.sigapri.feature.onboarding.OnboardingActivity",
    "login" to "id.sigapri.feature.onboarding.LoginActivity",
    // Kode OTP di design diganti kata sandi di layar yang sama (docs/visual-diff.md).
    "otp" to "id.sigapri.feature.onboarding.LoginActivity",
    "perm-location" to "id.sigapri.feature.onboarding.PermissionActivity",
    "perm-camera" to "id.sigapri.feature.onboarding.PermissionActivity",
    "denied-location" to "id.sigapri.feature.onboarding.PermissionActivity",
    "denied-camera" to "id.sigapri.feature.onboarding.PermissionActivity",
    // Area Pantau & notifikasi
    "areas" to "id.sigapri.feature.watch.WatchAreasFragment",
    "areas-edit" to "id.sigapri.feature.watch.WatchAreaEditActivity",
    "areas-empty" to "id.sigapri.feature.watch.WatchAreasFragment",
    "notifs" to "id.sigapri.feature.notifications.NotificationsActivity",
    "notifs-empty" to "id.sigapri.feature.notifications.NotificationsActivity",
    "notif-settings" to "id.sigapri.feature.notifications.NotifSettingsFragment",
    // Mode petugas
    "officer" to "id.sigapri.feature.detail.DetailActivity",
    "officer-form" to "id.sigapri.feature.officer.OfficialUpdateActivity",
    "officer-status" to "id.sigapri.feature.officer.StatusSheet",
    "officer-split" to "id.sigapri.feature.officer.SplitSheet",
    "officer-scope" to "id.sigapri.feature.detail.DetailActivity",
    // Profil & dokumen
    "profile" to "id.sigapri.feature.profile.ProfileFragment",
    "history" to "id.sigapri.feature.profile.HistoryActivity",
    "privacy-settings" to "id.sigapri.feature.profile.PrivacySettingsFragment",
    "help" to "id.sigapri.feature.profile.DocActivity",
    "rules" to "id.sigapri.feature.profile.DocActivity",
    "privacy-policy" to "id.sigapri.feature.profile.DocActivity",
    "agency-1" to "id.sigapri.feature.profile.AgencyApplyActivity",
    "agency-2" to "id.sigapri.feature.profile.AgencyApplyActivity",
    "agency-3" to "id.sigapri.feature.profile.AgencyApplyActivity",
    "agency-pending" to "id.sigapri.feature.profile.AgencyPendingActivity",
)

/**
 * Id FLOWS yang bukan layar aplikasi, dengan uji yang mencakupnya. `push` = notifikasi sistem Android (bukan status
 * bar tiruan — CLAUDE.md); isinya diuji di PushNotifierTest (dibangun dari fakta mekanis/kutipan resmi, tanpa AI).
 */
val NonScreenFlows: Map<String, String> = mapOf(
    "push" to "id.sigapri.platform.PushNotifierTest",
    // Sheet "Ada laporan serupa" dihapus (Keputusan tambahan #22: penggabungan otomatis). Ketiadaannya diuji di sini.
    "form-similar" to "id.sigapri.report.ReportFormViewModelTest",
)
