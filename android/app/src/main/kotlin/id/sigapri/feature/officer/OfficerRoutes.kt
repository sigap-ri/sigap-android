package id.sigapri.feature.officer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.remote.OfficerBackend
import id.sigapri.core.data.remote.OfficerRules
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.data.repository.IncidentRepository
import id.sigapri.core.model.Incident
import id.sigapri.core.model.OfficerRole
import id.sigapri.core.platform.SigapClock
import id.sigapri.feature.home.UiMessage
import id.sigapri.navigation.OfficialUpdateRoute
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
    private val incidentId = savedState.toRoute<OfficialUpdateRoute>().incidentId
    val incident: StateFlow<Incident?> = incidents.observeIncident(incidentId).map { it?.incident }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val _officer = MutableStateFlow<OfficerRole?>(null)
    val officer: StateFlow<OfficerRole?> = _officer.asStateFlow()
    private val _draft = MutableStateFlow(OfficialUpdateDraft())
    val draft: StateFlow<OfficialUpdateDraft> = _draft.asStateFlow()
    var publishing by mutableStateOf(false)
        private set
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

}

@Composable
fun OfficialUpdateRouteScreen(onClose: () -> Unit, onPublished: (String) -> Unit, vm: OfficialUpdateViewModel = hiltViewModel()) {
    val incident by vm.incident.collectAsStateWithLifecycle()
    val officer by vm.officer.collectAsStateWithLifecycle()
    val draft by vm.draft.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    LaunchedEffect(vm) { vm.published.collect { onPublished(it.format(resources)) } }
    var error by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(vm) {
        vm.messages.collect {
            error = it.format(resources)
            kotlinx.coroutines.delay(TOAST)
            error = null
        }
    }
    val i = incident ?: return
    val o = officer ?: return
    OfficialUpdateScreen(
        incident = i,
        officer = o,
        draft = draft,
        now = vm.now,
        actions = OfficialUpdateActions(onCancel = onClose, onBody = vm::setBody, onSource = vm::setSource, onNotify = vm::setNotify, onPublish = vm::publish),
        publishing = vm.publishing,
        message = error,
    )
}

private val TOAST = 3_200.milliseconds
