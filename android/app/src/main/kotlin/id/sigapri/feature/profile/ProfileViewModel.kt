package id.sigapri.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.BuildConfig
import id.sigapri.R
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.data.repository.ReportRepository
import id.sigapri.core.media.PhotoStaging
import id.sigapri.core.settings.AppPreferences
import id.sigapri.ui.UiMessage
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val users: UserBackend,
    private val auth: AuthBackend,
    private val reports: ReportRepository,
    private val staging: PhotoStaging,
    prefs: AppPreferences,
) : ViewModel() {
    private val loaded = MutableStateFlow(ProfileUiState(version = BuildConfig.VERSION_NAME))
    val state: StateFlow<ProfileUiState> = combine(loaded, prefs.anonDefault, auth.session) { s, anon, session ->
        s.copy(anonDefault = anon, signedIn = session != null, profile = s.profile.takeIf { session != null })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), loaded.value.copy(signedIn = auth.session.value != null))

    init {
        // Masuk dari Profil tamu → muat data akun.
        viewModelScope.launch { auth.session.collect { if (it != null) refresh() } }
    }
    private val _messages = Channel<UiMessage>(Channel.BUFFERED)
    val messages: Flow<UiMessage> = _messages.receiveAsFlow()
    private val _signedOut = Channel<Unit>(Channel.BUFFERED)
    val signedOut: Flow<Unit> = _signedOut.receiveAsFlow()

    fun refresh() = viewModelScope.launch {
        val profile = runCatching { users.profile() }.getOrNull()
        val areas = runCatching { users.watchAreas() }.getOrNull()
        val application = runCatching { users.agencyApplication() }.getOrNull()
        loaded.update {
            it.copy(
                profile = profile ?: it.profile,
                areaCount = areas?.size ?: it.areaCount,
                areasNotifying = areas?.any { a -> a.enabled } ?: it.areasNotifying,
                hasApplication = application != null,
            )
        }
    }

    fun saveName(name: String) = viewModelScope.launch {
        runCatching { users.saveDisplayName(name) }
            .onSuccess { loaded.update { s -> s.copy(profile = s.profile?.copy(displayName = name)) } }
            .onFailure { _messages.send(UiMessage(R.string.action_failed)) }
    }

    /** Laporan yang belum terkirim tetap di outbox dan dikirim setelah masuk lagi (profile.jsx sheet `logout`). */
    fun signOut() = viewModelScope.launch {
        runCatching { auth.signOut() }
        _signedOut.send(Unit)
    }

    /** Hapus akun (V30). Berhasil → laporan & foto akun ini di HP dibuang, lalu kembali seperti setelah keluar. */
    fun deleteAccount() = viewModelScope.launch {
        try {
            auth.deleteAccount()
        } catch (e: BackendException) {
            _messages.send(UiMessage(if (e.code == OFFICER_ACCOUNT) R.string.profile_delete_officer else R.string.profile_delete_failed))
            return@launch
        } catch (e: IOException) {
            _messages.send(UiMessage(R.string.profile_delete_failed))
            return@launch
        }
        staging.discard(reports.clearForDeletedAccount())
        _signedOut.send(Unit)
    }

    private companion object {
        /** V30 409: akun instansi aktif dinonaktifkan admin lebih dulu. */
        const val OFFICER_ACCOUNT = "officer_account"
    }
}
