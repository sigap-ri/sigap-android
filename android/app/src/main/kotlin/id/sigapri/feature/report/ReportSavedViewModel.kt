package id.sigapri.feature.report

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.core.data.repository.ReportRepository
import id.sigapri.core.model.OwnReport
import id.sigapri.core.platform.SigapClock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class ReportSavedUiState(val now: Instant, val report: OwnReport? = null)

/** Laporan yang baru tersimpan, diikuti langsung dari outbox (status teks & foto berubah saat worker berjalan). */
@HiltViewModel
class ReportSavedViewModel @Inject constructor(
    savedState: SavedStateHandle,
    reports: ReportRepository,
    clock: SigapClock,
) : ViewModel() {
    // Extra Intent (S3).
    private val reportId = requireNotNull(savedState.get<String>(ARG_ID))
    val state: StateFlow<ReportSavedUiState> = reports.observeOwnReport(reportId)
        .map { ReportSavedUiState(clock.now(), it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportSavedUiState(clock.now()))

    companion object {
        const val ARG_ID = "report_id"
    }
}
