package id.sigapri.feature.profile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceDataStore
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat
import com.google.android.material.appbar.MaterialToolbar
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.model.SensitiveMediaMode
import id.sigapri.designsystem.view.setSigapNavigation
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import id.sigapri.ui.settings.ChoiceListPreference
import id.sigapri.ui.settings.applySigapCards
import id.sigapri.ui.settings.setSymbol
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import id.sigapri.designsystem.R as DsR

/** Privasi & konten (settings.jsx). MATERI_MTS.md S6 [T1]: Activity + container + PreferenceFragmentCompat. */
@AndroidEntryPoint
class PrivacySettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        findViewById<View>(R.id.settings_root).padSystemBars()
        findViewById<MaterialToolbar>(R.id.settings_toolbar).apply {
            setTitle(R.string.privacy_settings_title)
            setSigapNavigation { finish() }
        }
        if (savedInstanceState == null) supportFragmentManager.beginTransaction().replace(R.id.settings_container, PrivacySettingsFragment()).commit()
    }

    companion object {
        fun intent(context: Context): Intent = Intent(context, PrivacySettingsActivity::class.java)
    }
}

/** Isi Privasi & konten (`res/xml/pref_privacy.xml`); nilai ke/dari [PrivacySettingsViewModel] (DataStore). */
@AndroidEntryPoint
class PrivacySettingsFragment : PreferenceFragmentCompat() {
    private val vm: PrivacySettingsViewModel by viewModels()
    private var sensitive = SensitiveMediaMode.HIDE
    private var anon = true
    private var wifi = true

    private val store = object : PreferenceDataStore() {
        override fun getString(key: String, defValue: String?) = if (key == KEY_SENSITIVE) sensitive.name else defValue
        override fun putString(key: String, value: String?) { if (key == KEY_SENSITIVE && value != null) vm.setSensitive(SensitiveMediaMode.valueOf(value)) }
        override fun getBoolean(key: String, defValue: Boolean) = when (key) { KEY_ANON -> anon; KEY_WIFI -> wifi; else -> defValue }
        override fun putBoolean(key: String, value: Boolean) { when (key) { KEY_ANON -> vm.setAnon(value); KEY_WIFI -> vm.setWifi(value) } }
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        preferenceManager.preferenceDataStore = store
        setPreferencesFromResource(R.xml.pref_privacy, rootKey)
        findPreference<Preference>(KEY_RULES)?.apply {
            setSymbol("gavel", tint = DsR.color.sigap_ink_2)
            setOnPreferenceClickListener { startActivity(Screens.rules(requireContext())); true }
        }
        // Gaya kartu (Keputusan #37): pilihan foto sensitif langsung di kartu + ikon baris.
        findPreference<ChoiceListPreference>(KEY_SENSITIVE)?.descriptions = resources.getStringArray(R.array.privacy_sensitive_descs).toList()
        findPreference<Preference>(KEY_ANON)?.setSymbol("person")
        findPreference<Preference>(KEY_WIFI)?.setSymbol("cloud_upload")
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(vm.sensitive, vm.anon, vm.wifi) { s, a, w -> Triple(s, a, w) }.collect { (s, a, w) ->
                    sensitive = s; anon = a; wifi = w
                    findPreference<ListPreference>(KEY_SENSITIVE)?.value = s.name
                    findPreference<SwitchPreferenceCompat>(KEY_ANON)?.isChecked = a
                    findPreference<SwitchPreferenceCompat>(KEY_WIFI)?.isChecked = w
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applySigapCards()
    }

    private companion object {
        const val KEY_SENSITIVE = "sensitive"
        const val KEY_ANON = "anon"
        const val KEY_WIFI = "wifi"
        const val KEY_RULES = "rules"
    }
}
