package id.sigapri.feature.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.OtpChannel
import id.sigapri.core.location.LocationProvider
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

/** Nomor E.164 dari digit field (+62 tetap, tanpa 0 di depan). */
fun e164(digits: String): String = "+62" + digits.filter { it.isDigit() }.trimStart('0')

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

@Composable
fun LoginRouteScreen(onSent: (String) -> Unit, onGuest: () -> Unit, onTerms: () -> Unit, onPrivacy: () -> Unit, vm: LoginViewModel = hiltViewModel()) {
    LaunchedEffect(vm) { vm.sent.collect(onSent) }
    LoginPhoneScreen(
        digits = vm.digits,
        onDigits = vm::updateDigits,
        onSend = vm::send,
        onGuest = onGuest,
        onTerms = onTerms,
        onPrivacy = onPrivacy,
        sending = vm.sending,
        error = vm.error?.let { stringResource(it) },
    )
}

@Composable
fun OtpRouteScreen(onBack: () -> Unit, onSignedIn: () -> Unit, hint: String?, vm: OtpViewModel = hiltViewModel()) {
    LaunchedEffect(vm) { vm.signedIn.collect { onSignedIn() } }
    LoginOtpScreen(
        phone = formatPhone(vm.phone.removePrefix("+62")),
        code = vm.code,
        onCode = vm::updateCode,
        onConfirm = vm::confirm,
        onBack = onBack,
        onResendSms = { vm.resend(OtpChannel.SMS) },
        onResendWhatsApp = { vm.resend(OtpChannel.WHATSAPP) },
        attemptsLeft = vm.attemptsLeft,
        resendIn = vm.resendIn,
        busy = vm.busy,
        error = vm.error?.let { stringResource(it) },
        hint = hint,
    )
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

/**
 * Layar penjelasan izin + dialog sistem. Sudah diizinkan → langsung [onGranted]. Ditolak (termasuk "Jangan tanya lagi")
 * → [onDenied] (layar PermissionDeniedScreen). Lokasi hanya FINE/COARSE "saat aplikasi digunakan" — tanpa latar belakang.
 */
@Composable
fun PermissionRouteScreen(
    kind: PermissionKind,
    step: Int?,
    onGranted: () -> Unit,
    onDenied: () -> Unit,
    onLater: () -> Unit,
    location: LocationProvider? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(kind) { if (context.hasPermission(kind)) onGranted() }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) {
            if (kind == PermissionKind.Location) scope.launch { location?.refresh() }
            onGranted()
        } else {
            onDenied()
        }
    }
    PermissionScreen(kind, onContinue = { launcher.launch(kind.permissions()) }, onLater = onLater, step = step)
}

/** Izin ditolak; bila pengguna menyalakannya lewat Pengaturan HP lalu kembali, alur berlanjut sendiri. */
@Composable
fun PermissionDeniedRouteScreen(kind: PermissionKind, onGranted: () -> Unit, onContinue: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, kind) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME && context.hasPermission(kind)) onGranted() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    PermissionDeniedScreen(kind, onOpenSettings = { openAppSettings(context) }, onContinue = onContinue, onBack = onBack)
}
