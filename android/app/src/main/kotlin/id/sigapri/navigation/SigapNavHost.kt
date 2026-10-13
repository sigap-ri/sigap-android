package id.sigapri.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import id.sigapri.core.model.GeoPoint
import id.sigapri.designsystem.component.incident.LocalRevealSensitiveMedia
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.feature.detail.DetailRouteScreen
import id.sigapri.feature.home.HomeNav
import id.sigapri.feature.home.HomeRoute as HomeRouteScreen
import id.sigapri.feature.notifications.NotifSettingsRoute as NotifSettingsRouteScreen
import id.sigapri.feature.notifications.NotificationsRoute as NotificationsRouteScreen
import id.sigapri.feature.officer.OfficialUpdateRouteScreen
import id.sigapri.feature.onboarding.LoginRouteScreen
import id.sigapri.feature.onboarding.ONBOARDING_PAGES
import id.sigapri.feature.onboarding.OnboardingScreen
import id.sigapri.feature.onboarding.OtpRouteScreen
import id.sigapri.feature.onboarding.PermissionDeniedRouteScreen
import id.sigapri.feature.onboarding.PermissionKind
import id.sigapri.feature.onboarding.PermissionRouteScreen
import id.sigapri.feature.profile.AgencyApplyRouteScreen
import id.sigapri.feature.profile.AgencyPendingRoute as AgencyPendingRouteScreen
import id.sigapri.feature.profile.HelpScreen
import id.sigapri.feature.profile.HistoryRoute as HistoryRouteScreen
import id.sigapri.feature.profile.PrivacyPolicyScreen
import id.sigapri.feature.profile.PrivacySettingsRoute as PrivacySettingsRouteScreen
import id.sigapri.feature.profile.ProfileRoute as ProfileRouteScreen
import id.sigapri.feature.profile.RulesScreen
import id.sigapri.feature.profile.sendPrivacyRequest
import id.sigapri.feature.report.CameraRouteScreen
import id.sigapri.feature.report.ReportFormRoute as ReportFormRouteScreen
import id.sigapri.feature.report.ReportFormViewModel
import id.sigapri.feature.report.ReportSavedRoute
import id.sigapri.feature.report.encodePhotos
import id.sigapri.feature.reports.MyReportsRoute
import id.sigapri.feature.search.SearchRoute as SearchRouteScreen
import id.sigapri.feature.viewer.PhotoViewerRoute
import id.sigapri.feature.watch.WatchAreaEditRouteScreen
import id.sigapri.feature.watch.WatchAreasRoute as WatchAreasRouteScreen

/**
 * Tambahan navigasi khusus flavor: varian mock mendaftarkan menu debug + deep link `sigapri://debug`, pintunya di
 * Profil, dan petunjuk kode OTP salah. Varian prod: tidak ada.
 */
interface FlavorNavigation {
    fun NavGraphBuilder.register(nav: NavController) {}

    @Composable
    fun ProfileExtra(nav: NavController) {}

    /** Petunjuk di layar kode OTP (mock: "Ketik 000000 …"). */
    @get:StringRes val otpHint: Int? get() = null
}

private const val FOCUS_KEY = "home_focus"
private const val MESSAGE_KEY = "screen_message"

/** Pindah tab dengan back stack per tab (simpan & pulihkan keadaan). */
fun NavController.switchTab(key: String) {
    val route: Any = when (key) {
        Destinations.REPORTS -> ReportsRoute
        Destinations.WATCH -> WatchAreasRoute
        Destinations.PROFILE -> ProfileRoute
        else -> HomeRoute()
    }
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Ke Beranda dan bersihkan alur di belakangnya (akhir onboarding). */
private fun NavController.resetToHome() {
    navigate(HomeRoute()) {
        popUpTo(0) { inclusive = true }
        launchSingleTop = true
    }
}

/**
 * Satu NavHost untuk seluruh 66 id FLOWS (prototype.jsx). Onboarding hanya pada pembukaan pertama; tombol Lapor,
 * "Saya melihat ini", dan komentar meminta masuk lebih dulu bila belum masuk (onboarding.jsx: peta tetap bisa dilihat
 * tanpa masuk).
 */
@Composable
fun SigapNavHost(flavor: FlavorNavigation, nav: NavHostController = rememberNavController(), app: AppViewModel = hiltViewModel()) {
    val onboardingDone by app.onboardingDone.collectAsStateWithLifecycle()
    val signedIn by app.signedIn.collectAsStateWithLifecycle()
    val reveal by app.revealSensitive.collectAsStateWithLifecycle()
    val done = onboardingDone
    if (done == null) {
        Box(Modifier.fillMaxSize().background(SigapTheme.colors.paper))
        return
    }
    val context = LocalContext.current
    val login = { next: String -> nav.navigate(LoginRoute(next)) }
    val finishOnboarding = {
        app.finishOnboarding()
        nav.resetToHome()
    }
    CompositionLocalProvider(LocalRevealSensitiveMedia provides reveal) {
        NavHost(navController = nav, startDestination = if (done) HomeRoute() else OnboardingRoute()) {
            // ---------------- Onboarding & masuk ----------------
            composable<OnboardingRoute> { entry ->
                val page = entry.toRoute<OnboardingRoute>().page
                OnboardingScreen(
                    page = page,
                    content = app.content.onboarding[page],
                    onNext = { if (page + 1 < ONBOARDING_PAGES) nav.navigate(OnboardingRoute(page + 1)) else nav.navigate(LoginRoute(LoginNext.ONBOARDING)) },
                    onSkip = { nav.navigate(LoginRoute(LoginNext.ONBOARDING)) },
                )
            }
            composable<LoginRoute> { entry ->
                val next = entry.toRoute<LoginRoute>().next
                LoginRouteScreen(
                    onSent = { phone -> nav.navigate(OtpRoute(phone, next)) },
                    onGuest = {
                        if (next == LoginNext.ONBOARDING) {
                            nav.navigate(PermissionRoute(PermissionKind.Location.name, step = 1, onboarding = true))
                        } else if (!nav.popBackStack()) {
                            nav.resetToHome()
                        }
                    },
                    onTerms = { nav.navigate(RulesRoute) },
                    onPrivacy = { nav.navigate(PrivacyPolicyRoute) },
                )
            }
            composable<OtpRoute> { entry ->
                val route = entry.toRoute<OtpRoute>()
                OtpRouteScreen(
                    onBack = { nav.popBackStack() },
                    onSignedIn = {
                        when (route.next) {
                            LoginNext.ONBOARDING -> nav.navigate(PermissionRoute(PermissionKind.Location.name, step = 1, onboarding = true))
                            LoginNext.REPORT -> nav.navigate(ReportFormRoute) { popUpTo<LoginRoute> { inclusive = true } }
                            else -> if (!nav.popBackStack<LoginRoute>(inclusive = true)) nav.resetToHome()
                        }
                    },
                    hint = flavor.otpHint?.let { stringResource(it) },
                )
            }
            composable<PermissionRoute> { entry ->
                val route = entry.toRoute<PermissionRoute>()
                val kind = PermissionKind.valueOf(route.kind)
                // Onboarding: lokasi (langkah 1) → kamera (langkah 2) → Beranda (permissions.jsx, prototype.jsx).
                val afterOnboardingStep = {
                    if (kind == PermissionKind.Location) nav.navigate(PermissionRoute(PermissionKind.Camera.name, step = 2, onboarding = true)) else finishOnboarding()
                }
                PermissionRouteScreen(
                    kind = kind,
                    step = route.step.takeIf { it > 0 },
                    onGranted = { if (route.onboarding) afterOnboardingStep() else nav.popBackStack() },
                    onDenied = { nav.navigate(PermissionDeniedRoute(route.kind, route.onboarding)) },
                    onLater = { if (route.onboarding) afterOnboardingStep() else nav.popBackStack() },
                    location = app.location,
                )
            }
            composable<PermissionDeniedRoute> { entry ->
                val route = entry.toRoute<PermissionDeniedRoute>()
                val kind = PermissionKind.valueOf(route.kind)
                val proceed = {
                    if (route.onboarding) finishOnboarding() else nav.popBackStack<PermissionDeniedRoute>(inclusive = true)
                    Unit
                }
                PermissionDeniedRouteScreen(kind, onGranted = proceed, onContinue = proceed, onBack = { nav.popBackStack() })
            }

            // ---------------- Beranda, pencarian, detail ----------------
            composable<HomeRoute>(deepLinks = listOf(navDeepLink<HomeRoute>(basePath = DeepLinks.MAP))) { entry ->
                val route = entry.toRoute<HomeRoute>()
                val focus by entry.savedStateHandle.getStateFlow<DoubleArray?>(FOCUS_KEY, null).collectAsState()
                HomeRouteScreen(
                    nav = HomeNav(
                        openIncident = { nav.navigate(DetailRoute(it)) },
                        openComments = { nav.navigate(DetailRoute(it, focusComments = true)) },
                        search = { nav.navigate(SearchRoute) },
                        notifications = { nav.navigate(NotificationsRoute) },
                        report = { if (signedIn) nav.navigate(ReportFormRoute) else login(LoginNext.REPORT) },
                        tab = nav::switchTab,
                        watchAreas = { nav.switchTab(Destinations.WATCH) },
                        signedIn = { signedIn },
                        login = { login(LoginNext.BACK) },
                    ),
                    focus = focus?.let { GeoPoint(it[0], it[1]) },
                    onFocusConsumed = { entry.savedStateHandle[FOCUS_KEY] = null },
                    stillHappeningId = route.stillHappening,
                    stillAsReporter = route.stillReporter,
                    openSafety = route.safety,
                    focusIncidentId = route.focusIncident,
                )
            }
            composable<SearchRoute> {
                SearchRouteScreen(
                    onBack = { nav.popBackStack() },
                    onPick = { r ->
                        val incident = r.incidentId
                        if (incident != null) {
                            nav.navigate(DetailRoute(incident)) { popUpTo<SearchRoute> { inclusive = true } }
                        } else {
                            r.center?.let { nav.previousBackStackEntry?.savedStateHandle?.set(FOCUS_KEY, doubleArrayOf(it.lat, it.lng)) }
                            nav.popBackStack()
                        }
                    },
                    onNearMe = { nav.popBackStack() },
                    onWatchAreas = { nav.popBackStack(); nav.switchTab(Destinations.WATCH) },
                )
            }
            composable<DetailRoute>(deepLinks = listOf(navDeepLink<DetailRoute>(basePath = "${DeepLinks.SCHEME}://incident"))) { entry ->
                val route = entry.toRoute<DetailRoute>()
                val incoming by entry.savedStateHandle.getStateFlow<String?>(MESSAGE_KEY, null).collectAsState()
                DetailRouteScreen(
                    onBack = { if (!nav.popBackStack()) nav.navigate(HomeRoute()) },
                    onOpenMedia = { index -> nav.navigate(ViewerRoute(route.id, index)) },
                    focusComments = route.focusComments,
                    categorySheet = route.categorySheet,
                    onWriteUpdate = { nav.navigate(OfficialUpdateRoute(route.id)) },
                    onRequireLogin = { login(LoginNext.BACK) },
                    incomingMessage = incoming,
                    onMessageShown = { entry.savedStateHandle[MESSAGE_KEY] = null },
                )
            }
            composable<ViewerRoute> { PhotoViewerRoute(onClose = { nav.popBackStack() }) }

            // ---------------- Membuat laporan ----------------
            composable<ReportFormRoute> { entry ->
                val photos by entry.savedStateHandle.getStateFlow<String?>(ReportFormViewModel.PHOTOS_RESULT_KEY, null).collectAsState()
                ReportFormRouteScreen(
                    onClose = { nav.popBackStack() },
                    onCamera = { count -> nav.navigate(CameraRoute(count)) },
                    onSaved = { id -> nav.navigate(SavedRoute(id)) { popUpTo<ReportFormRoute> { inclusive = true } } },
                    photosResult = photos,
                    onPhotosConsumed = { entry.savedStateHandle[ReportFormViewModel.PHOTOS_RESULT_KEY] = null },
                )
            }
            composable<CameraRoute> { entry ->
                CameraRouteScreen(
                    count = entry.toRoute<CameraRoute>().count,
                    onClose = { nav.popBackStack() },
                    onDone = { photos ->
                        nav.previousBackStackEntry?.savedStateHandle?.set(ReportFormViewModel.PHOTOS_RESULT_KEY, encodePhotos(photos))
                        nav.popBackStack()
                    },
                )
            }
            composable<SavedRoute> {
                ReportSavedRoute(
                    onMyReports = { nav.popBackStack(); nav.switchTab(Destinations.REPORTS) },
                    onClose = { nav.popBackStack(); nav.switchTab(Destinations.HOME) },
                )
            }
            composable<ReportsRoute> {
                MyReportsRoute(
                    onTab = nav::switchTab,
                    onReport = { if (signedIn) nav.navigate(ReportFormRoute) else login(LoginNext.REPORT) },
                    onOpenIncident = { nav.navigate(DetailRoute(it)) },
                    onDisputeCategory = { nav.navigate(DetailRoute(it, categorySheet = true)) },
                    onModerationInfo = { nav.navigate(RulesRoute) },
                )
            }

            // ---------------- Area Pantau & notifikasi ----------------
            composable<WatchAreasRoute>(deepLinks = listOf(navDeepLink { uriPattern = DeepLinks.AREAS })) { entry ->
                val incoming by entry.savedStateHandle.getStateFlow<String?>(MESSAGE_KEY, null).collectAsState()
                WatchAreasRouteScreen(
                    onTab = nav::switchTab,
                    // Area Pantau milik akun: tamu masuk dulu.
                    onAdd = { if (signedIn) nav.navigate(WatchAreaEditRoute()) else login(LoginNext.BACK) },
                    onEdit = { nav.navigate(WatchAreaEditRoute(it)) },
                    incomingMessage = incoming,
                    onMessageShown = { entry.savedStateHandle[MESSAGE_KEY] = null },
                )
            }
            composable<WatchAreaEditRoute> {
                WatchAreaEditRouteScreen(
                    onClose = { nav.popBackStack() },
                    onDone = { message ->
                        nav.previousBackStackEntry?.savedStateHandle?.set(MESSAGE_KEY, message)
                        nav.popBackStack()
                    },
                )
            }
            composable<NotificationsRoute>(deepLinks = listOf(navDeepLink { uriPattern = DeepLinks.NOTIFICATIONS })) {
                NotificationsRouteScreen(
                    onBack = { if (!nav.popBackStack()) nav.navigate(HomeRoute()) },
                    onSettings = { nav.navigate(NotifSettingsRoute) },
                    onAreas = { nav.switchTab(Destinations.WATCH) },
                    onIncident = { nav.navigate(DetailRoute(it)) },
                    onStillHappening = { id, reporter -> nav.navigate(HomeRoute(stillHappening = id, stillReporter = reporter)) { popUpTo(nav.graph.findStartDestination().id) } },
                )
            }
            composable<NotifSettingsRoute> {
                NotifSettingsRouteScreen(onBack = { nav.popBackStack() }, onAreas = { nav.switchTab(Destinations.WATCH) })
            }

            // ---------------- Profil & dokumen ----------------
            composable<ProfileRoute> {
                ProfileRouteScreen(
                    onTab = nav::switchTab,
                    onChangePhone = { login(LoginNext.BACK) },
                    onAgencyPending = { nav.navigate(AgencyPendingRoute) },
                    onStartApplication = { nav.navigate(AgencyApplyRoute()) },
                    onAreas = { nav.switchTab(Destinations.WATCH) },
                    onNotifications = { nav.navigate(NotifSettingsRoute) },
                    onPrivacy = { nav.navigate(PrivacySettingsRoute) },
                    onHistory = { nav.navigate(HistoryRoute) },
                    onHelp = { nav.navigate(HelpRoute) },
                    onRules = { nav.navigate(RulesRoute) },
                    onPrivacyPolicy = { nav.navigate(PrivacyPolicyRoute) },
                    onSignIn = { login(LoginNext.BACK) },
                    // Laporan yang belum terkirim tetap di outbox; peta tetap bisa dilihat tanpa masuk. Tumpukan layar akun
                    // dibuang: "Lihat peta tanpa masuk" kembali ke Beranda, bukan ke Profil akun sebelumnya.
                    onSignedOut = {
                        nav.resetToHome()
                        nav.navigate(LoginRoute(LoginNext.BACK))
                    },
                    extra = { flavor.ProfileExtra(nav) },
                )
            }
            composable<HistoryRoute> { HistoryRouteScreen(onBack = { nav.popBackStack() }, onOpen = { nav.navigate(DetailRoute(it.id)) }) }
            composable<PrivacySettingsRoute> { PrivacySettingsRouteScreen(onBack = { nav.popBackStack() }, onRules = { nav.navigate(RulesRoute) }) }
            composable<HelpRoute> { HelpScreen(app.content.help, onBack = { nav.popBackStack() }, onRules = { nav.navigate(RulesRoute) }) }
            composable<RulesRoute> { RulesScreen(app.content.rules, onBack = { nav.popBackStack() }, onPrivacy = { nav.navigate(PrivacyPolicyRoute) }) }
            composable<PrivacyPolicyRoute> {
                PrivacyPolicyScreen(
                    app.content.privacy,
                    onBack = { nav.popBackStack() },
                    onHelp = { nav.navigate(HelpRoute) },
                    onRight = { label -> sendPrivacyRequest(context, label) },
                )
            }
            composable<AgencyApplyRoute> {
                AgencyApplyRouteScreen(
                    onClose = { nav.popBackStack() },
                    onSubmitted = { nav.navigate(AgencyPendingRoute) { popUpTo<AgencyApplyRoute> { inclusive = true } } },
                )
            }
            composable<AgencyPendingRoute> { AgencyPendingRouteScreen(onClose = { nav.popBackStack() }, onHelp = { nav.navigate(HelpRoute) }) }

            // ---------------- Mode petugas ----------------
            composable<OfficialUpdateRoute> {
                OfficialUpdateRouteScreen(
                    onClose = { nav.popBackStack() },
                    onPublished = { message ->
                        nav.previousBackStackEntry?.savedStateHandle?.set(MESSAGE_KEY, message)
                        nav.popBackStack()
                    },
                )
            }

            with(flavor) { register(nav) }
        }
    }
}
