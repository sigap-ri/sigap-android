package id.sigapri.feature.watch

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.geo.Geo
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.data.remote.WatchAreaRules
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.location.PlaceResolver
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.SearchResult
import id.sigapri.core.model.WatchArea
import id.sigapri.core.model.WatchAreaKind
import id.sigapri.core.platform.IdGenerator
import id.sigapri.core.platform.SigapClock
import id.sigapri.feature.home.HomeViewModel
import id.sigapri.feature.home.UiMessage
import id.sigapri.feature.home.failureMessage
import java.time.Instant
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import id.sigapri.designsystem.model.WatchAreaKind as DsAreaKind

/** Skala peta Area Pantau: 15 m per dp (watch-areas.jsx `AREA_M_PER_PX`). */
const val AREA_METERS_PER_DP = 15.0

/** "1 km", "1,5 km", "500 m" (watch-areas.jsx `fmtRadius`). */
fun formatRadius(m: Int): String = if (m >= 1000) (m / 1000.0).toString().removeSuffix(".0").replace('.', ',') + " km" else "$m m"

val WatchAreaKind.ds: DsAreaKind
    get() = when (this) {
        WatchAreaKind.CURRENT -> DsAreaKind.Current
        WatchAreaKind.HOME -> DsAreaKind.Home
        WatchAreaKind.WORK -> DsAreaKind.Work
        WatchAreaKind.OTHER -> DsAreaKind.Other
    }

data class WatchAreasUiState(
    val now: Instant,
    val areas: List<WatchArea> = emptyList(),
    val user: GeoPoint? = null,
    val loading: Boolean = true,
    val failed: Boolean = false,
) {
    val canAdd: Boolean get() = areas.size < WatchAreaRules.MAX_AREAS
    val focus: GeoPoint get() = areas.firstOrNull { it.kind == WatchAreaKind.CURRENT }?.center ?: user ?: areas.firstOrNull()?.center ?: id.sigapri.feature.home.HomeViewModel.DEFAULT_CENTER
}

/** Draf ubah/tambah area. */
data class AreaDraft(
    val area: WatchArea,
    val isNew: Boolean,
)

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
    private val places: PlaceResolver,
) : ViewModel() {
    // Extra Intent (S3); tanpa id = tambah area.
    private val areaId: String? = savedState.get<String>(ARG_ID)
    private val start = location.current.value?.point ?: HomeViewModel.DEFAULT_CENTER

    private val _draft = MutableStateFlow<AreaDraft?>(null)
    val draft: StateFlow<AreaDraft?> = _draft.asStateFlow()
    private val _others = MutableStateFlow<List<WatchArea>>(emptyList())
    val others: StateFlow<List<WatchArea>> = _others.asStateFlow()
    private val _saving = MutableStateFlow(false)
    val savingFlow: StateFlow<Boolean> = _saving.asStateFlow()
    val saving: Boolean get() = _saving.value
    private val _done = Channel<UiMessage>(Channel.BUFFERED)
    /** Selesai (disimpan / dihapus): pesan untuk snackbar daftar. */
    val done: Flow<UiMessage> = _done.receiveAsFlow()
    private val _messages = Channel<UiMessage>(Channel.BUFFERED)
    val messages: Flow<UiMessage> = _messages.receiveAsFlow()

    /** Alamat yang baru diketik; kosong = tidak ada pencarian berjalan. */
    private val query = MutableStateFlow("")
    private val _suggestions = MutableStateFlow<List<SearchResult>>(emptyList())
    val suggestions: StateFlow<List<SearchResult>> = _suggestions.asStateFlow()
    /** Alamat yang diisi aplikasi (bukan ketikan): boleh diganti saat peta digeser. */
    private var filledAddress = ""
    private var resolving: Job? = null

    init {
        viewModelScope.launch {
            @OptIn(FlowPreview::class)
            query.debounce(ADDRESS_DEBOUNCE).collectLatest { q ->
                val found = if (q.trim().length < ADDRESS_MIN) emptyList()
                else runCatching { users.searchPlaces(q.trim(), start) }.getOrDefault(emptyList()).filter { it.center != null }.take(MAX_SUGGESTIONS)
                // Ketikan dibatalkan (peta digeser / saran dipilih) selama pencarian: hasil lama tidak memindahkan peta.
                if (query.value != q) return@collectLatest
                _suggestions.value = found
                // Hasil teratas langsung ditampilkan di peta; saran lain bisa dipilih dari daftar.
                found.firstOrNull()?.center?.let(::moveCenter)
            }
        }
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
    fun setAddress(v: String) {
        // Pengisian dari kode (alamat awal, saran) memicu callback yang sama dengan ketikan.
        if (v == _draft.value?.area?.address.orEmpty()) return
        edit { it.copy(address = v) }
        query.value = v
    }

    /** Saran alamat dipilih: peta pindah dan alamatnya dipakai. */
    fun choose(r: SearchResult) {
        stopSearch()
        filledAddress = listOf(r.name, r.adminHierarchy).filter { it.isNotBlank() }.joinToString(", ")
        edit { it.copy(address = filledAddress) }
        r.center?.let(::moveCenter)
    }

    private fun stopSearch() {
        query.value = ""
        _suggestions.value = emptyList()
    }

    private fun moveCenter(p: GeoPoint) = edit { if (it.kind == WatchAreaKind.CURRENT) it else it.copy(center = p) }

    fun setRadius(m: Int) = edit { it.copy(radiusM = m.coerceIn(WatchAreaRules.MIN_RADIUS_M, WatchAreaRules.MAX_RADIUS_M)) }

    /** Titik dipilih di peta; alamat yang masih kosong atau isian aplikasi ikut diperbarui. */
    fun pick(p: GeoPoint) {
        stopSearch()
        moveCenter(p)
        resolving?.cancel()
        resolving = viewModelScope.launch {
            val place = places.placeAt(p)
            val current = _draft.value?.area?.address.orEmpty()
            if (current.isNotBlank() && current != filledAddress) return@launch
            // Nama jalan tidak ketemu → kosong, bukan alamat titik sebelumnya.
            filledAddress = listOfNotNull(place?.street, place?.area).joinToString(", ")
            edit { it.copy(address = filledAddress) }
        }
    }

    fun save() {
        val d = _draft.value ?: return
        if (saving || d.area.name.isBlank()) return
        _saving.value = true
        viewModelScope.launch {
            runCatching { users.saveWatchArea(d.area) }
                .onSuccess { _done.send(UiMessage(R.string.areas_toast_saved, d.area.name.trim(), formatRadius(d.area.radiusM))) }
                .onFailure { _messages.send(failureMessage(it)) }
            _saving.value = false
        }
    }

    fun delete() {
        val d = _draft.value ?: return
        viewModelScope.launch {
            runCatching { users.deleteWatchArea(d.area.id) }
                .onSuccess { _done.send(UiMessage(R.string.areas_toast_deleted, d.area.name)) }
                .onFailure { _messages.send(failureMessage(it)) }
        }
    }

    companion object {
        const val ARG_ID = "area_id"
        const val ARG_NEW = "area_new"
        private const val ADDRESS_MIN = 3
        private const val MAX_SUGGESTIONS = 3
        private val ADDRESS_DEBOUNCE = 400.milliseconds
    }
}
