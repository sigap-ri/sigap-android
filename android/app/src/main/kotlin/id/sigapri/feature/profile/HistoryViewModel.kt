package id.sigapri.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.core.data.remote.IncidentBackend
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.platform.SigapClock
import java.time.Duration
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Riwayat menyimpan kejadian selesai 90 hari (history.jsx). */
private val HISTORY_WINDOW: Duration = Duration.ofDays(90)
private const val HISTORY_RADIUS_M = 20_000

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val incidents: IncidentBackend,
    private val location: LocationProvider,
    private val clock: SigapClock,
) : ViewModel() {
    private val _state = MutableStateFlow(HistoryUiState(clock.now()))
    val state: StateFlow<HistoryUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val center = location.current.value?.point ?: LocationProvider.DEFAULT_CENTER
            val now = clock.now()
            val list = runCatching { incidents.nearbyIncidents(center, HISTORY_RADIUS_M, includeResolved = true) }.getOrDefault(emptyList())
                .filter { it.status == IncidentStatus.RESOLVED && Duration.between(it.resolvedAt ?: it.lastActivityAt, now) <= HISTORY_WINDOW }
                .sortedByDescending { it.resolvedAt ?: it.lastActivityAt }
            _state.value = HistoryUiState(now, list, loading = false)
        }
    }
}
