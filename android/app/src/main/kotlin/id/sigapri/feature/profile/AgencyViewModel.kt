package id.sigapri.feature.profile

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.content.AppContent
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.model.AgencyApplication
import id.sigapri.core.model.AgencyApplicationStatus
import id.sigapri.core.model.Category
import id.sigapri.navigation.AgencyApplyRoute
import id.sigapri.ui.UiMessage
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class AgencyViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val users: UserBackend,
    content: AppContent,
) : ViewModel() {
    val agencies: List<String> = content.agencyForm.agencies
    val scopes: List<Category> = content.agencyForm.scopes
    private val _state = MutableStateFlow(AgencyFormState(step = savedState.toRoute<AgencyApplyRoute>().step, agency = agencies.first()))
    val state: StateFlow<AgencyFormState> = _state.asStateFlow()
    private var documentUri: Uri? = null
    private val _messages = Channel<UiMessage>(Channel.BUFFERED)
    val messages: Flow<UiMessage> = _messages.receiveAsFlow()
    private val _submitted = Channel<AgencyApplicationStatus>(Channel.BUFFERED)
    val submitted: Flow<AgencyApplicationStatus> = _submitted.receiveAsFlow()

    fun setAgency(a: String) = _state.update { it.copy(agency = a) }
    fun toggleScope(k: Category) = _state.update { it.copy(scopes = if (k in it.scopes) it.scopes - k else it.scopes + k) }
    fun setEmail(v: String) = _state.update { it.copy(email = v.trim()) }
    fun setEmployeeId(v: String) = _state.update { it.copy(employeeId = v) }
    fun setAgree(on: Boolean) = _state.update { it.copy(agree = on) }

    /** Ketuk baris lampiran: terpilih → hapus ("Lampiran dihapus."); kosong → pilih berkas. */
    fun removeDocument() {
        documentUri = null
        _state.update { it.copy(document = null) }
        _messages.trySend(UiMessage(R.string.agency_doc_removed))
    }

    fun setDocument(uri: Uri, doc: AgencyDocument) {
        if (doc.bytes > MAX_DOC_BYTES) {
            _messages.trySend(UiMessage(R.string.agency_doc_hint))
            return
        }
        documentUri = uri
        _state.update { it.copy(document = doc) }
        _messages.trySend(UiMessage(R.string.agency_doc_added))
    }

    /** Lanjut / Kembali antar-langkah; langkah terakhir = kirim. Mengembalikan false bila harus menutup layar. */
    fun back(): Boolean {
        val s = _state.value
        if (s.step == 0) return false
        _state.update { it.copy(step = it.step - 1) }
        return true
    }

    fun next(readBytes: (Uri) -> ByteArray?) {
        val s = _state.value
        if (!s.canNext) return
        if (s.step < 2) {
            _state.update { it.copy(step = it.step + 1) }
            return
        }
        _state.update { it.copy(sending = true) }
        viewModelScope.launch {
            val bytes = documentUri?.let { u -> withContext(Dispatchers.IO) { runCatching { readBytes(u) }.getOrNull() } }
            runCatching {
                users.submitAgencyApplication(
                    AgencyApplication(s.agency, scopes.filter { it in s.scopes }, s.email, s.employeeId.trim(), s.document?.name.orEmpty()),
                    bytes,
                )
            }.onSuccess { _submitted.send(it) }.onFailure { _messages.send(UiMessage(R.string.action_failed)) }
            _state.update { it.copy(sending = false) }
        }
    }

    private companion object { const val MAX_DOC_BYTES = 5L * 1_048_576 }
}
