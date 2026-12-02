package id.sigapri.feature.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.repository.ReportRepository
import id.sigapri.core.platform.ConnectivityStatus
import id.sigapri.core.platform.SigapClock
import id.sigapri.ui.UiMessage
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class MyReportsViewModel @Inject constructor(
    private val reports: ReportRepository,
    connectivity: ConnectivityStatus,
    private val clock: SigapClock,
) : ViewModel() {
    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<UiMessage> = _messages

    val state: StateFlow<MyReportsUiState> = combine(reports.observeOwnReports(), connectivity.isOnline) { list, online ->
        MyReportsUiState(clock.now(), list, loaded = true, online = online)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MyReportsUiState(clock.now()))

    init {
        // Sekali saat layar dibuka (bukan polling): hasil moderasi/penyesuaian yang datang setelah laporan selesai.
        viewModelScope.launch { reports.refreshStatuses() }
    }

    /** Banding sekali; true bila diterima server. */
    suspend fun appeal(reportId: String, body: String): Boolean {
        val ok = reports.appeal(reportId, body).isSuccess
        _messages.tryEmit(UiMessage(if (ok) R.string.appeal_sent else R.string.action_failed))
        return ok
    }

    companion object {
        /** Alasan banding minimal 10 karakter, maks 400 (my-reports.jsx). */
        const val APPEAL_MIN = 10
        const val APPEAL_MAX = 400
    }
}
