package id.sigapri.feature.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.content.OnboardingPage
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.OtpChannel
import id.sigapri.core.location.LocationProvider
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import java.io.IOException
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow

/** Nomor E.164 dari digit field (+62 tetap, tanpa 0 di depan). */
fun e164(digits: String): String = "+62" + digits.filter { it.isDigit() }.trimStart('0')

@HiltViewModel
class LoginViewModel @Inject constructor(private val auth: AuthBackend) : ViewModel() {
    private val _digits = MutableStateFlow("")
    private val _sending = MutableStateFlow(false)
    private val _error = MutableStateFlow<Int?>(null)
    val digitsFlow: StateFlow<String> = _digits.asStateFlow()
    val sendingFlow: StateFlow<Boolean> = _sending.asStateFlow()
    /** Pesan galat (resource) bila kirim kode gagal. */
    val errorFlow: StateFlow<Int?> = _error.asStateFlow()
    var digits: String get() = _digits.value; private set(v) { _digits.value = v }
    var sending: Boolean get() = _sending.value; private set(v) { _sending.value = v }
    @get:StringRes var error: Int? get() = _error.value; private set(v) { _error.value = v }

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

@HiltViewModel
class OtpViewModel @Inject constructor(savedState: SavedStateHandle, private val auth: AuthBackend) : ViewModel() {
    // Extra Intent (S3).
    val phone: String = requireNotNull(savedState.get<String>(ARG_PHONE))

    /** Keadaan layar kode (satu StateFlow untuk Activity XML). */
    data class Ui(val code: String = "", val wrong: Int = 0, val wrongVisible: Boolean = false, val busy: Boolean = false, val error: Int? = null, val resendIn: Int = RESEND_SECONDS)
    private val _ui = MutableStateFlow(Ui())
    val ui: StateFlow<Ui> = _ui.asStateFlow()
    var code: String get() = _ui.value.code; private set(v) { _ui.update { it.copy(code = v) } }
    var wrong: Int get() = _ui.value.wrong; private set(v) { _ui.update { it.copy(wrong = v) } }
    var busy: Boolean get() = _ui.value.busy; private set(v) { _ui.update { it.copy(busy = v) } }
    @get:StringRes var error: Int? get() = _ui.value.error; private set(v) { _ui.update { it.copy(error = v) } }
    var resendIn: Int get() = _ui.value.resendIn; private set(v) { _ui.update { it.copy(resendIn = v) } }
    private var timer: Job? = null

    private val _signedIn = Channel<Unit>(Channel.BUFFERED)
    val signedIn: Flow<Unit> = _signedIn.receiveAsFlow()

    /** Pesan "kode salah" tampil sampai kode diubah (onboarding.jsx `setErr(false)` saat mengetik). */
    private var wrongVisible: Boolean get() = _ui.value.wrongVisible; set(v) { _ui.update { it.copy(wrongVisible = v) } }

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
        const val ARG_PHONE = "phone"
    }
}

fun PermissionKind.permissions(): Array<String> = when (this) {
    PermissionKind.Location -> arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    PermissionKind.Camera -> arrayOf(Manifest.permission.CAMERA)
}

fun Context.hasPermission(kind: PermissionKind): Boolean =
    kind.permissions().any { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }

/** Pengaturan aplikasi di HP ("Buka Pengaturan HP"). */
fun openAppSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

const val ONBOARDING_PAGES = 3

/** Nomor HP minimal 9 digit tanpa 0 di depan (onboarding.jsx `ok`). */
const val MIN_PHONE_DIGITS = 9

/** "+62 812-3456-7890" dari digit tanpa 0 di depan. */
fun formatPhone(digits: String): String {
    val d = digits.trimStart('0')
    val parts = listOf(d.take(3), d.drop(3).take(4), d.drop(7)).filter { it.isNotEmpty() }
    return "+62 " + parts.joinToString("-")
}

const val OTP_LENGTH = 6

// ---------------------------------------------------------------- Izin (permissions.jsx)

enum class PermissionKind { Location, Camera }

const val PERMISSION_STEPS = 2
