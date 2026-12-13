package id.sigapri.feature.officer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.remote.OfficerBackend
import id.sigapri.core.data.remote.OfficerRules
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.data.repository.IncidentRepository
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.OfficerRole
import id.sigapri.core.model.PublicReport
import id.sigapri.core.platform.SigapClock
import id.sigapri.designsystem.R as DsR
import id.sigapri.feature.home.UiMessage
import id.sigapri.ui.key
import java.time.Instant
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class OfficialUpdateViewModel @Inject constructor(
    savedState: SavedStateHandle,
    incidents: IncidentRepository,
    private val users: UserBackend,
    private val officerBackend: OfficerBackend,
    private val clock: SigapClock,
) : ViewModel() {
    // Extra Intent (S3).
    private val incidentId = requireNotNull(savedState.get<String>(ARG_ID))
    val incident: StateFlow<Incident?> = incidents.observeIncident(incidentId).map { it?.incident }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val _officer = MutableStateFlow<OfficerRole?>(null)
    val officer: StateFlow<OfficerRole?> = _officer.asStateFlow()
    private val _draft = MutableStateFlow(OfficialUpdateDraft())
    val draft: StateFlow<OfficialUpdateDraft> = _draft.asStateFlow()
    private val _publishing = MutableStateFlow(false)
    val publishingFlow: StateFlow<Boolean> = _publishing.asStateFlow()
    var publishing: Boolean get() = _publishing.value; private set(v) { _publishing.value = v }
    private val _published = Channel<UiMessage>(Channel.BUFFERED)
    /** Terbit: pesan untuk snackbar Detail. */
    val published: Flow<UiMessage> = _published.receiveAsFlow()
    private val _messages = Channel<UiMessage>(Channel.BUFFERED)
    val messages: Flow<UiMessage> = _messages.receiveAsFlow()
    val now get() = clock.now()

    init { viewModelScope.launch { _officer.value = runCatching { users.profile().officer }.getOrNull() } }

    fun setBody(v: String) = _draft.update { it.copy(body = v.take(OfficerRules.UPDATE_MAX)) }
    fun setSource(v: String) = _draft.update { it.copy(source = v.trim()) }
    fun setNotify(on: Boolean) = _draft.update { it.copy(notify = on) }

    fun publish() {
        val d = _draft.value
        if (publishing || d.body.trim().length < OfficerRules.UPDATE_MIN) return
        publishing = true
        viewModelScope.launch {
            runCatching { officerBackend.publishOfficialUpdate(incidentId, d.body.trim(), d.source.ifBlank { null }, d.notify) }
                .onSuccess { _published.send(UiMessage(if (d.notify) R.string.officer_toast_update_notify else R.string.officer_toast_update)) }
                .onFailure { _messages.send(UiMessage(R.string.action_failed)) }
            publishing = false
        }
    }

    companion object {
        const val ARG_ID = "incident_id"
    }
}

/** Draf update resmi (isi, tautan sumber, kirim notifikasi). */
data class OfficialUpdateDraft(val body: String = "", val source: String = "", val notify: Boolean = true)
