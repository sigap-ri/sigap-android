package id.sigapri.feature.viewer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.core.data.repository.IncidentRepository
import id.sigapri.core.data.repository.ReportRepository
import id.sigapri.core.model.AbuseReason
import id.sigapri.core.model.ContentTarget
import id.sigapri.core.model.Incident
import id.sigapri.core.model.MediaItem
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ViewerUiState(val incident: Incident? = null, val media: List<MediaItem> = emptyList(), /** Foto yang dikirim dari perangkat ini. */ val own: Set<String> = emptySet())

@HiltViewModel
class PhotoViewerViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val incidents: IncidentRepository,
    private val reports: ReportRepository,
) : ViewModel() {
    // Extra Intent (S3).
    private val incidentId: String = requireNotNull(savedState.get<String>(ARG_ID))
    val startIndex: Int = savedState.get<Int>(ARG_INDEX) ?: 0

    val state: StateFlow<ViewerUiState> = combine(incidents.observeIncident(incidentId), reports.observeOwnReports()) { i, own ->
        ViewerUiState(i?.incident, i?.detail?.media.orEmpty(), own.flatMapTo(mutableSetOf()) { r -> r.photos.map { it.id } })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ViewerUiState())

    fun flag(photoId: String, reason: AbuseReason, note: String?, done: (Boolean) -> Unit) {
        viewModelScope.launch { done(incidents.flagContent(incidentId, ContentTarget.PHOTO, photoId, reason, note).isSuccess) }
    }

    fun delete(photoId: String, done: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = reports.deletePhoto(photoId).isSuccess
            if (ok) incidents.refreshDetail(incidentId)
            done(ok)
        }
    }

    companion object {
        const val ARG_ID = "incident_id"
        const val ARG_INDEX = "index"
    }
}
