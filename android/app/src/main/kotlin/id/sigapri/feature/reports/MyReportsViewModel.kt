package id.sigapri.feature.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.repository.ReportRepository
import id.sigapri.core.model.OwnReport
import id.sigapri.core.model.ReportSyncState
import id.sigapri.core.platform.ConnectivityStatus
import id.sigapri.core.platform.SigapClock
import id.sigapri.feature.home.UiMessage
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MyReportsUiState(
    val now: Instant,
    val reports: List<OwnReport> = emptyList(),
    /** False sampai outbox terbaca pertama kali (mencegah keadaan kosong berkedip). */
    val loaded: Boolean = false,
    val online: Boolean = true,
) {
    val processing: List<OwnReport> get() = reports.filterNot { it.syncState.isFinal }
    val done: List<OwnReport> get() = reports.filter { it.syncState.isFinal }

    /** Laporan di tab [filter] (V86). */
    fun inFilter(filter: ReportFilter): List<OwnReport> = reports.filter(filter.matches)
}

/** Tab penyaring "Laporan Saya" (V86): mengikuti status teks `queued → sent → matching → merged | new_incident`. */
enum class ReportFilter(val matches: (OwnReport) -> Boolean) {
    All({ true }),
    Queued({ it.syncState == ReportSyncState.QUEUED }),
    Sent({ it.syncState == ReportSyncState.SENT }),
    Matching({ it.syncState == ReportSyncState.MATCHING }),
    Done({ it.syncState.isFinal }),
}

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
