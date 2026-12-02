package id.sigapri.feature.notifications

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.model.NotificationSettings
import id.sigapri.ui.UiMessage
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
