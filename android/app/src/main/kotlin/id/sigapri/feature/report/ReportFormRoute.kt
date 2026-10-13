package id.sigapri.feature.report

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.SigapJson
import id.sigapri.designsystem.component.screen.LOCATION_PICKER_MAX_SHIFT_M
import id.sigapri.designsystem.component.screen.LocationPicker
import id.sigapri.designsystem.component.screen.LocationPickerBoundary
import id.sigapri.designsystem.component.screen.LocationPickerMode
import id.sigapri.designsystem.map.MapCamera
import id.sigapri.designsystem.map.MapProjection
import id.sigapri.feature.home.dialEmergency
import id.sigapri.map.LocalMapRenderer
import id.sigapri.map.SigapMapState
import id.sigapri.map.rememberSigapMapState
import id.sigapri.ui.key
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce

/**
 * Form Lapor tersambung ke [ReportFormViewModel]. [photosResult] = hasil kamera/galeri (JSON daftar [FormPhoto]) yang
 * ditaruh layar kamera di SavedStateHandle entri ini.
 */
@Composable
fun ReportFormRoute(
    onClose: () -> Unit,
    onCamera: (count: Int) -> Unit,
    onSaved: (reportId: String) -> Unit,
    photosResult: String?,
    onPhotosConsumed: () -> Unit,
    vm: ReportFormViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(vm) { vm.events.collect { e -> if (e is FormEvent.Saved) onSaved(e.reportId) } }
    LaunchedEffect(photosResult) {
        if (photosResult != null) {
            runCatching { SigapJson.decodeFromString(ReportFormViewModel.PhotoListSerializer, photosResult) }.onSuccess(vm::addPhotos)
            onPhotosConsumed()
        }
    }
    val close = { vm.discardDraft(); onClose() }
    BackHandler(onBack = close)
    ReportFormScreen(
        state = state,
        actions = ReportFormActions(
            onClose = close,
            onCategory = vm::selectCategory,
            onSubtype = vm::selectSubtype,
            onText = vm::setText,
            onRecenter = vm::recenter,
            onAddPhoto = { onCamera(state.draft.photos.size) },
            onAnonymous = vm::setAnonymous,
            onWifiOnly = vm::setWifiOnly,
            onSubmit = vm::submit,
            onCall = { dialEmergency(context) },
        ),
        picker = { s -> MapLocationPicker(s, onPinMoved = vm::movePin, onRecenter = vm::recenter, onManualCenter = vm::moveManualCenter) },
    )
}

/** Meter per dp peta pemilih: lingkaran 78 dp = 150 m (location-picker.jsx). */
private val PICKER_METERS_PER_DP = LOCATION_PICKER_MAX_SHIFT_M / LocationPickerBoundary.value.toDouble()

fun pickerCamera(center: GeoPoint): MapCamera =
    MapCamera(center.lat, center.lng, MapProjection.zoomFor(center.lat, PICKER_METERS_PER_DP))

/**
 * Pemilih lokasi dengan peta dari [LocalMapRenderer]. Mode GPS/offline: kamera tetap berpusat di lokasi pengguna, peta
 * tidak bisa digeser, posisi pin = selisih proyeksi dari pusat. Mode tanpa lokasi: peta digeser, pin di tengah.
 */
@OptIn(FlowPreview::class)
@Composable
fun MapLocationPicker(
    state: ReportFormUiState,
    onPinMoved: (GeoPoint) -> Unit,
    onRecenter: () -> Unit,
    onManualCenter: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val renderer = LocalMapRenderer.current
    val anchor = state.user?.point ?: state.manualCenter
    val mapState: SigapMapState = rememberSigapMapState { pickerCamera(anchor) }
    val manual = state.mode == LocationPickerMode.Manual
    // Lokasi pengguna berubah (fix baru) → pusatkan ulang; pada mode manual kamera milik pengguna.
    LaunchedEffect(state.user?.point) { state.user?.point?.let { mapState.moveTo(pickerCamera(it)) } }
    LaunchedEffect(manual) {
        if (manual) snapshotFlow { mapState.camera }.debounce(MANUAL_DEBOUNCE).collect { onManualCenter(GeoPoint(it.lat, it.lng)) }
    }
    // Proyeksi relatif pusat: ukuran 0 → toScreen() langsung memberi selisih dari pusat kamera.
    val projection = MapProjection(pickerCamera(anchor), Dp(0f), Dp(0f))
    val pin = state.draft.pin
    val offset = if (pin != null && state.mode == LocationPickerMode.Gps) {
        projection.toScreen(state.reportPoint.lat, state.reportPoint.lng).let { DpOffset(it.x, it.y) }
    } else {
        DpOffset.Zero
    }
    LocationPicker(
        category = state.draft.category.key,
        mode = state.mode,
        pinOffset = offset,
        onPinMoved = { o ->
            val (lat, lng) = projection.fromScreen(o.x, o.y)
            onPinMoved(GeoPoint(lat, lng))
        },
        onRecenter = onRecenter,
        modifier = modifier,
        accuracyM = state.user?.accuracyM,
        map = { renderer.Render(mapState, muted = state.mode == LocationPickerMode.Offline, interactive = manual, modifier = Modifier.fillMaxSize()) },
    )
}

private val MANUAL_DEBOUNCE = 250.milliseconds
