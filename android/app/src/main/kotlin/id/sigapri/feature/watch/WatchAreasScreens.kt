package id.sigapri.feature.watch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import id.sigapri.R
import id.sigapri.core.data.geo.Geo
import id.sigapri.core.data.remote.WatchAreaRules
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.WatchArea
import id.sigapri.core.model.WatchAreaKind
import id.sigapri.designsystem.component.alerts.WatchAreaItem
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.component.feedback.EmptyState
import id.sigapri.designsystem.component.feedback.EmptyStateVariant
import id.sigapri.designsystem.component.feedback.Snackbar
import id.sigapri.designsystem.component.forms.Slider
import id.sigapri.designsystem.component.forms.SliderMark
import id.sigapri.designsystem.component.forms.TextField
import id.sigapri.designsystem.component.navigation.BottomNav
import id.sigapri.designsystem.component.navigation.BottomSheet
import id.sigapri.designsystem.component.navigation.TopAppBar
import id.sigapri.designsystem.component.screen.InfoNote
import id.sigapri.designsystem.component.screen.MapHint
import id.sigapri.designsystem.component.screen.OsmAttribution
import id.sigapri.designsystem.component.screen.SettingsDivider
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.map.AreaCircleUi
import id.sigapri.designsystem.map.AreaCircles
import id.sigapri.designsystem.map.MapCamera
import id.sigapri.designsystem.map.MapProjection
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.map.LocalMapRenderer
import id.sigapri.map.rememberSigapMapState
import id.sigapri.navigation.Destinations
import java.time.Instant
import id.sigapri.designsystem.R as DsR
import id.sigapri.designsystem.component.alerts.WatchAreaKind as DsAreaKind

/** Skala peta Area Pantau: 15 m per dp (watch-areas.jsx `AREA_M_PER_PX`). */
const val AREA_METERS_PER_DP = 15.0

/** "1 km", "1,5 km", "500 m" (watch-areas.jsx `fmtRadius`). */
fun formatRadius(m: Int): String = if (m >= 1000) (m / 1000.0).toString().removeSuffix(".0").replace('.', ',') + " km" else "$m m"

val WatchAreaKind.ds: DsAreaKind
    get() = when (this) {
        WatchAreaKind.CURRENT -> DsAreaKind.Current
        WatchAreaKind.HOME -> DsAreaKind.Home
        WatchAreaKind.WORK -> DsAreaKind.Work
        WatchAreaKind.OTHER -> DsAreaKind.Other
    }

/** Ikon panah ke arah area yang di luar peta (watch-areas.jsx `south_west`). */
private fun directionIcon(bearing: Double): String =
    arrayOf("north", "north_east", "east", "south_east", "south", "south_west", "west", "north_west")[(((bearing % 360 + 360) % 360 + 22.5) / 45.0).toInt() % 8]

/**
 * Peta Area Pantau (watch-areas.jsx `AreaMap`): peta tidak bisa digeser, berpusat di [focus] dengan skala 15 m/dp,
 * lingkaran semua area, chip area di luar peta ("Kantor · 6,8 km dari sini"). [onPick] (ubah area) = ketuk peta untuk
 * memindahkan titik pusat.
 */
@Composable
fun AreaMap(
    areas: List<WatchArea>,
    focus: GeoPoint,
    height: Dp,
    modifier: Modifier = Modifier,
    selectedId: String? = null,
    onPick: ((GeoPoint) -> Unit)? = null,
    hint: (@Composable () -> Unit)? = null,
    showFar: Boolean = true,
) {
    val renderer = LocalMapRenderer.current
    val camera = MapCamera(focus.lat, focus.lng, MapProjection.zoomFor(focus.lat, AREA_METERS_PER_DP))
    val mapState = rememberSigapMapState { camera }
    androidx.compose.runtime.LaunchedEffect(focus) { mapState.moveTo(camera) }
    val newName = stringResource(R.string.areas_new_name)
    BoxWithConstraints(modifier.fillMaxWidth().height(height)) {
        val projection = MapProjection(camera, maxWidth, maxHeight)
        renderer.Render(mapState, muted = false, interactive = false, modifier = Modifier.fillMaxSize())
        val shown = areas.map { a ->
            val p = projection.toScreen(a.center.lat, a.center.lng)
            AreaCircleUi(a.id, a.kind.ds, a.name, p.x, p.y, Dp((a.radiusM / projection.metersPerDp).toFloat()), a.enabled, a.id == selectedId)
        }
        val visible = shown.filter { projection.isVisible(id.sigapri.designsystem.map.DpPoint(it.x, it.y)) }
        AreaCircles(visible, newName)
        if (onPick != null) {
            val density = LocalDensity.current
            Box(
                Modifier.fillMaxSize().pointerInput(camera) {
                    detectTapGestures { o ->
                        val (lat, lng) = with(density) { projection.fromScreen(o.x.toDp(), o.y.toDp()) }
                        onPick(GeoPoint(lat, lng))
                    }
                },
            )
        }
        hint?.let { Box(Modifier.align(Alignment.TopStart).padding(start = SigapDimens.space2, top = SigapDimens.space2)) { it() } }
        // Area di luar peta: chip di kiri bawah, hanya di daftar (watch-areas.jsx `far`) — saat mengubah area, tepi bawah
        // peta tertutup sheet.
        areas.firstOrNull { a -> a.id !in visible.map { it.id } && a.id != selectedId }?.takeIf { showFar }?.let { far ->
            val d = SigapFormat.distance(Geo.distanceM(focus, far.center))
            MapHint(
                directionIcon(Geo.bearingDeg(focus, far.center)),
                stringResource(R.string.areas_far, far.name, d),
                Modifier.align(Alignment.BottomStart).padding(start = SigapDimens.space2, bottom = SigapDimens.space2),
            )
        }
        OsmAttribution(
            Modifier
                .align(Alignment.BottomEnd)
                // Chip 24 dp di tengah area sentuh 48: geser 12 dp ke bawah agar tepi chip 6 dp (ubah area: 30 dp) dari bawah.
                .padding(end = SigapLayout.attributionPadding, bottom = if (onPick != null) SigapLayout.areaSheetOverlap + SigapLayout.attributionPadding else SigapLayout.attributionPadding)
                .offset(y = SigapDimens.space3),
        )
    }
}

/** Aksi daftar Area Pantau. */
class WatchAreasActions(
    val onTab: (String) -> Unit = {},
    val onAdd: () -> Unit = {},
    val onEdit: (String) -> Unit = {},
    val onToggle: (WatchArea, Boolean) -> Unit = { _, _ -> },
    val onRetry: () -> Unit = {},
)

data class WatchAreasUiState(
    val now: Instant,
    val areas: List<WatchArea> = emptyList(),
    val user: GeoPoint? = null,
    val loading: Boolean = true,
    val failed: Boolean = false,
) {
    val canAdd: Boolean get() = areas.size < WatchAreaRules.MAX_AREAS
    val focus: GeoPoint get() = areas.firstOrNull { it.kind == WatchAreaKind.CURRENT }?.center ?: user ?: areas.firstOrNull()?.center ?: id.sigapri.feature.home.HomeViewModel.DEFAULT_CENTER
}

/** Area Pantau (watch-areas.jsx `WatchAreasScreen`) atau keadaan kosong (empty-states.jsx `WatchAreasEmpty`). */
@Composable
fun WatchAreasScreen(state: WatchAreasUiState, actions: WatchAreasActions, modifier: Modifier = Modifier, message: String? = null) {
    val c = SigapTheme.colors
    Box(modifier.fillMaxSize().background(c.paper)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.statusBarsPadding()) { TopAppBar(stringResource(R.string.areas_title)) }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.loading && state.areas.isEmpty() -> Unit
                    state.failed && state.areas.isEmpty() -> EmptyState(
                        title = stringResource(R.string.areas_error_title),
                        modifier = Modifier.align(Alignment.Center),
                        variant = EmptyStateVariant.Error,
                        primaryLabel = stringResource(DsR.string.sigap_retry),
                        onPrimary = actions.onRetry,
                    )
                    state.areas.isEmpty() -> WatchAreasEmpty(state, actions.onAdd)
                    else -> AreaList(state, actions)
                }
            }
            Box(Modifier.fillMaxWidth().background(c.white).navigationBarsPadding()) { BottomNav(active = Destinations.WATCH, onChange = actions.onTab) }
        }
        message?.let {
            Snackbar(
                it,
                Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(12f)
                    .navigationBarsPadding()
                    .padding(start = SigapDimens.space3, end = SigapDimens.space3, bottom = SigapLayout.snackbarAboveNav),
            )
        }
    }
}

@Composable
private fun AreaList(state: WatchAreasUiState, actions: WatchAreasActions) {
    val c = SigapTheme.colors
    Column(Modifier.fillMaxSize()) {
        AreaMap(state.areas, state.focus, SigapLayout.areaMap)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space4, bottom = SigapDimens.space6),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space4),
        ) {
            Row(
                Modifier.fillMaxWidth().background(c.paper2, SigapShapes.md).padding(horizontal = SigapLayout.notePadding, vertical = SigapDimens.space3),
                horizontalArrangement = Arrangement.spacedBy(SigapDimens.space3),
            ) {
                Icon("radar", size = SigapLayout.icon20, tint = c.navy800)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SigapDimens.space1)) {
                    Text(stringResource(R.string.areas_info_title), style = SigapTheme.typography.titleS, color = c.ink1)
                    Text(stringResource(R.string.areas_info_body), style = SigapTheme.typography.bodyS, color = c.ink2)
                }
            }
            id.sigapri.designsystem.component.screen.AdaptiveRow(
                content = { Text(stringResource(R.string.areas_yours), Modifier.semantics { heading() }, style = SigapTheme.typography.titleM, color = c.ink1) },
                trailing = { Text(stringResource(R.string.areas_count, state.areas.size, WatchAreaRules.MAX_AREAS), style = SigapTheme.typography.bodyS, color = c.ink3) },
                modifier = Modifier.fillMaxWidth(),
                alignment = id.sigapri.designsystem.component.screen.AdaptiveRowAlignment.Baseline,
            )
            Column(Modifier.fillMaxWidth().background(c.white, SigapShapes.lg).border(SigapLayout.hairline, c.line, SigapShapes.lg)) {
                state.areas.forEachIndexed { i, a ->
                    if (i > 0) SettingsDivider(start = SigapLayout.sheetDividerInset)
                    WatchAreaItem(
                        name = a.name,
                        enabled = a.enabled,
                        onToggle = { on -> actions.onToggle(a, on) },
                        kind = a.kind.ds,
                        address = a.address,
                        radiusText = formatRadius(a.radiusM),
                        activeCount = if (a.enabled) a.activeIncidentCount else null,
                        note = when {
                            !a.enabled -> stringResource(R.string.areas_notif_off)
                            a.kind == WatchAreaKind.CURRENT -> a.updatedAt?.let { stringResource(R.string.areas_current_updated, SigapFormat.clock(it)) }
                            else -> null
                        },
                        onEdit = { actions.onEdit(a.id) },
                    )
                }
            }
            Button(stringResource(R.string.areas_add), onClick = actions.onAdd, variant = ButtonVariant.Secondary, icon = "add", enabled = state.canAdd)
        }
    }
}

@Composable
private fun WatchAreasEmpty(state: WatchAreasUiState, onAdd: () -> Unit) {
    val c = SigapTheme.colors
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(SigapLayout.areaEmptyMap)) {
            Box(Modifier.fillMaxSize().alpha(EMPTY_MAP_ALPHA)) { AreaMap(emptyList(), state.focus, SigapLayout.areaEmptyMap) }
            val navy = c.navy800
            val dash = c.navy600
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(SigapLayout.areaEmptyCircle)
                    .background(navy.copy(alpha = 0.08f), CircleShape)
                    .drawBehind {
                        drawCircle(
                            dash,
                            radius = size.minDimension / 2 - SigapLayout.areaEmptyStroke.toPx() / 2,
                            style = Stroke(SigapLayout.areaEmptyStroke.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(SigapLayout.gap6.toPx(), SigapDimens.space1.toPx()))),
                        )
                    }
                    .clearAndSetSemantics { },
                contentAlignment = Alignment.Center,
            ) { Icon("add_circle", size = SigapLayout.areaEmptyIcon, tint = navy) }
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = SigapDimens.space4, end = SigapDimens.space4, bottom = SigapDimens.space8),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space4, Alignment.CenterVertically),
        ) {
            EmptyState(
                title = stringResource(R.string.areas_empty_title),
                icon = "radar",
                body = stringResource(R.string.areas_empty_body),
                primaryLabel = stringResource(R.string.areas_add),
                onPrimary = onAdd,
            )
            InfoNote("visibility_off", stringResource(R.string.areas_empty_note), contentPadding = PaddingValues(horizontal = SigapLayout.notePadding, vertical = SigapDimens.space3))
        }
    }
}

private const val EMPTY_MAP_ALPHA = 0.55f

/** `marginTop: -24` pada elemen flex: tumbuh ke atas menutupi tepi bawah elemen sebelumnya. */
private fun Modifier.overlapAbove(): Modifier = layout { measurable, constraints ->
    val extra = SigapLayout.areaSheetOverlap.roundToPx()
    val p = measurable.measure(constraints.copy(minHeight = constraints.minHeight + extra, maxHeight = constraints.maxHeight + extra))
    layout(p.width, p.height - extra) { p.place(0, -extra) }
}

/** Draf ubah/tambah area. */
data class AreaDraft(
    val area: WatchArea,
    val isNew: Boolean,
)

class AreaEditActions(
    val onCancel: () -> Unit = {},
    val onName: (String) -> Unit = {},
    val onAddress: (String) -> Unit = {},
    val onRadius: (Int) -> Unit = {},
    val onPick: (GeoPoint) -> Unit = {},
    val onDelete: () -> Unit = {},
    val onSave: () -> Unit = {},
)

/** Tambah / ubah area (watch-areas.jsx, bagian `draft`): radius langsung terlihat di peta. */
@Composable
fun WatchAreaEditScreen(draft: AreaDraft, others: List<WatchArea>, actions: AreaEditActions, modifier: Modifier = Modifier, saving: Boolean = false, message: String? = null) {
    val c = SigapTheme.colors
    val a = draft.area
    val current = a.kind == WatchAreaKind.CURRENT
    Box(modifier.fillMaxSize().background(c.paper)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            TopAppBar(
                stringResource(if (draft.isNew) R.string.areas_edit_new else R.string.areas_edit_title),
                onBack = actions.onCancel,
                navIcon = "close",
                navLabel = stringResource(DsR.string.sigap_cancel),
            )
            AreaMap(
                areas = others.filterNot { it.id == a.id } + a,
                focus = a.center,
                height = SigapLayout.areaEditMap,
                selectedId = a.id,
                onPick = if (current) null else actions.onPick,
                showFar = false,
                hint = {
                    MapHint(
                        if (current) "my_location" else "touch_app",
                        stringResource(if (current) R.string.areas_hint_current else R.string.areas_hint_pick),
                    )
                },
            )
            BottomSheet(Modifier.weight(1f).overlapAbove().zIndex(2f)) {
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = SigapDimens.space5, end = SigapDimens.space5, top = SigapDimens.space1, bottom = SigapDimens.space4),
                    verticalArrangement = Arrangement.spacedBy(SigapDimens.space4),
                ) {
                    if (current) {
                        Row(horizontalArrangement = Arrangement.spacedBy(SigapDimens.space3)) {
                            Icon("my_location", size = SigapLayout.icon20, tint = c.navy800)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SigapLayout.gap2)) {
                                Text(a.name, style = SigapTheme.typography.titleS, color = c.ink1)
                                Text(stringResource(R.string.areas_current_note), style = SigapTheme.typography.bodyS, color = c.ink2)
                            }
                        }
                    } else {
                        TextField(a.name, actions.onName, label = stringResource(R.string.areas_name), placeholder = stringResource(R.string.areas_name_placeholder))
                        TextField(
                            a.address.orEmpty(),
                            actions.onAddress,
                            label = stringResource(R.string.areas_address),
                            placeholder = stringResource(DsR.string.sigap_search_placeholder),
                            leadingIcon = "search",
                        )
                    }
                    Slider(
                        value = a.radiusM.toFloat(),
                        onValueChange = { actions.onRadius(it.toInt()) },
                        label = stringResource(R.string.areas_radius),
                        min = WatchAreaRules.MIN_RADIUS_M.toFloat(),
                        max = WatchAreaRules.MAX_RADIUS_M.toFloat(),
                        step = WatchAreaRules.STEP_M.toFloat(),
                        marks = listOf(500f, 1000f, 2000f, 3000f).map { SliderMark(it, formatRadius(it.toInt())) },
                        format = { formatRadius(it.toInt()) },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
                        Icon("notifications", size = SigapLayout.icon16, tint = c.navy800)
                        Text(stringResource(R.string.areas_radius_note), style = SigapTheme.typography.bodyS, color = c.ink2)
                    }
                }
                val line = c.line
                Row(
                    Modifier
                        .fillMaxWidth()
                        .drawBehind { drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), SigapLayout.hairline.toPx()) }
                        .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapLayout.actionBarTop, bottom = SigapDimens.space4),
                    horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!draft.isNew && !current) {
                        Button(stringResource(R.string.areas_delete), onClick = actions.onDelete, variant = ButtonVariant.Text, icon = "delete", danger = true)
                    }
                    Button(
                        stringResource(R.string.areas_save),
                        onClick = actions.onSave,
                        modifier = Modifier.weight(1f),
                        fullWidth = true,
                        enabled = !saving && a.name.isNotBlank(),
                    )
                }
            }
        }
        message?.let {
            Snackbar(
                it,
                Modifier.align(Alignment.BottomCenter).zIndex(12f).navigationBarsPadding()
                    .padding(start = SigapDimens.space3, end = SigapDimens.space3, bottom = SigapLayout.fabAboveSheet),
            )
        }
    }
}
