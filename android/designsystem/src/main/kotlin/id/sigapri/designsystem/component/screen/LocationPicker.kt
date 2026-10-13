package id.sigapri.designsystem.component.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.component.core.IconButton
import id.sigapri.designsystem.component.core.IconButtonVariant
import id.sigapri.designsystem.component.incident.MapPin
import id.sigapri.designsystem.component.report.AccuracyChip
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.map.StaticMapSurface
import id.sigapri.designsystem.map.pinTipAt
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapElevation
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.designsystem.theme.sigapShadow
import kotlin.math.hypot

/** Keadaan pemilih lokasi form Lapor. */
enum class LocationPickerMode {
    /** Lokasi GPS diketahui & online: pin bisa digeser dalam lingkaran batas. */
    Gps,

    /** Offline: pin terkunci di lokasi GPS (report-form.jsx "Saat offline pin tidak bisa digeser"). */
    Offline,

    /**
     * Lokasi tidak diketahui (izin ditolak / belum ada fix): peta digeser, pin tetap di tengah, tanpa lingkaran dan
     * tanpa indikator akurasi (permissions.jsx: "titik kejadian harus kamu pilih sendiri di peta").
     */
    Manual,
}

/** Tinggi kotak peta 208 dp (location-picker.jsx `H`). */
val LocationPickerHeight: Dp = 208.dp

/** Jari-jari lingkaran batas 78 dp = 150 m (location-picker.jsx `R`). Skala peta dipilih sehingga keduanya sama. */
val LocationPickerBoundary: Dp = 78.dp

/** Batas geser pin dalam meter (CLAUDE.md » Angka ambang: geser pin maksimal 150 m). */
const val LOCATION_PICKER_MAX_SHIFT_M: Int = 150

/**
 * Pemilih titik kejadian (ui_kits/android/location-picker.jsx): peta [map] di latar, lingkaran batas putus-putus,
 * titik pengguna, [MapPin] yang bisa digeser (ujung pin dibatasi [boundary] dari pusat), chip akurasi, chip petunjuk,
 * atribusi OSM, dan tombol "Kembali ke lokasiku". [pinOffset] = posisi ujung pin relatif pusat kotak; [onPinMoved]
 * dipanggil saat geser selesai. Mode [LocationPickerMode.Manual]: pin di tengah, peta yang digeser pengguna.
 */
@Composable
fun LocationPicker(
    category: CategoryKey,
    mode: LocationPickerMode,
    pinOffset: DpOffset,
    onPinMoved: (DpOffset) -> Unit,
    onRecenter: () -> Unit,
    modifier: Modifier = Modifier,
    accuracyM: Int? = null,
    boundary: Dp = LocationPickerBoundary,
    map: @Composable BoxScope.() -> Unit = { StaticMapSurface(Modifier.fillMaxSize(), muted = mode == LocationPickerMode.Offline) },
) {
    val c = SigapTheme.colors
    val density = LocalDensity.current
    val draggable = mode == LocationPickerMode.Gps
    val shown = if (draggable) pinOffset else DpOffset.Zero
    var drag by remember(shown) { mutableStateOf(shown) }
    val latestMoved by rememberUpdatedState(onPinMoved)
    val pinState = when (mode) {
        LocationPickerMode.Gps -> stringResource(R.string.sigap_picker_hint_drag)
        LocationPickerMode.Offline -> stringResource(R.string.sigap_picker_hint_locked)
        LocationPickerMode.Manual -> null
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(LocationPickerHeight)
            .clip(SigapShapes.lg)
            .background(c.mapLand)
            .border(1.dp, c.line, SigapShapes.lg),
    ) {
        map()
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cx = maxWidth / 2
            val cy = maxHeight / 2
            if (mode != LocationPickerMode.Manual) {
                val boundaryFill = c.navy800.copy(alpha = 0.08f)
                val boundaryLine = c.navy600
                val halo = c.userLocation.copy(alpha = 0.18f)
                val dot = c.userLocation
                val ring = c.pinRing
                Canvas(Modifier.fillMaxSize().clearAndSetSemantics { }) {
                    val center = Offset(size.width / 2, size.height / 2)
                    if (mode == LocationPickerMode.Gps) {
                        drawCircle(boundaryFill, boundary.toPx(), center)
                        drawCircle(
                            boundaryLine,
                            boundary.toPx(),
                            center,
                            style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
                        )
                    }
                    drawCircle(halo, (if (mode == LocationPickerMode.Offline) 30.dp else 12.dp).toPx(), center)
                    drawCircle(dot, 6.dp.toPx(), center)
                    drawCircle(ring, 6.dp.toPx(), center, style = Stroke(2.5.dp.toPx()))
                }
            }
            val tip = if (draggable) drag else DpOffset.Zero
            Box(
                Modifier
                    .pinTipAt(cx + tip.x, cy + tip.y)
                    // Deskripsi pin (kategori) digabung dengan petunjuk chip sebagai keadaan.
                    .semantics(mergeDescendants = true) { if (pinState != null) stateDescription = pinState }
                    .then(
                        if (draggable) {
                            Modifier.pointerInput(boundary, shown) {
                                detectDragGestures(
                                    onDragEnd = { latestMoved(drag) },
                                    onDragCancel = { latestMoved(drag) },
                                ) { change, amount ->
                                    change.consume()
                                    val nx = drag.x + with(density) { amount.x.toDp() }
                                    val ny = drag.y + with(density) { amount.y.toDp() }
                                    val d = hypot(nx.value, ny.value)
                                    drag = if (d <= boundary.value) DpOffset(nx, ny) else DpOffset(nx * (boundary.value / d), ny * (boundary.value / d))
                                }
                            }
                        } else {
                            Modifier
                        },
                    ),
            ) { MapPin(category, status = StatusKey.Active, label = null) }
        }
        if (accuracyM != null && mode != LocationPickerMode.Manual) {
            AccuracyChip(accuracyM, Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 8.dp))
        }
        if (pinState != null) {
            MapHint(
                icon = if (mode == LocationPickerMode.Offline) "lock" else "open_with",
                text = pinState,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 8.dp),
            )
        }
        // Chip atribusi 24 dp di tengah area sentuh 48 dp: tepi atas chip 9 dp dari atas kotak (location-picker.jsx).
        OsmAttribution(Modifier.align(Alignment.TopEnd).offset(y = (-3).dp).padding(end = 8.dp))
        if (draggable) {
            IconButton(
                icon = "my_location",
                label = stringResource(R.string.sigap_picker_recenter),
                onClick = { drag = DpOffset.Zero; onRecenter() },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 6.dp),
                variant = IconButtonVariant.Surface,
            )
        }
    }
}

/**
 * Chip petunjuk putih di atas peta (location-picker.jsx, watch-areas.jsx `MapHint`): tinggi 26, ikon 14,
 * `label-m` ink-2, bayangan E1 (melayang di atas peta). Dekoratif: isinya dibacakan lewat elemen lain.
 */
@Composable
fun MapHint(icon: String, text: String, modifier: Modifier = Modifier) {
    val c = SigapTheme.colors
    Row(
        modifier
            .defaultMinSize(minHeight = 26.dp)
            .sigapShadow(SigapElevation.E1, SigapShapes.full)
            .background(c.white, SigapShapes.full)
            .padding(start = 7.dp, end = 10.dp, top = 2.dp, bottom = 2.dp)
            .clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, size = 14.dp, tint = c.ink2)
        Text(text, style = SigapTheme.typography.labelM, color = c.ink2)
    }
}

@SigapPreviews
@Composable
private fun LocationPickerPreview() = SigapPreviewSurface {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LocationPicker(CategoryKey.Flood, LocationPickerMode.Gps, DpOffset(30.dp, (-20).dp), onPinMoved = {}, onRecenter = {}, accuracyM = 15)
        LocationPicker(CategoryKey.Flood, LocationPickerMode.Offline, DpOffset.Zero, onPinMoved = {}, onRecenter = {}, accuracyM = 40)
    }
}
