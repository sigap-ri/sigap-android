package id.sigapri.feature.watch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.geo.Geo
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.model.WatchArea
import id.sigapri.core.model.WatchAreaKind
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

/** Area "Lokasi saat ini" diperbarui hanya saat aplikasi dibuka & bergeser lebih dari jarak ini. */
private const val CURRENT_REFRESH_M = 100.0

@HiltViewModel
class WatchAreasViewModel @Inject constructor(
    private val users: UserBackend,
    private val location: LocationProvider,
    private val clock: SigapClock,
) : ViewModel() {
    private val _state = MutableStateFlow(WatchAreasUiState(clock.now(), user = location.current.value?.point))
    val state: StateFlow<WatchAreasUiState> = _state.asStateFlow()
    private val _messages = Channel<UiMessage>(Channel.BUFFERED)
    val messages: Flow<UiMessage> = _messages.receiveAsFlow()

    /** Dipanggil setiap layar tampil (kembali dari ubah area) — satu kali muat, bukan polling. */
    fun refresh() = viewModelScope.launch {
        _state.update { it.copy(loading = true, failed = false, user = location.current.value?.point) }
        runCatching { users.watchAreas() }
            .onSuccess { list ->
                _state.update { it.copy(areas = list, loading = false, now = clock.now()) }
                updateCurrent(list)
            }
            .onFailure { _state.update { it.copy(loading = false, failed = true) } }
    }

    /** "Titik pusat hanya diperbarui saat kamu membuka aplikasi" (watch-areas.jsx) — tanpa pelacakan latar belakang. */
    private suspend fun updateCurrent(list: List<WatchArea>) {
        val user = location.current.value?.point ?: return
        val current = list.firstOrNull { it.kind == WatchAreaKind.CURRENT } ?: return
        if (Geo.distanceM(current.center, user) < CURRENT_REFRESH_M) return
        runCatching { users.saveWatchArea(current.copy(center = user)) }.onSuccess { saved ->
            _state.update { s -> s.copy(areas = s.areas.map { if (it.id == saved.id) saved else it }) }
        }
    }

    fun toggle(area: WatchArea, on: Boolean) = viewModelScope.launch {
        _state.update { s -> s.copy(areas = s.areas.map { if (it.id == area.id) it.copy(enabled = on) else it }) }
        runCatching { users.setWatchAreaEnabled(area.id, on) }
            .onSuccess { _messages.send(UiMessage(if (on) R.string.areas_toast_on else R.string.areas_toast_off, area.name)) }
            .onFailure {
                _state.update { s -> s.copy(areas = s.areas.map { if (it.id == area.id) it.copy(enabled = !on) else it }) }
                _messages.send(UiMessage(R.string.action_failed))
            }
    }
}
