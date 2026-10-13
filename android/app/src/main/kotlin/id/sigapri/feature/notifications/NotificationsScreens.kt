package id.sigapri.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.zIndex
import id.sigapri.R
import id.sigapri.core.data.remote.WatchAreaRules
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.AppNotification
import id.sigapri.core.model.NotificationSettings
import id.sigapri.designsystem.component.alerts.NotificationItem
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.component.feedback.EmptyState
import id.sigapri.designsystem.component.feedback.EmptyStateVariant
import id.sigapri.designsystem.component.feedback.Snackbar
import id.sigapri.designsystem.component.forms.Slider
import id.sigapri.designsystem.component.forms.SliderMark
import id.sigapri.designsystem.component.forms.Switch
import id.sigapri.designsystem.component.forms.TextField
import id.sigapri.designsystem.component.navigation.TopAppBar
import id.sigapri.designsystem.component.navigation.TopAppBarAction
import id.sigapri.designsystem.component.screen.AdaptiveRow
import id.sigapri.designsystem.component.screen.InfoNote
import id.sigapri.designsystem.component.screen.SettingsDivider
import id.sigapri.designsystem.component.screen.SettingsGroup
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.feature.watch.formatRadius
import id.sigapri.ui.key
import java.time.Instant
import java.time.LocalDate
import id.sigapri.designsystem.R as DsR

data class NotificationsUiState(
    val now: Instant,
    val items: List<AppNotification> = emptyList(),
    val settings: NotificationSettings? = null,
    val loading: Boolean = true,
    val failed: Boolean = false,
)

class NotificationsActions(
    val onBack: () -> Unit = {},
    val onOpen: (AppNotification) -> Unit = {},
    val onMarkAllRead: () -> Unit = {},
    val onSettings: () -> Unit = {},
    val onAreas: () -> Unit = {},
    val onRetry: () -> Unit = {},
)

/** Daftar notifikasi (notifications.jsx `NotificationsScreen`) dikelompokkan per hari; kosong → `NotificationsEmpty`. */
@Composable
fun NotificationsScreen(state: NotificationsUiState, actions: NotificationsActions, modifier: Modifier = Modifier, message: String? = null) {
    val c = SigapTheme.colors
    Box(modifier.fillMaxSize().background(c.paper)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            val settings = TopAppBarAction("settings", stringResource(R.string.notifs_settings), actions.onSettings)
            TopAppBar(
                stringResource(DsR.string.sigap_notifications),
                onBack = actions.onBack,
                actions = if (state.items.isEmpty()) listOf(settings) else listOf(TopAppBarAction("done_all", stringResource(R.string.notifs_mark_all), actions.onMarkAllRead), settings),
            )
            when {
                state.loading && state.items.isEmpty() -> Unit
                state.failed && state.items.isEmpty() -> EmptyState(
                    title = stringResource(R.string.notifs_error_title),
                    modifier = Modifier.weight(1f).padding(top = SigapDimens.space10),
                    variant = EmptyStateVariant.Error,
                    primaryLabel = stringResource(DsR.string.sigap_retry),
                    onPrimary = actions.onRetry,
                )
                state.items.isEmpty() -> NotificationsEmpty(state.settings, actions.onAreas, Modifier.weight(1f))
                else -> NotificationList(state, actions, Modifier.weight(1f))
            }
        }
        message?.let {
            Snackbar(it, Modifier.align(Alignment.BottomCenter).zIndex(12f).navigationBarsPadding().padding(SigapDimens.space3))
        }
    }
}

@Composable
private fun NotificationList(state: NotificationsUiState, actions: NotificationsActions, modifier: Modifier) {
    val c = SigapTheme.colors
    val today = state.now.atZone(SigapFormat.WIB).toLocalDate()
    val groups = state.items.sortedByDescending { it.createdAt }.groupBy { it.createdAt.atZone(SigapFormat.WIB).toLocalDate() }
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = SigapDimens.space6)) {
        Row(
            Modifier
                .padding(horizontal = SigapDimens.space4)
                .fillMaxWidth()
                .background(c.paper2, SigapShapes.md)
                .padding(start = SigapDimens.space3, end = SigapLayout.gap2, top = SigapLayout.gap2, bottom = SigapLayout.gap2),
            horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap10),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon("radar", size = SigapLayout.icon18, tint = c.navy800)
            Text(stringResource(R.string.notifs_banner), Modifier.weight(1f), style = SigapTheme.typography.bodyS, color = c.ink2)
            Button(stringResource(R.string.notifs_banner_action), onClick = actions.onAreas, variant = ButtonVariant.Text)
        }
        groups.forEach { (day, list) ->
            Text(
                groupTitle(day, today),
                Modifier.padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space5, bottom = SigapDimens.space2).semantics { heading() },
                style = SigapTheme.typography.titleS,
                color = c.ink2,
            )
            val line = c.line
            Column(
                Modifier.fillMaxWidth().drawBehind {
                    drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), SigapLayout.hairline.toPx())
                    drawLine(line, Offset(0f, size.height), Offset(size.width, size.height), SigapLayout.hairline.toPx())
                },
            ) {
                list.forEachIndexed { i, n ->
                    if (i > 0) SettingsDivider(start = SigapLayout.sheetDividerInset)
                    NotificationItem(
                        title = n.title,
                        category = n.category?.key,
                        status = n.status?.key ?: id.sigapri.designsystem.model.StatusKey.Active,
                        icon = n.icon ?: "notifications",
                        body = n.body,
                        time = SigapFormat.dayClock(n.createdAt, state.now),
                        context = n.context,
                        agency = n.agency,
                        unread = !n.read,
                        onClick = { actions.onOpen(n) },
                    )
                }
            }
        }
    }
}

@Composable
private fun groupTitle(day: LocalDate, today: LocalDate): String = when (day) {
    today -> stringResource(R.string.notifs_today)
    today.minusDays(1) -> stringResource(R.string.notifs_yesterday)
    else -> SigapFormat.day(day.atStartOfDay(SigapFormat.WIB).toInstant())
}

/** Notifikasi kosong (empty-states.jsx `NotificationsEmpty`). */
@Composable
private fun NotificationsEmpty(settings: NotificationSettings?, onAreas: () -> Unit, modifier: Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = SigapDimens.space4, end = SigapDimens.space4, bottom = SigapLayout.searchRecentRow),
        verticalArrangement = Arrangement.spacedBy(SigapDimens.space4, Alignment.CenterVertically),
    ) {
        EmptyState(
            title = stringResource(R.string.notifs_empty_title),
            icon = "notifications_off",
            body = stringResource(R.string.notifs_empty_body),
            primaryLabel = stringResource(R.string.notifs_empty_action),
            onPrimary = onAreas,
        )
        if (settings?.quietEnabled == true) {
            InfoNote(
                "bedtime",
                stringResource(R.string.notifs_empty_quiet, settings.quietFrom.replace(':', '.'), settings.quietTo.replace(':', '.')),
                contentPadding = PaddingValues(horizontal = SigapLayout.notePadding, vertical = SigapDimens.space3),
            )
        }
    }
}

// ---------------------------------------------------------------- Pengaturan notifikasi (settings.jsx)

/** Jenis notifikasi (data-4.js `notifSettings.types`): kunci server → label & deskripsi. */
val NOTIFICATION_TYPES = listOf(
    Triple("area", R.string.notif_type_area, R.string.notif_type_area_desc),
    Triple("official", R.string.notif_type_official, R.string.notif_type_official_desc),
    Triple("following", R.string.notif_type_following, R.string.notif_type_following_desc),
    Triple("mine", R.string.notif_type_mine, R.string.notif_type_mine_desc),
    Triple("ask", R.string.notif_type_ask, R.string.notif_type_ask_desc),
)

class NotifSettingsActions(
    val onBack: () -> Unit = {},
    val onType: (String, Boolean) -> Unit = { _, _ -> },
    val onQuiet: (Boolean) -> Unit = {},
    val onQuietFrom: (String) -> Unit = {},
    val onQuietTo: (String) -> Unit = {},
    val onRadius: (Int) -> Unit = {},
    val onAreas: () -> Unit = {},
)

/** Jam "HH.MM" (24 jam, titik) dari nilai server "HH:MM". */
fun displayTime(v: String): String = v.replace(':', '.')

/** Valid "HH.MM" → "HH:MM" untuk disimpan; null bila belum lengkap/salah. */
fun parseTime(v: String): String? = Regex("""^([01]\d|2[0-3])[.:]([0-5]\d)$""").matchEntire(v.trim())?.let { "${it.groupValues[1]}:${it.groupValues[2]}" }

@Composable
fun NotifSettingsScreen(
    settings: NotificationSettings,
    actions: NotifSettingsActions,
    modifier: Modifier = Modifier,
    quietFromText: String = displayTime(settings.quietFrom),
    quietToText: String = displayTime(settings.quietTo),
    message: String? = null,
) {
    val c = SigapTheme.colors
    Box(modifier.fillMaxSize().background(c.paper)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            TopAppBar(stringResource(R.string.notifs_settings), onBack = actions.onBack)
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space1, bottom = SigapDimens.space6),
                verticalArrangement = Arrangement.spacedBy(SigapDimens.space5),
            ) {
                SettingsGroup(stringResource(R.string.notif_types_title), note = stringResource(R.string.notif_types_note)) {
                    NOTIFICATION_TYPES.forEachIndexed { i, (key, label, desc) ->
                        if (i > 0) SettingsDivider()
                        Switch(
                            checked = settings.types[key] ?: false,
                            onCheckedChange = { actions.onType(key, it) },
                            label = stringResource(label),
                            description = stringResource(desc),
                        )
                    }
                }
                SettingsGroup(stringResource(R.string.notif_quiet_title), note = stringResource(R.string.notif_quiet_note)) {
                    Switch(settings.quietEnabled, actions.onQuiet, label = stringResource(R.string.notif_quiet_switch), description = stringResource(R.string.notif_quiet_desc))
                    if (settings.quietEnabled) {
                        SettingsDivider()
                        Row(Modifier.padding(vertical = SigapLayout.notePadding), horizontalArrangement = Arrangement.spacedBy(SigapDimens.space3)) {
                            TextField(
                                quietFromText,
                                actions.onQuietFrom,
                                Modifier.weight(1f),
                                label = stringResource(R.string.notif_quiet_from),
                                leadingIcon = "bedtime",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            )
                            TextField(
                                quietToText,
                                actions.onQuietTo,
                                Modifier.weight(1f),
                                label = stringResource(R.string.notif_quiet_to),
                                leadingIcon = "wb_twilight",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            )
                        }
                    }
                }
                SettingsGroup(stringResource(R.string.notif_distance_title), note = stringResource(R.string.notif_distance_note)) {
                    Slider(
                        value = settings.notifyRadiusM.toFloat(),
                        onValueChange = { actions.onRadius(it.toInt()) },
                        modifier = Modifier.padding(vertical = SigapLayout.notePadding),
                        label = stringResource(R.string.notif_distance_label),
                        min = WatchAreaRules.MIN_RADIUS_M.toFloat(),
                        max = WatchAreaRules.MAX_RADIUS_M.toFloat(),
                        step = WatchAreaRules.STEP_M.toFloat(),
                        marks = listOf(500f, 1000f, 2000f, 3000f).map { SliderMark(it, formatRadius(it.toInt())) },
                        format = { formatRadius(it.toInt()) },
                    )
                }
                // Tombol turun ke bawah catatan bila tidak muat tanpa mematahkan kata (skala font besar).
                AdaptiveRow(
                    content = {
                        Row(horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap10), verticalAlignment = Alignment.CenterVertically) {
                            Icon("radar", size = SigapLayout.icon18, tint = c.navy800)
                            Text(stringResource(R.string.notif_areas_note), Modifier.weight(1f), style = SigapTheme.typography.bodyS, color = c.ink2)
                        }
                    },
                    trailing = { Button(stringResource(R.string.notif_areas_action), onClick = actions.onAreas, variant = ButtonVariant.Text) },
                    modifier = Modifier.fillMaxWidth().background(c.paper2, SigapShapes.md).padding(start = SigapDimens.space3, end = SigapDimens.space1, top = SigapLayout.gap10, bottom = SigapLayout.gap10),
                    gap = SigapLayout.gap10,
                )
            }
        }
        message?.let { Snackbar(it, Modifier.align(Alignment.BottomCenter).zIndex(12f).navigationBarsPadding().padding(SigapDimens.space3)) }
    }
}
