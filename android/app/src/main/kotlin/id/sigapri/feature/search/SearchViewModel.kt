package id.sigapri.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.model.SearchResult
import id.sigapri.core.settings.AppPreferences
import id.sigapri.feature.home.HomeViewModel
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val recent: List<String> = emptyList(),
    /** null = belum ada hasil untuk kueri saat ini (sedang mencari). */
    val results: List<SearchResult>? = null,
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val users: UserBackend,
    private val prefs: AppPreferences,
    private val location: LocationProvider,
) : ViewModel() {
    private val query = MutableStateFlow("")

    @OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val results = query.debounce(DEBOUNCE).mapLatest { q ->
        q to if (q.isBlank()) emptyList() else runCatching { users.searchPlaces(q, location.current.value?.point ?: HomeViewModel.DEFAULT_CENTER) }.getOrDefault(emptyList())
    }

    // Hasil hanya dipakai bila milik kueri saat ini — tidak ada kilasan "Tidak ada hasil" selama jeda ketik.
    val state: StateFlow<SearchUiState> = combine(query, prefs.recentSearches, results) { q, recent, (forQuery, list) ->
        SearchUiState(q, recent, list.takeIf { forQuery == q })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    init {
        // Riwayat contoh dari fixture diisi sekali (mock); prod mulai kosong dan tersimpan di perangkat.
        viewModelScope.launch { runCatching { users.recentSearches() }.onSuccess { prefs.seedRecentSearches(it) } }
    }

    fun setQuery(q: String) { query.value = q }
    fun remember(q: String) = viewModelScope.launch { prefs.addRecentSearch(q) }
    fun forget(q: String) = viewModelScope.launch { prefs.removeRecentSearch(q) }

    private companion object { val DEBOUNCE = 250.milliseconds }
}
