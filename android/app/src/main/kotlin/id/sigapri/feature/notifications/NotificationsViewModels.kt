package id.sigapri.feature.notifications

import androidx.lifecycle.ViewModel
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
import java.time.Instant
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

data class NotificationsUiState(
    val now: Instant,
    val items: List<AppNotification> = emptyList(),
    val settings: NotificationSettings? = null,
    val loading: Boolean = true,
    val failed: Boolean = false,
)

/** Jenis notifikasi (data-4.js `notifSettings.types`): kunci server → label & deskripsi. */
val NOTIFICATION_TYPES = listOf(
    Triple("area", R.string.notif_type_area, R.string.notif_type_area_desc),
    Triple("official", R.string.notif_type_official, R.string.notif_type_official_desc),
    Triple("following", R.string.notif_type_following, R.string.notif_type_following_desc),
    Triple("mine", R.string.notif_type_mine, R.string.notif_type_mine_desc),
    Triple("ask", R.string.notif_type_ask, R.string.notif_type_ask_desc),
)

/** Jam "HH.MM" (24 jam, titik) dari nilai server "HH:MM". */
fun displayTime(v: String): String = v.replace(':', '.')

/** Valid "HH.MM" → "HH:MM" untuk disimpan; null bila belum lengkap/salah. */
fun parseTime(v: String): String? = Regex("""^([01]\d|2[0-3])[.:]([0-5]\d)$""").matchEntire(v.trim())?.let { "${it.groupValues[1]}:${it.groupValues[2]}" }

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
    private val _quietFrom = MutableStateFlow("")
    private val _quietTo = MutableStateFlow("")
    val quietFromFlow: StateFlow<String> = _quietFrom.asStateFlow()
    val quietToFlow: StateFlow<String> = _quietTo.asStateFlow()
    val quietFrom: String get() = _quietFrom.value
    val quietTo: String get() = _quietTo.value
    private val _messages = Channel<UiMessage>(Channel.BUFFERED)
    val messages: Flow<UiMessage> = _messages.receiveAsFlow()
    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            runCatching { users.notificationSettings() }.onSuccess {
                _settings.value = it
                _quietFrom.value = displayTime(it.quietFrom)
                _quietTo.value = displayTime(it.quietTo)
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
        _quietFrom.value = v
        parseTime(v)?.let { t -> change { it.copy(quietFrom = t) } }
    }

    fun updateQuietTo(v: String) {
        _quietTo.value = v
        parseTime(v)?.let { t -> change { it.copy(quietTo = t) } }
    }

    private companion object { val SAVE_DEBOUNCE = 600.milliseconds }
}

