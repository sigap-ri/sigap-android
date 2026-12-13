package id.sigapri.feature.viewer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.core.data.repository.IncidentRepository
import id.sigapri.core.model.AbuseReason
import id.sigapri.core.model.ContentTarget
import id.sigapri.core.model.Incident
import id.sigapri.core.model.MediaItem
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ViewerUiState(val incident: Incident? = null, val media: List<MediaItem> = emptyList())

@HiltViewModel
class PhotoViewerViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val incidents: IncidentRepository,
) : ViewModel() {
    // Extra Intent (S3).
    private val incidentId: String = requireNotNull(savedState.get<String>(ARG_ID))
    val startIndex: Int = savedState.get<Int>(ARG_INDEX) ?: 0

    val state: StateFlow<ViewerUiState> = incidents.observeIncident(incidentId)
        .map { ViewerUiState(it?.incident, it?.detail?.media.orEmpty()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ViewerUiState())

    fun flag(photoId: String, reason: AbuseReason, note: String?, done: (Boolean) -> Unit) {
        viewModelScope.launch { done(incidents.flagContent(incidentId, ContentTarget.PHOTO, photoId, reason, note).isSuccess) }
    }

    companion object {
        const val ARG_ID = "incident_id"
        const val ARG_INDEX = "index"
    }
}
