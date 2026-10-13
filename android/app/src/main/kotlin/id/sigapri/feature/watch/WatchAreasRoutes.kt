package id.sigapri.feature.watch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.geo.Geo
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.data.remote.WatchAreaRules
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.WatchArea
import id.sigapri.core.model.WatchAreaKind
import id.sigapri.core.platform.IdGenerator
import id.sigapri.core.platform.SigapClock
import id.sigapri.feature.home.HomeViewModel
import id.sigapri.feature.home.UiMessage
import id.sigapri.navigation.WatchAreaEditRoute
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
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

@HiltViewModel
class WatchAreaEditViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val users: UserBackend,
    location: LocationProvider,
    private val ids: IdGenerator,
) : ViewModel() {
    private val areaId: String? = savedState.toRoute<WatchAreaEditRoute>().id
    private val start = location.current.value?.point ?: HomeViewModel.DEFAULT_CENTER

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
                .onSuccess { _done.send(UiMessage(R.string.areas_toast_saved, d.area.name.trim(), formatRadius(d.area.radiusM))) }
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

@Composable
fun WatchAreasRoute(onTab: (String) -> Unit, onAdd: () -> Unit, onEdit: (String) -> Unit, incomingMessage: String?, onMessageShown: () -> Unit, vm: WatchAreasViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var seq by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { vm.refresh() }
    LaunchedEffect(vm) { vm.messages.collect { message = it.format(resources); seq++ } }
    LaunchedEffect(incomingMessage) {
        if (incomingMessage != null) {
            message = incomingMessage
            seq++
            onMessageShown()
        }
    }
    LaunchedEffect(seq) { if (message != null) { delay(TOAST); message = null } }
    WatchAreasScreen(
        state = state,
        actions = WatchAreasActions(onTab = onTab, onAdd = onAdd, onEdit = onEdit, onToggle = vm::toggle, onRetry = { vm.refresh() }),
        message = message,
    )
}

@Composable
fun WatchAreaEditRouteScreen(onClose: () -> Unit, onDone: (String) -> Unit, vm: WatchAreaEditViewModel = hiltViewModel()) {
    val draft by vm.draft.collectAsStateWithLifecycle()
    val others by vm.others.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(vm) { vm.done.collect { onDone(it.format(resources)) } }
    LaunchedEffect(vm) { vm.messages.collect { message = it.format(resources); delay(TOAST); message = null } }
    val d = draft ?: return
    WatchAreaEditScreen(
        draft = d,
        others = others,
        actions = AreaEditActions(
            onCancel = onClose,
            onName = vm::setName,
            onAddress = vm::setAddress,
            onRadius = vm::setRadius,
            onPick = vm::pick,
            onDelete = vm::delete,
            onSave = vm::save,
        ),
        saving = vm.saving,
        message = message,
    )
}

private val TOAST = 3_200.milliseconds
