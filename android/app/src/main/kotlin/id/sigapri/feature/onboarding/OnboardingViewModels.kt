package id.sigapri.feature.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.AuthErrors
import id.sigapri.core.data.remote.AuthRules
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.ProfileRules
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow

/** Keadaan layar Masuk / Daftar. */
data class LoginUi(
    val signUp: Boolean = false,
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val busy: Boolean = false,
    @get:StringRes val emailError: Int? = null,
    /** Juga tempat galat umum (jaringan) karena field ini tepat di atas tombol. */
    @get:StringRes val passwordError: Int? = null,
) {
    val canSubmit: Boolean
        get() = !busy && AuthRules.isEmail(email) &&
            if (signUp) name.trim().length >= ProfileRules.NAME_MIN && password.length >= AuthRules.PASSWORD_MIN else password.isNotEmpty()
}

@HiltViewModel
class LoginViewModel @Inject constructor(private val auth: AuthBackend) : ViewModel() {
    private val _ui = MutableStateFlow(LoginUi())
    val ui: StateFlow<LoginUi> = _ui.asStateFlow()

    private val _signedIn = Channel<Unit>(Channel.BUFFERED)
    val signedIn: Flow<Unit> = _signedIn.receiveAsFlow()

    fun updateName(value: String) = _ui.update { it.copy(name = value) }
    fun updateEmail(value: String) = _ui.update { if (it.email == value) it else it.copy(email = value, emailError = null) }
    fun updatePassword(value: String) = _ui.update { if (it.password == value) it else it.copy(password = value, passwordError = null) }
    fun toggleMode() = _ui.update { it.copy(signUp = !it.signUp, emailError = null, passwordError = null) }

    fun submit() {
        val form = _ui.value
        if (!form.canSubmit) return
        _ui.update { it.copy(busy = true, emailError = null, passwordError = null) }
        viewModelScope.launch {
            val email = form.email.trim().lowercase()
            try {
                if (form.signUp) auth.signUp(form.name.trim(), email, form.password) else auth.signIn(email, form.password)
                _signedIn.send(Unit)
            } catch (e: BackendException) {
                _ui.update {
                    when (e.code) {
                        AuthErrors.EMAIL_TAKEN -> it.copy(emailError = R.string.login_email_taken)
                        AuthErrors.INVALID_CREDENTIALS -> it.copy(passwordError = R.string.login_wrong)
                        else -> it.copy(passwordError = R.string.action_failed)
                    }
                }
            } catch (_: IOException) {
                _ui.update { it.copy(passwordError = R.string.action_failed) }
            }
            _ui.update { it.copy(busy = false) }
        }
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

// ---------------------------------------------------------------- Izin (permissions.jsx)

enum class PermissionKind { Location, Camera }

const val PERMISSION_STEPS = 2
