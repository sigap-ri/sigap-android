package id.sigapri.feature.viewer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.core.data.repository.IncidentRepository
import id.sigapri.core.model.AbuseReason
import id.sigapri.core.model.ContentTarget
import id.sigapri.navigation.ViewerRoute
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class PhotoViewerViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val incidents: IncidentRepository,
) : ViewModel() {
    private val route = savedState.toRoute<ViewerRoute>()
    val startIndex: Int = route.index

    val state: StateFlow<ViewerUiState> = incidents.observeIncident(route.incidentId)
        .map { ViewerUiState(it?.incident, it?.detail?.media.orEmpty()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ViewerUiState())

    fun flag(photoId: String, reason: AbuseReason, note: String?, done: (Boolean) -> Unit) {
        viewModelScope.launch { done(incidents.flagContent(route.incidentId, ContentTarget.PHOTO, photoId, reason, note).isSuccess) }
    }
}
