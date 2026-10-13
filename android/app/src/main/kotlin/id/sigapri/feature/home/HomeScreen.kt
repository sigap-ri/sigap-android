@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package id.sigapri.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.Category
import id.sigapri.core.model.IncidentStatus
import id.sigapri.designsystem.R as DsR
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.component.core.IconButton
import id.sigapri.designsystem.component.core.IconButtonVariant
import id.sigapri.designsystem.component.feedback.EmptyState
import id.sigapri.designsystem.component.feedback.EmptyStateLayout
import id.sigapri.designsystem.component.feedback.EmptyStateVariant
import id.sigapri.designsystem.component.feedback.OfflineBanner
import id.sigapri.designsystem.component.feedback.Skeleton
import id.sigapri.designsystem.component.feedback.Snackbar
import id.sigapri.designsystem.component.incident.CategoryChip
import id.sigapri.designsystem.component.incident.IncidentCard
import id.sigapri.designsystem.component.incident.IncidentFeedCard
import id.sigapri.designsystem.component.navigation.BottomNav
import id.sigapri.designsystem.component.navigation.BottomSheet
import id.sigapri.designsystem.component.navigation.Fab
import id.sigapri.designsystem.component.report.EmergencyCallout
import id.sigapri.designsystem.component.screen.AdaptiveRow
import id.sigapri.designsystem.component.screen.HomeMode
import id.sigapri.designsystem.component.screen.HomeToggle
import id.sigapri.designsystem.component.screen.InfoNote
import id.sigapri.designsystem.component.screen.InfoNoteTone
import id.sigapri.designsystem.component.screen.OsmAttribution
import id.sigapri.designsystem.component.screen.SearchBar
import id.sigapri.designsystem.component.screen.SheetGrip
import id.sigapri.designsystem.component.screen.SheetHead
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.map.MapCamera
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.map.MapPinUi
import id.sigapri.map.SigapMap
import id.sigapri.map.SigapMapState
import id.sigapri.map.zoomInto
import id.sigapri.ui.categoryLabel
import id.sigapri.ui.key
import id.sigapri.ui.pinLabel
import id.sigapri.ui.statusMeta
import id.sigapri.ui.toFeedMedia
import java.time.Instant
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Tinggi sheet Beranda (home-screen.jsx `SHEET_TOPS`): peek / setengah / penuh. */
enum class SheetValue { Peek, Half, Full }

/** Radius daftar "Kejadian di sekitarmu" (m): 2 km, diperluas ke 5 km dari keadaan kosong (states.jsx). */
const val LIST_RADIUS_M = 2_000.0
const val LIST_RADIUS_WIDE_M = 5_000.0

/** Radius "Saya melihat ini" (CLAUDE.md » Angka ambang). */
const val CORROBORATION_RADIUS_M = 500.0

/** Aksi Beranda yang diteruskan ke navigasi / ViewModel. */
class HomeActions(
    val onOpenIncident: (String) -> Unit = {},
    val onOpenComments: (String) -> Unit = {},
    val onSearch: () -> Unit = {},
    val onBell: () -> Unit = {},
    val onReport: () -> Unit = {},
    val onTab: (String) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLocate: () -> Unit = {},
    val onWatchAreas: () -> Unit = {},
    val onSafety: () -> Unit = {},
    val onCall: () -> Unit = {},
    val onSetCorroborated: (String, Boolean) -> Unit = { _, _ -> },
)

/**
 * Beranda (alur "Beranda, peta & feed"): pengalih Peta/Feed di atas. Peta = satu pin per kejadian + sheet tiga tinggi;
 * Feed = satu kartu per kejadian. Offline: banner "Offline · data terakhir HH.MM", data cache diurutkan menurut jarak
 * (Feed tidak tersedia offline — prototipe tidak menampilkan pengalih saat offline).
 * [overlay] = sheet modal di atas Beranda ("Masih terjadi?", "Kabari orang terdekat").
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    mode: HomeMode,
    onModeChange: (HomeMode) -> Unit,
    mapState: SigapMapState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
    initialSheet: SheetValue? = null,
    message: String? = null,
    messageSeq: Int = 0,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(message, messageSeq) { if (message != null) toast = message }
    LaunchedEffect(toast) { if (toast != null) { delay(TOAST); toast = null } }
    Box(modifier.fillMaxSize().background(SigapTheme.colors.paper)) {
        if (mode == HomeMode.Map || !state.online) {
            HomeMapContent(state, onModeChange, mapState, actions, initialSheet, onToast = { toast = it })
        } else {
            FeedContent(state, onModeChange, actions, onToast = { toast = it })
        }
        toast?.let {
            Snackbar(
                it,
                Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(12f)
                    .navigationBarsPadding()
                    .padding(start = SigapDimens.space3, end = SigapDimens.space3, bottom = SigapLayout.snackbarAboveNav),
            )
        }
        overlay()
    }
}

private val TOAST = 2_800.milliseconds

@Composable
private fun CategoryChipsRow(
    selected: Set<Category>,
    onToggle: (Category) -> Unit,
    onMap: Boolean,
    history: Boolean? = null,
    onHistory: () -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = SigapDimens.space3, end = SigapDimens.space3, top = SigapDimens.space2),
        horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2),
    ) {
        Category.entries.forEach { c -> CategoryChip(selected = c in selected, onClick = { onToggle(c) }, category = c.key, onMap = onMap) }
        if (history != null) {
            CategoryChip(selected = history, onClick = onHistory, label = stringResource(R.string.home_history_chip), icon = "history", onMap = onMap)
        }
    }
}

@Composable
private fun HomeMapContent(
    state: HomeUiState,
    onModeChange: (HomeMode) -> Unit,
    mapState: SigapMapState,
    actions: HomeActions,
    initialSheet: SheetValue?,
    onToast: (String) -> Unit,
) {
    val offline = !state.online
    val phase = state.phase
    val error = phase == HomePhase.Error
    var selected by rememberSaveable { mutableStateOf(setOf<Category>()) }
    var history by rememberSaveable { mutableStateOf(false) }
    var wide by rememberSaveable { mutableStateOf(false) }
    val matches = { c: Category -> selected.isEmpty() || c in selected }
    val radius = if (wide) LIST_RADIUS_WIDE_M else LIST_RADIUS_M
    // "Kosong" ditentukan dari data sekitar TANPA filter chip: chip yang tidak cocok bukan berarti tidak ada laporan.
    val nearby = state.incidents.filter { it.incident.status != IncidentStatus.RESOLVED && (it.distanceM ?: 0.0) <= radius }
    val list = nearby.filter { matches(it.incident.canonicalCategory) }
    val now = state.now
    val pins = state.incidents
        .filter { matches(it.incident.canonicalCategory) && (it.incident.status != IncidentStatus.RESOLVED || history) }
        // Prioritas jangkar cluster: Berlangsung, lalu jumlah laporan terbanyak.
        .sortedWith(compareBy({ it.incident.status != IncidentStatus.ACTIVE }, { -it.incident.reportCount }))
        .map { MapPinUi(it.incident.id, it.incident.center, it.incident.canonicalCategory.key, it.incident.status.key, it.incident.reportCount, pinLabel(it.incident, now)) }
    val loading = phase == HomePhase.Loading
    val empty = phase == HomePhase.Ready && !offline && nearby.isEmpty()
    // states.jsx `HomeStateScreen`: memuat & error tanpa pengalih Peta/Feed.
    val showToggle = !offline && phase == HomePhase.Ready
    // Error: sheet penuh agar "Darurat jiwa? Hubungi 112" selalu terlihat (docs/visual-diff.md V27).
    val defaultSheet = initialSheet ?: when {
        error -> SheetValue.Full
        offline || empty -> SheetValue.Half
        else -> SheetValue.Peek
    }
    var sheetValue by rememberSaveable(offline, error, empty, loading) { mutableStateOf(defaultSheet) }
    val clusterToast = stringResource(R.string.home_cluster_toast)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val navTop = maxHeight - bottomInset - SigapLayout.bottomNavHeight
        val shift = if (showToggle) SigapLayout.sheetToggleShift else 0.dp
        val peek = if (loading) SigapLayout.sheetStateLoading else SigapLayout.sheetPeek
        val tops = mapOf(
            SheetValue.Peek to navTop - peek + shift,
            SheetValue.Half to navTop - SigapLayout.sheetHalf + shift,
            SheetValue.Full to topInset + SigapLayout.sheetFullTop,
        )
        val anchors = with(density) { DraggableAnchors { SheetValue.entries.forEach { v -> v at tops.getValue(v).toPx() } } }
        val drag = remember(offline, error, empty, loading) { AnchoredDraggableState(sheetValue) }
        LaunchedEffect(anchors) { drag.updateAnchors(anchors, drag.targetValue) }
        LaunchedEffect(drag.settledValue) { sheetValue = drag.settledValue }
        val scope = rememberCoroutineScope()
        val offsetPx = drag.offset.takeIf { !it.isNaN() } ?: with(density) { tops.getValue(sheetValue).toPx() }
        val sheetTop: Dp = with(density) { offsetPx.toDp() }
        val full = sheetValue == SheetValue.Full

        SigapMap(
            state = mapState,
            pins = pins,
            user = state.user?.point,
            muted = offline || error,
            onPinClick = actions.onOpenIncident,
            onClusterClick = { g ->
                mapState.moveTo(zoomInto(g, mapState.camera))
                onToast(clusterToast.format(g.items.size))
            },
        )
        // Bagian atas (z 4): bilah cari / banner offline, pengalih Peta/Feed, chip kategori.
        Column(Modifier.fillMaxWidth().zIndex(4f).statusBarsPadding()) {
            if (offline) {
                OfflineBanner(
                    lastSync = state.lastSync?.let(SigapFormat::clock) ?: "–",
                    detail = state.pendingReports.takeIf { it > 0 }?.let { stringResource(R.string.home_offline_pending, it) },
                    onRetry = actions.onRetry,
                )
            } else {
                SearchBar(onSearch = actions.onSearch, onBell = actions.onBell, unread = state.unread)
            }
            if (showToggle) HomeToggle(HomeMode.Map, onChange = onModeChange)
            CategoryChipsRow(selected, { c -> selected = if (c in selected) selected - c else selected + c }, onMap = true, history = history, onHistory = { history = !history })
        }
        // Atribusi peta selalu terlihat di atas sheet (chip 24 di tengah area sentuh 48; tepi bawah chip 6 di atas sheet).
        if (!full) {
            OsmAttribution(
                Modifier
                    .zIndex(5f)
                    .offset(x = SigapLayout.attributionStart, y = sheetTop - SigapLayout.attributionAboveSheet - (SigapDimens.touchMin + SigapLayout.attributionHeight) / 2),
            )
        }
        if (offline || full) {
            Box(
                Modifier
                    .zIndex(8f)
                    .align(Alignment.BottomEnd)
                    .padding(end = SigapDimens.space4, bottom = SigapLayout.fabBottomOverNav + bottomInset),
            ) { Fab(onClick = actions.onReport) }
        } else {
            Box(Modifier.zIndex(5f).align(Alignment.TopEnd).padding(end = SigapDimens.space4).offset(y = sheetTop - SigapLayout.fabAboveSheet)) {
                Fab(onClick = actions.onReport)
            }
            if (!error) {
                IconButton(
                    icon = "my_location",
                    label = stringResource(R.string.home_locate),
                    onClick = {
                        actions.onLocate()
                        state.user?.let { mapState.moveTo(MapCamera(it.point.lat, it.point.lng, MapCamera.DEFAULT_ZOOM)) }
                    },
                    variant = IconButtonVariant.Surface,
                    modifier = Modifier
                        .zIndex(5f)
                        .align(Alignment.TopEnd)
                        .padding(end = SigapLayout.locateEnd)
                        .offset(y = sheetTop - SigapLayout.locateAboveSheet),
                )
            }
        }
        // Sheet (z 6): terlihat dari tepinya sampai BottomNav; tarik pegangan/kepala untuk mengubah tinggi.
        // Isi selalu setinggi sheet penuh dan dipotong tepi sheet (prototipe: overflow hidden), tidak dipadatkan.
        Box(
            Modifier
                .zIndex(6f)
                .fillMaxWidth()
                .offset { IntOffset(0, offsetPx.roundToInt()) }
                .height((navTop - sheetTop).coerceAtLeast(0.dp))
                .clipToBounds(),
        ) {
            BottomSheet(
                Modifier
                    .wrapContentHeight(Alignment.Top, unbounded = true)
                    .height((navTop - tops.getValue(SheetValue.Full)).coerceAtLeast(0.dp)),
            ) {
                Column(Modifier.fillMaxWidth().anchoredDraggable(drag, Orientation.Vertical)) {
                    SheetHeader(state, list.size, radius, phase)
                }
                SheetBody(state, list, empty, phase, actions, onExpand = { wide = true })
            }
            SheetGrip(
                expanded = full,
                onCycle = {
                    val next = SheetValue.entries[(sheetValue.ordinal + 1) % SheetValue.entries.size]
                    sheetValue = next
                    scope.launch { drag.animateTo(next) }
                },
                modifier = Modifier.align(Alignment.TopCenter).anchoredDraggable(drag, Orientation.Vertical),
            )
        }
        Box(Modifier.zIndex(7f).align(Alignment.BottomCenter).fillMaxWidth().background(SigapTheme.colors.white).navigationBarsPadding()) {
            BottomNav(active = "home", onChange = actions.onTab)
        }
    }
}

@Composable
private fun SheetHeader(state: HomeUiState, count: Int, radius: Double, phase: HomePhase) {
    val area = state.user?.areaLabel
    val dist = SigapFormat.distance(radius)
    when {
        !state.online -> SheetHead(stringResource(R.string.home_offline_title), sub = stringResource(R.string.home_offline_sub))
        phase == HomePhase.Loading -> SheetHead(stringResource(R.string.home_title), sub = stringResource(R.string.home_loading_sub))
        phase == HomePhase.Error -> Box(Modifier.height(SigapDimens.touchMin / 2))
        else -> SheetHead(
            stringResource(R.string.home_title),
            sub = if (area != null) stringResource(R.string.home_sub_area, count, dist, area) else stringResource(R.string.home_sub, count, dist),
        )
    }
}

@Composable
private fun ColumnScope.SheetBody(
    state: HomeUiState,
    list: List<IncidentItem>,
    nothingNearby: Boolean,
    phase: HomePhase,
    actions: HomeActions,
    onExpand: () -> Unit,
) {
    val offline = !state.online
    when (phase) {
        HomePhase.Loading -> repeat(3) { i -> SkeletonRow(i) }
        // Isi sheet selalu setinggi sheet penuh, jadi pesan error diletakkan dari atas area yang terlihat.
        HomePhase.Error -> Column(Modifier.padding(top = SigapDimens.space2)) {
            var retrying by remember { mutableStateOf(false) }
            LaunchedEffect(state.loading) { if (!state.loading) retrying = false }
            EmptyState(
                title = stringResource(R.string.home_error_title),
                variant = EmptyStateVariant.Error,
                body = stringResource(R.string.home_error_body),
                primaryLabel = stringResource(if (retrying) R.string.retry_running else DsR.string.sigap_retry),
                onPrimary = { retrying = true; actions.onRetry() },
            )
            EmergencyCallout(onCall = actions.onCall)
        }
        else -> {
            if (offline) {
                InfoNote(
                    "schedule_send",
                    stringResource(R.string.home_offline_note),
                    Modifier.padding(start = SigapDimens.space4, end = SigapDimens.space4, bottom = SigapDimens.space1),
                    tone = InfoNoteTone.Paper,
                )
            }
            if (state.safetyEnabled && !offline && list.any { it.incident.status == IncidentStatus.ACTIVE }) SafetyRow(actions.onSafety)
            if (nothingNearby) {
                Column(Modifier.padding(horizontal = SigapDimens.space4), verticalArrangement = Arrangement.spacedBy(SigapDimens.space1)) {
                    EmptyState(
                        title = stringResource(R.string.home_empty_title),
                        layout = EmptyStateLayout.Inline,
                        icon = "radar",
                        body = stringResource(R.string.home_empty_body),
                    )
                    // Membungkus ke baris berikut pada skala font besar.
                    FlowRow(Modifier.offset(x = -SigapDimens.space3)) {
                        Button(stringResource(R.string.home_empty_expand), onClick = onExpand, variant = ButtonVariant.Text, icon = "zoom_out_map")
                        Button(stringResource(R.string.home_empty_areas), onClick = actions.onWatchAreas, variant = ButtonVariant.Text, icon = "radar")
                    }
                }
            } else {
                IncidentList(list, offline, state.now, actions.onOpenIncident, Modifier.weight(1f))
            }
        }
    }
}

/**
 * "Ada kejadian di areamu · Kabari keluarga" (home-screen.jsx): padding 8 4 8 12, radius 12, `paper-2`. Pada skala
 * font besar tombol turun ke bawah teks ([AdaptiveRow]) agar kata tidak patah.
 */
@Composable
private fun SafetyRow(onSafety: () -> Unit) {
    AdaptiveRow(
        content = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
                Icon("volunteer_activism", size = SigapLayout.icon18, tint = SigapTheme.colors.navy800)
                Text(stringResource(R.string.home_safety_note), style = SigapTheme.typography.bodyS, color = SigapTheme.colors.ink2)
            }
        },
        trailing = { Button(stringResource(R.string.home_safety_action), onClick = onSafety, variant = ButtonVariant.Text) },
        modifier = Modifier
            .padding(start = SigapDimens.space4, end = SigapDimens.space4, bottom = SigapLayout.gap6)
            .fillMaxWidth()
            .clip(SigapShapes.md)
            .background(SigapTheme.colors.paper2)
            .padding(start = SigapDimens.space3, top = SigapDimens.space2, bottom = SigapDimens.space2, end = SigapDimens.space1),
    )
}

/** Baris skeleton daftar (states.jsx loading): lingkaran 40, garis 14 (72/58/66%), 10 (42%), chip 84×20. */
@Composable
private fun SkeletonRow(i: Int) {
    val widths = listOf(0.72f, 0.58f, 0.66f)
    Column {
        if (i > 0) Box(Modifier.fillMaxWidth().height(SigapLayout.hairline).background(SigapTheme.colors.line))
        Row(
            Modifier.padding(horizontal = SigapDimens.space4, vertical = SigapDimens.space3),
            horizontalArrangement = Arrangement.spacedBy(SigapDimens.space3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Skeleton(height = SigapDimens.space10, circle = true)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SigapLayout.gap6)) {
                Box(Modifier.fillMaxWidth(widths[i])) { Skeleton(height = SigapLayout.skeletonLine) }
                Box(Modifier.fillMaxWidth(0.42f)) { Skeleton(height = SigapLayout.skeletonLineSm) }
                Skeleton(width = SigapLayout.skeletonChipW, height = SigapLayout.skeletonChipH, radius = SigapLayout.skeletonChipH)
            }
        }
    }
}

/** Daftar kejadian di sheet (home-screen.jsx): pemisah inset 68; judul offline memuat jarak, arah, dan umur. */
@Composable
private fun IncidentList(list: List<IncidentItem>, offline: Boolean, now: Instant, onOpen: (String) -> Unit, modifier: Modifier) {
    val sep = stringResource(DsR.string.sigap_meta_separator)
    LazyColumn(modifier.fillMaxWidth()) {
        itemsIndexed(list, key = { _, it -> it.incident.id }) { n, item ->
            val i = item.incident
            val cat = categoryLabel(i.canonicalCategory)
            val dist = item.distanceM?.let(SigapFormat::distance)
            if (n > 0) Box(Modifier.padding(start = SigapLayout.sheetDividerInset).fillMaxWidth().height(SigapLayout.hairline).background(SigapTheme.colors.line))
            val where = listOfNotNull(dist, item.bearingDeg?.let(SigapFormat::direction)).joinToString(" ").ifEmpty { null }
            IncidentCard(
                category = i.canonicalCategory.key,
                status = i.status.key,
                statusMeta = statusMeta(i, now),
                title = if (offline) listOfNotNull(cat, where, SigapFormat.ageShort(i.lastReportAt, now)).joinToString(sep) else cat + sep + i.street,
                subtitle = if (offline) "${i.street}, ${i.areaShort}" else listOfNotNull(i.areaShort, dist).joinToString(sep),
                reports = if (offline) null else i.reportCount,
                official = if (offline) null else i.primaryAgency,
                onClick = { onOpen(i.id) },
            )
        }
    }
}

// ---------------- Feed (feed.jsx) ----------------

@Composable
private fun FeedContent(state: HomeUiState, onModeChange: (HomeMode) -> Unit, actions: HomeActions, onToast: (String) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(setOf<Category>()) }
    var byReports by rememberSaveable { mutableStateOf(false) }
    val list = state.incidents
        .filter { it.incident.status != IncidentStatus.RESOLVED && (it.distanceM ?: 0.0) <= LIST_RADIUS_M }
        .filter { selected.isEmpty() || it.incident.canonicalCategory in selected }
        .let { l -> if (byReports) l.sortedByDescending { it.incident.reportCount } else l }
    val now = state.now
    val sortedNearest = stringResource(R.string.feed_sorted_nearest)
    val sortedMost = stringResource(R.string.feed_sorted_most)
    Column(Modifier.fillMaxSize().background(SigapTheme.colors.paper)) {
        Column(Modifier.statusBarsPadding()) {
            SearchBar(onSearch = actions.onSearch, onBell = actions.onBell, unread = state.unread, floating = false)
            HomeToggle(HomeMode.Feed, onChange = onModeChange, floating = false)
            CategoryChipsRow(selected, { c -> selected = if (c in selected) selected - c else selected + c }, onMap = false)
        }
        Box(Modifier.weight(1f)) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = SigapDimens.space3, end = SigapDimens.space3, top = SigapDimens.space1, bottom = SigapDimens.space6),
                verticalArrangement = Arrangement.spacedBy(SigapDimens.space3),
            ) {
                item {
                    Row(Modifier.padding(start = SigapDimens.space1), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SigapDimens.space1)) {
                        Text(stringResource(R.string.feed_count, list.size), Modifier.weight(1f), style = SigapTheme.typography.bodyS, color = SigapTheme.colors.ink3)
                        Button(
                            stringResource(if (byReports) R.string.feed_sort_most else R.string.feed_sort_nearest),
                            onClick = { byReports = !byReports; onToast(if (byReports) sortedMost else sortedNearest) },
                            variant = ButtonVariant.Text,
                            icon = "swap_vert",
                        )
                    }
                }
                itemsIndexed(list, key = { _, it -> it.incident.id }) { _, item ->
                    val i = item.incident
                    val near = item.distanceM?.let { it <= CORROBORATION_RADIUS_M } == true
                    IncidentFeedCard(
                        category = i.canonicalCategory.key,
                        title = i.title,
                        status = i.status.key,
                        statusMeta = statusMeta(i, now),
                        area = i.areaShort,
                        distance = item.distanceM?.let(SigapFormat::distance),
                        age = SigapFormat.ageShort(i.lastReportAt, now),
                        reports = i.reportCount,
                        confirmations = i.corroborationCount,
                        comments = i.commentCount,
                        official = i.primaryAgency,
                        summary = i.aiSummary?.summary,
                        summaryUpdated = i.aiSummary?.let { stringResource(R.string.feed_summary_updated, SigapFormat.ageLong(it.generatedAt, now)) },
                        media = i.mediaPreview.map { it.toFeedMedia() },
                        inconsistent = i.inconsistency != null,
                        confirmed = item.corroborated,
                        confirmEnabled = state.online && near,
                        showComments = state.commentsEnabled,
                        onOpen = { actions.onOpenIncident(i.id) },
                        onConfirm = { actions.onSetCorroborated(i.id, !item.corroborated) },
                        onComment = { actions.onOpenComments(i.id) },
                    )
                }
                item {
                    InfoNote(
                        "view_agenda",
                        stringResource(R.string.feed_footer),
                        tone = InfoNoteTone.Paper2,
                        contentPadding = PaddingValues(horizontal = SigapLayout.notePadding, vertical = SigapDimens.space3),
                    )
                }
            }
            Box(Modifier.align(Alignment.BottomEnd).zIndex(8f).padding(end = SigapDimens.space4, bottom = SigapLayout.fabBottomOverNav - SigapLayout.bottomNavHeight)) {
                Fab(onClick = actions.onReport)
            }
        }
        Box(Modifier.fillMaxWidth().background(SigapTheme.colors.white).navigationBarsPadding()) {
            BottomNav(active = "home", onChange = actions.onTab)
        }
    }
}
