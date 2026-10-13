package id.sigapri.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.content.AppContent
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.model.SensitiveMediaMode
import id.sigapri.core.settings.AppPreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Keadaan tingkat aplikasi untuk navigasi: onboarding selesai, sudah masuk, preferensi konten sensitif. */
@HiltViewModel
class AppViewModel @Inject constructor(
    private val prefs: AppPreferences,
    auth: AuthBackend,
    val location: LocationProvider,
    val content: AppContent,
) : ViewModel() {
    /** Null sampai preferensi terbaca (layar kosong sebentar, tanpa kedip onboarding). */
    val onboardingDone: StateFlow<Boolean?> = prefs.onboardingDone.map<Boolean, Boolean?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val signedIn: StateFlow<Boolean> = auth.session.map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, auth.session.value != null)

    /** "Selalu tampilkan" foto sensitif (Privasi & konten). */
    val revealSensitive: StateFlow<Boolean> = prefs.sensitiveMedia.map { it == SensitiveMediaMode.SHOW }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun finishOnboarding() = viewModelScope.launch { prefs.setOnboardingDone(true) }
}
