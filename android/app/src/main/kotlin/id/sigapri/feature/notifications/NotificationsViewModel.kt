package id.sigapri.feature.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.model.AppNotification
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.NotificationType
import id.sigapri.core.platform.SigapClock
import id.sigapri.ui.UiMessage
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
