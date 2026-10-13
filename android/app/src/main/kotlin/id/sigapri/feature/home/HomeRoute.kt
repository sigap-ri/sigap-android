package id.sigapri.feature.home

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.zIndex
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.sigapri.R
import id.sigapri.core.data.geo.Geo
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.StillHappeningAnswer
import id.sigapri.designsystem.component.feedback.Snackbar
import id.sigapri.designsystem.component.screen.HomeMode
import id.sigapri.designsystem.map.MapCamera
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.map.rememberSigapMapState
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/** Tujuan navigasi dari Beranda. */
class HomeNav(
    val openIncident: (String) -> Unit,
    val openComments: (String) -> Unit,
    val search: () -> Unit,
    val notifications: () -> Unit,
    val report: () -> Unit,
    val tab: (String) -> Unit,
    val watchAreas: () -> Unit,
    /** Belum masuk → konfirmasi "Saya melihat ini" membuka layar masuk dulu. */
    val signedIn: () -> Boolean = { true },
    val login: () -> Unit = {},
)

/**
 * Beranda yang tersambung ke [HomeViewModel]. [focus] = titik dari Pencarian untuk memusatkan peta;
 * [stillHappeningId] membuka sheet "Masih terjadi?" (dari notifikasi `still_happening_ask` / menu debug; [stillAsReporter]
 * = pengingat pelapor `my_report_still_happening`);
 * [openSafety] membuka "Kabari orang terdekat".
 */
@Composable
fun HomeRoute(
    nav: HomeNav,
    focus: GeoPoint? = null,
    onFocusConsumed: () -> Unit = {},
    stillHappeningId: String? = null,
    stillAsReporter: Boolean = false,
    openSafety: Boolean = false,
    focusIncidentId: String? = null,
    vm: HomeViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val stillLoaded by vm.stillIncident.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    var mode by rememberSaveable { mutableStateOf(HomeMode.Map) }
    val mapState = rememberSigapMapState {
        val p = state.user?.point ?: HomeViewModel.DEFAULT_CENTER
        MapCamera(p.lat, p.lng, MapCamera.DEFAULT_ZOOM)
    }
    // Pusatkan ke pengguna sekali saat lokasi pertama kali diketahui.
    var centered by rememberSaveable { mutableStateOf(state.user != null) }
    LaunchedEffect(state.user?.point) {
        val p = state.user?.point
        if (p != null && !centered) {
            mapState.moveTo(MapCamera(p.lat, p.lng, MapCamera.DEFAULT_ZOOM))
            centered = true
        }
    }
    LaunchedEffect(focus) {
        if (focus != null) {
            mapState.moveTo(MapCamera(focus.lat, focus.lng, MapCamera.DEFAULT_ZOOM))
            onFocusConsumed()
        }
    }
    // "Lihat di peta" dari notifikasi sistem: pusatkan sekali ke kejadian setelah datanya tersedia.
    var focusHandled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(focusIncidentId, state.incidents) {
        if (focusHandled || focusIncidentId == null) return@LaunchedEffect
        state.incidents.firstOrNull { it.incident.id == focusIncidentId }?.let {
            mapState.moveTo(MapCamera(it.incident.center.lat, it.incident.center.lng, MapCamera.DEFAULT_ZOOM))
            focusHandled = true
        }
    }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var messageSeq by rememberSaveable { mutableIntStateOf(0) }
    val show = { text: String -> message = text; messageSeq++ }
    LaunchedEffect(vm) {
        vm.messages.collect { m -> show(if (m.arg != null) resources.getString(m.res, m.arg) else resources.getString(m.res)) }
    }

    // Sheet modal di atas Beranda.
    var safetyOpen by rememberSaveable { mutableStateOf(false) }
    var stillId by rememberSaveable { mutableStateOf<String?>(null) }
    var stillToast by rememberSaveable { mutableStateOf<Int?>(null) }
    var lastStillId by rememberSaveable { mutableStateOf<String?>(null) }
    var stillReporter by rememberSaveable { mutableStateOf(false) }
    // Argumen route dipakai sekali saja — tidak dibuka ulang setelah activity dibuat ulang (rotasi, mode gelap).
    var routeArgsHandled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!routeArgsHandled) {
            stillId = stillHappeningId
            stillReporter = stillAsReporter
            safetyOpen = openSafety && state.safetyEnabled
            routeArgsHandled = true
        }
    }
    // Setiap Beranda tampil lagi (setelah masuk/keluar atau membaca notifikasi) jumlah belum dibaca dimuat ulang.
    LaunchedEffect(Unit) { vm.refreshUnread() }
    LaunchedEffect(safetyOpen) { if (safetyOpen) vm.loadContacts() }
    LaunchedEffect(stillId) { stillId?.let { id -> if (state.incidents.none { it.incident.id == id }) vm.loadStill(id) } }
    LaunchedEffect(stillToast) { if (stillToast != null) { delay(STILL_TOAST); stillToast = null } }

    HomeScreen(
        state = state,
        mode = mode,
        onModeChange = { mode = it },
        mapState = mapState,
        message = message,
        messageSeq = messageSeq,
        actions = HomeActions(
            onOpenIncident = nav.openIncident,
            onOpenComments = nav.openComments,
            onSearch = nav.search,
            onBell = nav.notifications,
            onReport = nav.report,
            onTab = nav.tab,
            onRetry = vm::refresh,
            onLocate = vm::locate,
            onWatchAreas = nav.watchAreas,
            onSafety = { safetyOpen = true },
            onCall = { dialEmergency(context) },
            onSetCorroborated = { id, on -> if (nav.signedIn()) vm.setCorroborated(id, on) else nav.login() },
        ),
        overlay = {
            val alert = state.incidents.firstOrNull { it.incident.status == id.sigapri.core.model.IncidentStatus.ACTIVE && (it.distanceM ?: Double.MAX_VALUE) <= LIST_RADIUS_M }
            if (safetyOpen) {
                SafetySheet(
                    incident = alert?.incident,
                    distanceM = alert?.distanceM,
                    contacts = contacts,
                    onDismiss = { safetyOpen = false },
                    onSend = { count, text ->
                        shareSafeMessage(context, text)
                        safetyOpen = false
                        show(resources.getString(R.string.safety_sent, count))
                    },
                    onCall = { dialEmergency(context) },
                )
            }
            val still = stillId?.let { id ->
                state.incidents.firstOrNull { it.incident.id == id }
                    ?: stillLoaded?.takeIf { it.id == id }?.let { inc -> IncidentItem(inc, state.user?.let { u -> Geo.distanceM(u.point, inc.center) }, null) }
            }
            if (still != null) {
                StillHappeningSheet(still.incident, still.distanceM, state.now, asReporter = stillReporter) { answer ->
                    if (answer != null) vm.answerStillHappening(still.incident.id, answer)
                    lastStillId = still.incident.id
                    stillId = null
                    stillToast = when (answer) {
                        StillHappeningAnswer.YES -> R.string.still_done_yes
                        StillHappeningAnswer.NO -> R.string.still_done_no
                        else -> R.string.still_closed
                    }
                }
            }
            stillToast?.let { res ->
                Snackbar(
                    stringResource(res),
                    Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(12f)
                        .navigationBarsPadding()
                        .padding(start = SigapDimens.space3, end = SigapDimens.space3, bottom = SigapLayout.snackbarAboveNav),
                    actionLabel = stringResource(R.string.still_again),
                    onAction = { stillToast = null; stillId = lastStillId },
                )
            }
        },
    )
}

private val STILL_TOAST = 4_000.milliseconds

/** "Saya aman" lewat aplikasi pesan milik pengguna — share sheet sistem, tidak lewat server SIGAP. */
fun shareSafeMessage(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    runCatching { context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** 112 lewat dialer (tanpa izin CALL_PHONE). */
fun dialEmergency(context: Context) {
    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, "tel:112".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
