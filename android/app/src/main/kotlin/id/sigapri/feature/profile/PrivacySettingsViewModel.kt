package id.sigapri.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.core.model.SensitiveMediaMode
import id.sigapri.core.settings.AppPreferences
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class PrivacySettingsViewModel @Inject constructor(private val prefs: AppPreferences) : ViewModel() {
    val sensitive = prefs.sensitiveMedia.stateIn(viewModelScope, SharingStarted.Eagerly, SensitiveMediaMode.HIDE)
    val anon = prefs.anonDefault.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val wifi = prefs.wifiOnlyMedia.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    fun setSensitive(m: SensitiveMediaMode) = viewModelScope.launch { prefs.setSensitiveMedia(m) }
    fun setAnon(on: Boolean) = viewModelScope.launch { prefs.setAnonDefault(on) }
    fun setWifi(on: Boolean) = viewModelScope.launch { prefs.setWifiOnlyMedia(on) }
}
