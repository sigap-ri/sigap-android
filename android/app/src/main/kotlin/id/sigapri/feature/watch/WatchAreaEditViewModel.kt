package id.sigapri.feature.watch

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.data.remote.WatchAreaRules
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.WatchArea
import id.sigapri.core.model.WatchAreaKind
import id.sigapri.core.platform.IdGenerator
import id.sigapri.navigation.WatchAreaEditRoute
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
class WatchAreaEditViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val users: UserBackend,
    location: LocationProvider,
    private val ids: IdGenerator,
) : ViewModel() {
    private val areaId: String? = savedState.toRoute<WatchAreaEditRoute>().id
    private val start = location.current.value?.point ?: LocationProvider.DEFAULT_CENTER

    private val _draft = MutableStateFlow<AreaDraft?>(null)
    val draft: StateFlow<AreaDraft?> = _draft.asStateFlow()
    private val _others = MutableStateFlow<List<WatchArea>>(emptyList())
    val others: StateFlow<List<WatchArea>> = _others.asStateFlow()
    var saving by mutableStateOf(false)
        private set
    private val _done = Channel<UiMessage>(Channel.BUFFERED)
    /** Selesai (disimpan / dihapus): pesan untuk snackbar daftar. */
    val done: Flow<UiMessage> = _done.receiveAsFlow()
    private val _messages = Channel<UiMessage>(Channel.BUFFERED)
    val messages: Flow<UiMessage> = _messages.receiveAsFlow()

    init {
        viewModelScope.launch {
            val list = runCatching { users.watchAreas() }.getOrDefault(emptyList())
            _others.value = list
            _draft.value = list.firstOrNull { it.id == areaId }?.let { AreaDraft(it, isNew = false) }
                ?: AreaDraft(
                    WatchArea(id = ids.newId(), kind = WatchAreaKind.OTHER, name = "", address = "", center = start, radiusM = WatchAreaRules.DEFAULT_RADIUS_M),
                    isNew = true,
                )
        }
    }

    private fun edit(change: (WatchArea) -> WatchArea) = _draft.update { d -> d?.copy(area = change(d.area)) }
    fun setName(v: String) = edit { it.copy(name = v) }
    fun setAddress(v: String) = edit { it.copy(address = v) }
    fun setRadius(m: Int) = edit { it.copy(radiusM = m.coerceIn(WatchAreaRules.MIN_RADIUS_M, WatchAreaRules.MAX_RADIUS_M)) }
    fun pick(p: GeoPoint) = edit { if (it.kind == WatchAreaKind.CURRENT) it else it.copy(center = p) }

    fun save() {
        val d = _draft.value ?: return
        if (saving || d.area.name.isBlank()) return
        saving = true
        viewModelScope.launch {
            runCatching { users.saveWatchArea(d.area) }
                .onSuccess { _done.send(UiMessage(R.string.areas_toast_saved, d.area.name.trim(), SigapFormat.radius(d.area.radiusM))) }
                .onFailure { _messages.send(UiMessage(R.string.action_failed)) }
            saving = false
        }
    }

    fun delete() {
        val d = _draft.value ?: return
        viewModelScope.launch {
            runCatching { users.deleteWatchArea(d.area.id) }
                .onSuccess { _done.send(UiMessage(R.string.areas_toast_deleted, d.area.name)) }
                .onFailure { _messages.send(UiMessage(R.string.action_failed)) }
        }
    }
}
