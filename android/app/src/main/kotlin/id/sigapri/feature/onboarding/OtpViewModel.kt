package id.sigapri.feature.onboarding

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.OtpChannel
import id.sigapri.navigation.OtpRoute
import java.io.IOException
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

@HiltViewModel
class OtpViewModel @Inject constructor(savedState: SavedStateHandle, private val auth: AuthBackend) : ViewModel() {
    val phone: String = savedState.toRoute<OtpRoute>().phone
    var code by mutableStateOf("")
        private set
    var wrong by mutableIntStateOf(0)
        private set
    var busy by mutableStateOf(false)
        private set
    @get:StringRes var error by mutableStateOf<Int?>(null)
        private set
    var resendIn by mutableIntStateOf(RESEND_SECONDS)
        private set
    private var timer: Job? = null

    private val _signedIn = Channel<Unit>(Channel.BUFFERED)
    val signedIn: Flow<Unit> = _signedIn.receiveAsFlow()

    /** Pesan "kode salah" tampil sampai kode diubah (onboarding.jsx `setErr(false)` saat mengetik). */
    private var wrongVisible by mutableStateOf(false)

    /** Null = tidak ada pesan; selain itu sisa percobaan ("Kode salah. Sisa 2 percobaan."). 0 = minta kode baru. */
    val attemptsLeft: Int? get() = if (!wrongVisible) null else (MAX_ATTEMPTS - wrong).coerceAtLeast(0)

    init { startTimer() }

    private fun startTimer() {
        timer?.cancel()
        resendIn = RESEND_SECONDS
        timer = viewModelScope.launch {
            while (resendIn > 0) {
                delay(1.seconds)
                resendIn--
            }
        }
    }

    fun updateCode(value: String) {
        code = value
        error = null
        if (wrong < MAX_ATTEMPTS) wrongVisible = false
    }

    fun confirm() {
        if (busy || code.length != OTP_LENGTH || wrong >= MAX_ATTEMPTS) return
        busy = true
        viewModelScope.launch {
            try {
                auth.confirmOtp(phone, code)
                _signedIn.send(Unit)
            } catch (e: BackendException) {
                wrong++
                wrongVisible = true
            } catch (e: IOException) {
                error = R.string.action_failed
            }
            busy = false
        }
    }

    fun resend(channel: OtpChannel) {
        viewModelScope.launch {
            runCatching { auth.requestOtp(phone, channel) }
                .onSuccess {
                    wrong = 0
                    wrongVisible = false
                    code = ""
                    startTimer()
                }
                .onFailure { error = R.string.action_failed }
        }
    }

    companion object {
        /** "Kode salah. Sisa 2 percobaan." → tiga percobaan per kode. */
        const val MAX_ATTEMPTS = 3
        const val RESEND_SECONDS = 60
    }
}
