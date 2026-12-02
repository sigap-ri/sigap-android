package id.sigapri.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.model.AgencyApplicationStatus
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class AgencyPendingViewModel @Inject constructor(users: UserBackend) : ViewModel() {
    private val _status = MutableStateFlow<AgencyApplicationStatus?>(null)
    val status: StateFlow<AgencyApplicationStatus?> = _status.asStateFlow()

    init { viewModelScope.launch { _status.value = runCatching { users.agencyApplication() }.getOrNull() } }
}
