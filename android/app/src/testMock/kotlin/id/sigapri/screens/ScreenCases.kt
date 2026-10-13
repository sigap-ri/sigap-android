package id.sigapri.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import id.sigapri.designsystem.component.screen.HomeMode
import id.sigapri.designsystem.map.MapCamera
import id.sigapri.feature.detail.DetailActions
import id.sigapri.feature.detail.DetailScreen
import id.sigapri.feature.detail.DetailSheet
import id.sigapri.feature.home.HomeActions
import id.sigapri.feature.home.HomeScreen
import id.sigapri.feature.home.HomeUiState
import id.sigapri.feature.home.SafetySheet
import id.sigapri.feature.home.SheetValue
import id.sigapri.feature.home.StillHappeningSheet
import id.sigapri.feature.report.FormDraft
import id.sigapri.feature.report.MapLocationPicker
import id.sigapri.feature.report.ReportFormActions
import id.sigapri.feature.report.ReportFormScreen
import id.sigapri.feature.report.ReportFormUiState
import id.sigapri.feature.report.ReportSavedScreen
import id.sigapri.feature.report.ReportSavedUiState
import id.sigapri.feature.reports.MyReportsActions
import id.sigapri.feature.reports.MyReportsScreen
import id.sigapri.designsystem.component.screen.CameraFrame
import id.sigapri.core.model.Category
import id.sigapri.core.model.OtherSubtype
import id.sigapri.core.data.fake.FakeBackend
import id.sigapri.core.model.SensitiveMediaMode
import id.sigapri.core.model.WatchAreaKind
import id.sigapri.feature.notifications.NotifSettingsActions
import id.sigapri.feature.notifications.NotifSettingsScreen
import id.sigapri.feature.notifications.NotificationsActions
import id.sigapri.feature.notifications.NotificationsScreen
import id.sigapri.feature.notifications.NotificationsUiState
import id.sigapri.feature.officer.OfficialUpdateActions
import id.sigapri.feature.officer.OfficialUpdateDraft
import id.sigapri.feature.officer.OfficialUpdateScreen
import id.sigapri.feature.onboarding.LoginOtpScreen
import id.sigapri.feature.onboarding.formatPhone
import id.sigapri.feature.onboarding.LoginPhoneScreen
import id.sigapri.feature.onboarding.OnboardingScreen
import id.sigapri.feature.onboarding.PermissionDeniedScreen
import id.sigapri.feature.onboarding.PermissionKind
import id.sigapri.feature.onboarding.PermissionScreen
import id.sigapri.feature.profile.AgencyActions
import id.sigapri.feature.profile.AgencyApplyScreen
import id.sigapri.feature.profile.AgencyPendingScreen
import id.sigapri.feature.profile.HelpScreen
import id.sigapri.feature.profile.HistoryScreen
import id.sigapri.feature.profile.HistoryUiState
import id.sigapri.feature.profile.PrivacyPolicyScreen
import id.sigapri.feature.profile.PrivacySettingsActions
import id.sigapri.feature.profile.PrivacySettingsScreen
import id.sigapri.feature.profile.ProfileActions
import id.sigapri.feature.profile.ProfileScreen
import id.sigapri.feature.profile.RulesScreen
import id.sigapri.feature.watch.AreaDraft
import id.sigapri.feature.watch.AreaEditActions
import id.sigapri.feature.watch.WatchAreaEditScreen
import id.sigapri.feature.watch.WatchAreasActions
import id.sigapri.feature.watch.WatchAreasScreen
import id.sigapri.feature.watch.WatchAreasUiState
import id.sigapri.feature.search.SearchScreen
import id.sigapri.feature.search.SearchUiState
import id.sigapri.feature.viewer.PhotoViewerScreen
import id.sigapri.feature.viewer.ViewerUiState
import id.sigapri.map.LocalMapRenderer
import id.sigapri.map.StaticMapRenderer
import id.sigapri.map.rememberSigapMapState
import id.sigapri.screens.ScreenFixtures as F

/**
 * Satu kasus layar per id FLOWS (design/ui_kits/android/prototype.jsx). Keadaan berasal dari data (fixture), bukan dari
 * route — sama seperti di aplikasi. `push` bukan layar aplikasi (notifikasi sistem) → [NonScreenFlows].
 */
val ScreenCases: Map<String, @Composable () -> Unit> = linkedMapOf(
    // ---- Beranda, peta & feed ----
    "home" to { Home(F.home()) },
    "feed" to { Home(F.home(), mode = HomeMode.Feed) },
    "home-offline" to { Home(F.home(online = false, lastSync = F.lastSyncOffline, pending = 1)) },
    "home-dense" to { Home(F.home(), zoom = DENSE_ZOOM) },
    "home-full" to { Home(F.home(), sheet = SheetValue.Full) },
    "search" to { Search(SearchUiState("", F.searchRecent, null)) },
    "search-results" to { Search(SearchUiState("Jatinegara", F.searchRecent, F.search("Jatinegara"))) },
    "search-empty" to { Search(SearchUiState("Bandung", F.searchRecent, F.search("Bandung"))) },
    "home-loading" to { Home(F.home(incidents = emptyList(), loading = true, lastSync = null)) },
    "home-empty" to { Home(F.home(at = F.bandung)) },
    "home-error" to { Home(F.home(incidents = emptyList(), failed = true, lastSync = null)) },
    // ---- Detail kejadian ----
    "detail" to { Detail(F.detailState("flood-jatinegara")) },
    "detail-tip" to { Detail(F.detailState("flood-jatinegara", tip = true)) },
    "detail-outside" to { Detail(F.detailState("flood-jatinegara", distanceM = 4_200.0)) },
    "detail-merged" to { Detail(F.detailState("flood-kemanggisan")) },
    "detail-merge-sheet" to { Detail(F.detailState("flood-kemanggisan"), sheet = DetailSheet.Merge) },
    "detail-abuse" to {
        val s = F.detailState("flood-jatinegara")
        Detail(s, sheet = DetailSheet.Abuse(id.sigapri.core.model.ContentTarget.REPORT, s.detail!!.reports.first().id))
    },
    "detail-comments" to { Detail(F.detailState("flood-jatinegara"), focusComments = true) },
    "detail-comments-closed" to {
        Detail(F.detailState("flood-jatinegara", incident = F.incident("flood-jatinegara").copy(commentsOpen = false)), focusComments = true)
    },
    "detail-inconsistent" to { Detail(F.detailState("fire-palmeriam")) },
    "detail-adjusted" to {
        Detail(F.detailState("flood-jatinegara", adjustment = F.ownReports.first { it.adjustment != null }.adjustment))
    },
    "viewer" to {
        PhotoViewerScreen(ViewerUiState(F.incident("flood-jatinegara"), F.detail("flood-jatinegara").media), startIndex = 0, onClose = {}, onFlag = { _, _, _ -> })
    },
    "still-happening" to {
        val item = F.items().first { it.incident.slug == "slide-ciliwung" }
        Home(F.home()) { StillHappeningSheet(item.incident, item.distanceM, F.ANCHOR) {} }
    },
    "safety" to {
        val item = F.items().first { it.incident.slug == "flood-jatinegara" }
        Home(F.home()) { SafetySheet(item.incident, item.distanceM, F.contacts, onDismiss = {}, onSend = { _, _ -> }, onCall = {}) }
    },
    "detail-loading" to { Detail(F.detailState("flood-jatinegara", detail = null, loading = true)) },
    "detail-sparse" to { Detail(F.detailState("road-otista")) },
    "detail-error" to { Detail(F.detailState("flood-jatinegara", detail = null, failed = true)) },
    // ---- Membuat laporan ----
    "form" to { Form(F.form()) },
    "form-offline" to { Form(F.form(online = false, user = F.kemanggisan.copy(accuracyM = 40))) },
    "form-other" to { Form(F.form(draft = FormDraft(category = Category.OTHER, subtype = OtherSubtype.POHON_TUMBANG, photos = listOf(F.formPhoto)))) },
    "camera" to { CameraFrame(photoNumber = 1, onClose = {}, onShutter = {}, onGallery = {}, onSwitchCamera = {}, onToggleFlash = {}) },
    "saved" to { ReportSavedScreen(ReportSavedUiState(F.ANCHOR, F.ownReports.first()), onMyReports = {}, onClose = {}) },
    "reports" to { MyReportsScreen(F.reports(), MyReportsActions()) },
    "reports-empty" to { MyReportsScreen(F.reports(emptyList()), MyReportsActions()) },
    // ---- Onboarding & masuk ----
    "onboard-1" to { OnboardingScreen(0, F.content.onboarding[0], onNext = {}, onSkip = {}) },
    "onboard-2" to { OnboardingScreen(1, F.content.onboarding[1], onNext = {}, onSkip = {}) },
    "onboard-3" to { OnboardingScreen(2, F.content.onboarding[2], onNext = {}, onSkip = {}) },
    "login" to { LoginPhoneScreen("81234567890", onDigits = {}, onSend = {}, onGuest = {}, onTerms = {}, onPrivacy = {}) },
    "otp" to {
        LoginOtpScreen(formatPhone("81234567890"), "4821", onCode = {}, onConfirm = {}, onBack = {}, onResendSms = {}, onResendWhatsApp = {}, resendIn = 42)
    },
    "perm-location" to { PermissionScreen(PermissionKind.Location, onContinue = {}, onLater = {}, step = 1) },
    "perm-camera" to { PermissionScreen(PermissionKind.Camera, onContinue = {}, onLater = {}, step = 2) },
    "denied-location" to { PermissionDeniedScreen(PermissionKind.Location, onOpenSettings = {}, onContinue = {}, onBack = {}) },
    "denied-camera" to { PermissionDeniedScreen(PermissionKind.Camera, onOpenSettings = {}, onContinue = {}, onBack = {}) },
    // ---- Area Pantau & notifikasi ----
    "areas" to { Areas(WatchAreasUiState(F.ANCHOR, F.watchAreas, F.user.point, loading = false)) },
    "areas-edit" to {
        WithStaticMap { WatchAreaEditScreen(AreaDraft(F.watchAreas.first { it.kind == WatchAreaKind.HOME }, isNew = false), F.watchAreas, AreaEditActions()) }
    },
    "areas-empty" to { Areas(WatchAreasUiState(F.ANCHOR, emptyList(), F.user.point, loading = false)) },
    "notifs" to { NotificationsScreen(NotificationsUiState(F.ANCHOR, F.notifications, F.notifSettings, loading = false), NotificationsActions()) },
    "notifs-empty" to { NotificationsScreen(NotificationsUiState(F.ANCHOR, emptyList(), F.notifSettings, loading = false), NotificationsActions()) },
    "notif-settings" to { NotifSettingsScreen(F.notifSettings, NotifSettingsActions()) },
    // ---- Mode petugas resmi (BPBD: banjir/longsor/lainnya; kebakaran di luar kewenangan) ----
    "officer" to { Detail(officer("flood-jatinegara")) },
    "officer-form" to {
        OfficialUpdateScreen(F.incident("flood-jatinegara"), FakeBackend.OFFICER_BPBD, OfficialUpdateDraft(F.OFFICIAL_UPDATE_SAMPLE), F.ANCHOR, OfficialUpdateActions())
    },
    "officer-status" to { Detail(officer("flood-jatinegara"), sheet = DetailSheet.Status) },
    "officer-split" to { Detail(officer("flood-jatinegara"), sheet = DetailSheet.Split) },
    "officer-scope" to { Detail(officer("fire-palmeriam")) },
    // ---- Profil & dokumen ----
    "profile" to { ProfileScreen(F.profile(), ProfileActions()) },
    "history" to { HistoryScreen(HistoryUiState(F.ANCHOR, F.history(), loading = false), onBack = {}, onOpen = {}) },
    "privacy-settings" to { PrivacySettingsScreen(SensitiveMediaMode.HIDE, anon = true, wifi = true, actions = PrivacySettingsActions()) },
    "help" to { HelpScreen(F.content.help, onBack = {}, onRules = {}) },
    "rules" to { RulesScreen(F.content.rules, onBack = {}, onPrivacy = {}) },
    "privacy-policy" to { PrivacyPolicyScreen(F.content.privacy, onBack = {}, onHelp = {}, onRight = {}) },
    "agency-1" to { Agency(0) },
    "agency-2" to { Agency(1) },
    "agency-3" to { Agency(2) },
    "agency-pending" to { AgencyPendingScreen(F.agencyPending, onClose = {}, onHelp = {}) },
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

/** Layar terpadat (docs/frontend-plan.md §6) yang juga direkam pada skala font 1,3. */
val DenseScreens = setOf(
    "home", "feed", "home-offline", "detail", "detail-comments", "search-results", "form-other", "reports",
    "officer-status", "privacy-policy", "help", "agency-3", "notif-settings",
)

/** Zoom "Peta padat + cluster": pin berjarak < 48 dp tergabung. */
private const val DENSE_ZOOM = 12.4

@Composable
private fun Home(
    state: HomeUiState,
    mode: HomeMode = HomeMode.Map,
    zoom: Double = MapCamera.DEFAULT_ZOOM,
    sheet: SheetValue? = null,
    overlay: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit = {},
) = CompositionLocalProvider(LocalMapRenderer provides StaticMapRenderer) {
    val center = state.user?.point ?: F.user.point
    val map = rememberSigapMapState { MapCamera(center.lat, center.lng, zoom) }
    HomeScreen(state, mode, onModeChange = {}, mapState = map, actions = HomeActions(), initialSheet = sheet, overlay = overlay)
}

@Composable
private fun Detail(state: id.sigapri.feature.detail.DetailUiState, sheet: DetailSheet? = null, focusComments: Boolean = false) =
    DetailScreen(state, DetailActions(), focusComments = focusComments, initialSheet = sheet)

@Composable
private fun Form(state: ReportFormUiState) = CompositionLocalProvider(LocalMapRenderer provides StaticMapRenderer) {
    ReportFormScreen(state, ReportFormActions(), picker = { MapLocationPicker(it, onPinMoved = {}, onRecenter = {}, onManualCenter = {}) })
}

@Composable
private fun Search(state: SearchUiState) =
    SearchScreen(state, onQuery = {}, onBack = {}, onPick = {}, onRecent = {}, onForget = {}, onNearMe = {}, onWatchAreas = {}, autoFocus = false)

@Composable
private fun WithStaticMap(content: @Composable () -> Unit) = CompositionLocalProvider(LocalMapRenderer provides StaticMapRenderer) { content() }

@Composable
private fun Areas(state: WatchAreasUiState) = WithStaticMap { WatchAreasScreen(state, WatchAreasActions()) }

/** Detail dalam mode petugas BPBD (officer.jsx `OFFICER`). */
private fun officer(slug: String) = F.detailState(slug).copy(officer = FakeBackend.OFFICER_BPBD)

@Composable
private fun Agency(step: Int) =
    AgencyApplyScreen(F.agencyForm(step), F.content.agencyForm.agencies, F.content.agencyForm.scopes, AgencyActions())
