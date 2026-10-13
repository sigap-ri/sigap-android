@file:OptIn(ExperimentalMaterial3Api::class)

package id.sigapri.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.Category
import id.sigapri.core.model.Incident
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.component.feedback.EmptyState
import id.sigapri.designsystem.component.incident.CategoryChip
import id.sigapri.designsystem.component.incident.CategoryGlyph
import id.sigapri.designsystem.component.incident.StatusChip
import id.sigapri.designsystem.component.navigation.TopAppBar
import id.sigapri.designsystem.component.navigation.TopAppBarAction
import id.sigapri.designsystem.component.screen.InfoNote
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.ui.categoryLabel
import id.sigapri.ui.key
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import id.sigapri.designsystem.R as DsR

/** Urutan chip kategori Riwayat (history.jsx). */
private val HISTORY_CATEGORIES = listOf(Category.FIRE, Category.FLOOD, Category.ROAD, Category.LANDSLIDE, Category.OTHER)

/** Rentang tanggal filter (inklusif, zona WIB). */
data class DateRange(val from: LocalDate, val to: LocalDate)

data class HistoryUiState(
    val now: Instant,
    val incidents: List<Incident> = emptyList(),
    val loading: Boolean = true,
)

/** Riwayat kejadian selesai 90 hari (history.jsx): filter "Laporan saya", kategori, dan rentang tanggal. */
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onBack: () -> Unit,
    onOpen: (Incident) -> Unit,
    modifier: Modifier = Modifier,
    initialMine: Boolean = false,
) {
    val c = SigapTheme.colors
    var mine by rememberSaveable { mutableStateOf(initialMine) }
    var cats by rememberSaveable { mutableStateOf(setOf<Category>()) }
    var range by rememberSaveable(stateSaver = DateRangeSaver) { mutableStateOf(null) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val list = state.incidents.filter { i ->
        val day = (i.resolvedAt ?: i.lastActivityAt).atZone(SigapFormat.WIB).toLocalDate()
        (cats.isEmpty() || i.canonicalCategory in cats) && (!mine || i.viewerParticipated) &&
            (range == null || (!day.isBefore(range!!.from) && !day.isAfter(range!!.to)))
    }
    Column(modifier.fillMaxSize().background(c.paper).statusBarsPadding().navigationBarsPadding()) {
        TopAppBar(
            stringResource(R.string.history_title),
            onBack = onBack,
            actions = listOf(TopAppBarAction("calendar_month", stringResource(R.string.history_pick_range)) { picking = true }),
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = SigapDimens.space4, end = SigapDimens.space4, bottom = SigapDimens.space3),
            horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2),
        ) {
            range?.let { r ->
                CategoryChip(selected = true, onClick = { range = null }, label = rangeLabel(r), icon = "calendar_month")
            }
            CategoryChip(selected = mine, onClick = { mine = !mine }, label = stringResource(R.string.history_mine_filter), icon = "person")
            HISTORY_CATEGORIES.forEach { k ->
                CategoryChip(selected = k in cats, onClick = { cats = if (k in cats) cats - k else cats + k }, category = k.key)
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = SigapDimens.space4, end = SigapDimens.space4, bottom = SigapDimens.space6),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space3),
        ) {
            InfoNote("history", stringResource(R.string.history_note), contentPadding = PaddingValues(horizontal = SigapDimens.space3, vertical = SigapLayout.gap10))
            if (list.isNotEmpty()) {
                list.forEach { HistoryCard(it, state.now, onOpen) }
            } else if (!state.loading) {
                EmptyState(
                    title = stringResource(R.string.history_empty_title),
                    modifier = Modifier.padding(top = SigapDimens.space6),
                    icon = "filter_alt_off",
                    body = stringResource(R.string.history_empty_body),
                    primaryLabel = stringResource(R.string.history_clear),
                    onPrimary = { cats = emptySet(); mine = false; range = null },
                )
            }
        }
    }
    if (picking) RangeDialog(range, onDismiss = { picking = false }, onPick = { range = it; picking = false })
}

private val DateRangeSaver = androidx.compose.runtime.saveable.Saver<DateRange?, List<Long>>(
    save = { r -> r?.let { listOf(it.from.toEpochDay(), it.to.toEpochDay()) } ?: emptyList() },
    restore = { l -> if (l.size == 2) DateRange(LocalDate.ofEpochDay(l[0]), LocalDate.ofEpochDay(l[1])) else null },
)

/** "23 Sep – 26 Sep" (format tanggal history.jsx `period`). */
private fun rangeLabel(r: DateRange): String {
    fun d(x: LocalDate) = SigapFormat.day(x.atStartOfDay(SigapFormat.WIB).toInstant())
    return if (r.from == r.to) d(r.from) else "${d(r.from)} – ${d(r.to)}"
}

/** Pemilih rentang tanggal Material 3 (ikon "Pilih rentang tanggal" di history.jsx). */
@Composable
private fun RangeDialog(current: DateRange?, onDismiss: () -> Unit, onPick: (DateRange) -> Unit) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = current?.from?.atStartOfDay()?.toInstant(ZoneOffset.UTC)?.toEpochMilli(),
        initialSelectedEndDateMillis = current?.to?.atStartOfDay()?.toInstant(ZoneOffset.UTC)?.toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                stringResource(R.string.history_pick_range),
                onClick = {
                    val start = state.selectedStartDateMillis ?: return@Button
                    val end = state.selectedEndDateMillis ?: start
                    onPick(DateRange(Instant.ofEpochMilli(start).atZone(ZoneOffset.UTC).toLocalDate(), Instant.ofEpochMilli(end).atZone(ZoneOffset.UTC).toLocalDate()))
                },
                variant = ButtonVariant.Text,
                enabled = state.selectedStartDateMillis != null,
            )
        },
        dismissButton = { Button(stringResource(DsR.string.sigap_cancel), onClick = onDismiss, variant = ButtonVariant.Text) },
    ) { DateRangePicker(state = state, title = null, showModeToggle = false) }
}

/** "Kemarin, 19.20 – 22.05" / "20 Sep, 16.00 – 21 Sep, 08.30" (history.jsx `period`). */
fun historyPeriod(start: Instant, end: Instant, now: Instant): String {
    val sameDay = start.atZone(SigapFormat.WIB).toLocalDate() == end.atZone(SigapFormat.WIB).toLocalDate()
    return SigapFormat.dayClock(start, now) + " – " + if (sameDay) SigapFormat.clock(end) else SigapFormat.dayClock(end, now)
}

/** "2 jam 45 menit" / "45 menit". */
fun durationText(d: Duration): String {
    val h = d.toHours()
    val m = d.toMinutes() % 60
    return listOfNotNull(h.takeIf { it > 0 }?.let { "$it jam" }, m.takeIf { it > 0 || h == 0L }?.let { "$it menit" }).joinToString(" ")
}

@Composable
private fun HistoryCard(i: Incident, now: Instant, onOpen: (Incident) -> Unit) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    val end = i.resolvedAt ?: i.lastActivityAt
    val duration = durationText(Duration.between(i.startedAt, end))
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.white, SigapShapes.lg)
            .border(SigapLayout.hairline, c.line, SigapShapes.lg)
            .clickable(role = Role.Button) { onOpen(i) }
            .padding(SigapLayout.notePadding),
        horizontalArrangement = Arrangement.spacedBy(SigapDimens.space3),
    ) {
        CategoryGlyph(i.canonicalCategory.key, status = StatusKey.Resolved, size = SigapLayout.glyph36)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SigapDimens.space1)) {
            Text(categoryLabel(i.canonicalCategory) + stringResource(DsR.string.sigap_meta_separator) + i.street, style = t.titleS, color = c.ink1)
            Text(i.areaShort + stringResource(DsR.string.sigap_meta_separator) + historyPeriod(i.startedAt, end, now), style = t.bodyS, color = c.ink3)
            FlowRow(
                Modifier.padding(top = SigapLayout.gap2),
                horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2),
                verticalArrangement = Arrangement.spacedBy(SigapDimens.space1),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                StatusChip(status = StatusKey.Resolved)
                Text(stringResource(DsR.string.sigap_reports_count, i.reportCount), style = t.bodyS, color = c.ink3)
                if (i.viewerParticipated) {
                    Row(horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap2), verticalAlignment = Alignment.CenterVertically) {
                        Icon("person", size = SigapLayout.icon14, tint = c.navy800)
                        Text(stringResource(R.string.history_mine), style = t.labelM, color = c.navy800)
                    }
                }
            }
            Text(
                i.subtype?.let { stringResource(it.key.labelRes) + stringResource(DsR.string.sigap_meta_separator) + duration } ?: stringResource(R.string.history_duration, duration),
                Modifier.padding(top = SigapLayout.gap2),
                style = t.bodyS,
                color = c.ink2,
            )
            i.resolvedBy?.let { by ->
                Row(horizontalArrangement = Arrangement.spacedBy(SigapDimens.space1), verticalAlignment = Alignment.CenterVertically) {
                    Icon("account_balance", size = SigapLayout.icon14, filled = true, tint = c.navy800)
                    Text(stringResource(R.string.history_closed_by, by), style = t.bodyS, color = c.ink3)
                }
            }
        }
        Icon("chevron_right", size = SigapLayout.icon20, tint = c.ink3)
    }
}
