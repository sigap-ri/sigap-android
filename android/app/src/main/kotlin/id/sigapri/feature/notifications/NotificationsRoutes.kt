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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.model.AppNotification
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.NotificationSettings
import id.sigapri.core.model.NotificationType
import id.sigapri.core.platform.SigapClock
import id.sigapri.feature.home.UiMessage
import id.sigapri.platform.rememberNotificationPermission
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Tujuan saat notifikasi di daftar diketuk (notifications.jsx `NOTIF_ROUTES`). */
sealed interface NotificationTarget {
    data class Incident(val id: String) : NotificationTarget
    data class StillHappening(val incidentId: String, val reporter: Boolean = false) : NotificationTarget
}

@HiltViewModel
class NotificationsViewModel @Inject constructor(private val users: UserBackend, private val clock: SigapClock) : ViewModel() {
    private val _state = MutableStateFlow(NotificationsUiState(clock.now()))
    val state: StateFlow<NotificationsUiState> = _state.asStateFlow()
    private val _messages = Channel<UiMessage>(Channel.BUFFERED)
    val messages: Flow<UiMessage> = _messages.receiveAsFlow()
    private val _open = Channel<NotificationTarget>(Channel.BUFFERED)
    val open: Flow<NotificationTarget> = _open.receiveAsFlow()

    init { refresh() }

    fun refresh() = viewModelScope.launch {
        _state.update { it.copy(loading = true, failed = false) }
        val items = runCatching { users.notifications() }
        val settings = runCatching { users.notificationSettings() }.getOrNull()
        _state.update {
            it.copy(now = clock.now(), items = items.getOrDefault(it.items), settings = settings ?: it.settings, loading = false, failed = items.isFailure)
        }
    }

    fun markAllRead() = viewModelScope.launch {
        val unread = _state.value.items.filterNot { it.read }.map { it.id }
        if (unread.isEmpty()) return@launch
        _state.update { s -> s.copy(items = s.items.map { it.copy(read = true) }) }
        runCatching { users.markNotificationsRead(unread) }
    }

    /**
     * Ketuk notifikasi: tandai dibaca lalu buka kejadiannya. Kejadian selesai → snackbar "Kejadian ini sudah selesai…";
     * pertanyaan "Masih terjadi?" → sheet di Beranda (api-gaps G21).
     */
    fun open(n: AppNotification) = viewModelScope.launch {
        if (!n.read) {
            _state.update { s -> s.copy(items = s.items.map { if (it.id == n.id) it.copy(read = true) else it }) }
            runCatching { users.markNotificationsRead(listOf(n.id)) }
        }
        val id = n.incidentId ?: return@launch
        when {
            n.status == IncidentStatus.RESOLVED -> _messages.send(UiMessage(R.string.notifs_resolved))
            n.type == NotificationType.STILL_HAPPENING_ASK -> _open.send(NotificationTarget.StillHappening(id))
            n.type == NotificationType.MY_REPORT_STILL_HAPPENING -> _open.send(NotificationTarget.StillHappening(id, reporter = true))
            else -> _open.send(NotificationTarget.Incident(id))
        }
    }
}

@HiltViewModel
class NotifSettingsViewModel @Inject constructor(private val users: UserBackend) : ViewModel() {
    private val _settings = MutableStateFlow<NotificationSettings?>(null)
    val settings: StateFlow<NotificationSettings?> = _settings.asStateFlow()
    var quietFrom by mutableStateOf("")
        private set
    var quietTo by mutableStateOf("")
        private set
    private val _messages = Channel<UiMessage>(Channel.BUFFERED)
    val messages: Flow<UiMessage> = _messages.receiveAsFlow()
    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            runCatching { users.notificationSettings() }.onSuccess {
                _settings.value = it
                quietFrom = displayTime(it.quietFrom)
                quietTo = displayTime(it.quietTo)
            }.onFailure { _messages.send(UiMessage(R.string.action_failed)) }
        }
    }

    /** Ubah lalu simpan (ditunda sebentar agar geser slider tidak mengirim berkali-kali). */
    private fun change(update: (NotificationSettings) -> NotificationSettings) {
        val next = _settings.value?.let(update) ?: return
        _settings.value = next
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(SAVE_DEBOUNCE)
            runCatching { users.saveNotificationSettings(next) }.onFailure { _messages.send(UiMessage(R.string.action_failed)) }
        }
    }

    fun setType(key: String, on: Boolean) = change { it.copy(types = it.types + (key to on)) }
    fun setQuiet(on: Boolean) = change { it.copy(quietEnabled = on) }
    fun setRadius(m: Int) = change { it.copy(notifyRadiusM = m) }

    fun updateQuietFrom(v: String) {
        quietFrom = v
        parseTime(v)?.let { t -> change { it.copy(quietFrom = t) } }
    }

    fun updateQuietTo(v: String) {
        quietTo = v
        parseTime(v)?.let { t -> change { it.copy(quietTo = t) } }
    }

    private companion object { val SAVE_DEBOUNCE = 600.milliseconds }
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
