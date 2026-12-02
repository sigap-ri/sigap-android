package id.sigapri.feature.notifications

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.sigapri.platform.rememberNotificationPermission
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/** Tujuan saat notifikasi di daftar diketuk (notifications.jsx `NOTIF_ROUTES`). */
sealed interface NotificationTarget {
    data class Incident(val id: String) : NotificationTarget
    data class StillHappening(val incidentId: String, val reporter: Boolean = false) : NotificationTarget
}

@Composable
fun NotificationsRoute(
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onAreas: () -> Unit,
    onIncident: (String) -> Unit,
    onStillHappening: (incidentId: String, reporter: Boolean) -> Unit,
    vm: NotificationsViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var seq by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(vm) { vm.messages.collect { message = it.format(resources); seq++ } }
    LaunchedEffect(vm) {
        vm.open.collect { t ->
            when (t) {
                is NotificationTarget.Incident -> onIncident(t.id)
                is NotificationTarget.StillHappening -> onStillHappening(t.incidentId, t.reporter)
            }
        }
    }
    LaunchedEffect(seq) { if (message != null) { delay(TOAST); message = null } }
    NotificationsScreen(
        state = state,
        actions = NotificationsActions(
            onBack = onBack,
            onOpen = { vm.open(it) },
            onMarkAllRead = { vm.markAllRead() },
            onSettings = onSettings,
            onAreas = onAreas,
            onRetry = { vm.refresh() },
        ),
        message = message,
    )
}

@Composable
fun NotifSettingsRoute(onBack: () -> Unit, onAreas: () -> Unit, vm: NotifSettingsViewModel = hiltViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(vm) { vm.messages.collect { message = it.format(resources); delay(TOAST); message = null } }
    var pendingType by rememberSaveable { mutableStateOf<String?>(null) }
    val askPermission = rememberNotificationPermission { pendingType?.let { vm.setType(it, true) }; pendingType = null }
    val s = settings ?: return
    NotifSettingsScreen(
        settings = s,
        actions = NotifSettingsActions(
            onBack = onBack,
            onType = { key, on ->
                // Menyalakan jenis notifikasi = saat yang tepat meminta izin notifikasi Android 13+.
                if (on) { pendingType = key; askPermission() } else vm.setType(key, false)
            },
            onQuiet = vm::setQuiet,
            onQuietFrom = vm::updateQuietFrom,
            onQuietTo = vm::updateQuietTo,
            onRadius = vm::setRadius,
            onAreas = onAreas,
        ),
        quietFromText = vm.quietFrom,
        quietToText = vm.quietTo,
        message = message,
    )
}

private val TOAST = 3_200.milliseconds
