package id.sigapri.feature.report

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.core.data.repository.ReportRepository
import id.sigapri.core.platform.SigapClock
import id.sigapri.navigation.SavedRoute
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Laporan yang baru tersimpan, diikuti langsung dari outbox (status teks & foto berubah saat worker berjalan). */
@HiltViewModel
class ReportSavedViewModel @Inject constructor(
    savedState: SavedStateHandle,
    reports: ReportRepository,
    clock: SigapClock,
) : ViewModel() {
    private val reportId = savedState.toRoute<SavedRoute>().reportId
    val state: StateFlow<ReportSavedUiState> = reports.observeOwnReport(reportId)
        .map { ReportSavedUiState(clock.now(), it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportSavedUiState(clock.now()))
}
