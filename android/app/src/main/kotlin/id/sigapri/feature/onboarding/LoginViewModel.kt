package id.sigapri.feature.onboarding

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.remote.AuthBackend
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

@HiltViewModel
class LoginViewModel @Inject constructor(private val auth: AuthBackend) : ViewModel() {
    var digits by mutableStateOf("")
        private set
    var sending by mutableStateOf(false)
        private set
    @get:StringRes var error by mutableStateOf<Int?>(null)
        private set

    private val _sent = Channel<String>(Channel.BUFFERED)
    /** Kode terkirim → buka layar kode untuk nomor ini (E.164). */
    val sent: Flow<String> = _sent.receiveAsFlow()

    fun updateDigits(value: String) {
        digits = value
        error = null
    }

    fun send() {
        if (sending) return
        sending = true
        viewModelScope.launch {
            val phone = e164(digits)
            runCatching { auth.requestOtp(phone) }
                .onSuccess { _sent.send(phone) }
                .onFailure { error = R.string.action_failed }
            sending = false
        }
    }
}
