package id.sigapri.feature.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import id.sigapri.core.data.remote.OtpChannel
import id.sigapri.core.location.LocationProvider
import kotlinx.coroutines.launch

/** Nomor E.164 dari digit field (+62 tetap, tanpa 0 di depan). */
fun e164(digits: String): String = "+62" + digits.filter { it.isDigit() }.trimStart('0')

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
