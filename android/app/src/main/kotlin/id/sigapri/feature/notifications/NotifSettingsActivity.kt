package id.sigapri.feature.notifications

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.EditTextPreference
import androidx.preference.Preference
import androidx.preference.PreferenceDataStore
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SeekBarPreference
import androidx.preference.SwitchPreferenceCompat
import com.google.android.material.appbar.MaterialToolbar
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.model.NotificationSettings
import id.sigapri.designsystem.view.SigapNav
import id.sigapri.designsystem.view.SymbolDrawable
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.designsystem.view.setSigapNavigation
import id.sigapri.designsystem.view.sigapSnackbar
import id.sigapri.feature.watch.formatRadius
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import kotlinx.coroutines.launch
import id.sigapri.designsystem.R as DsR

/**
 * Pengaturan notifikasi (settings.jsx; padanan `NotifSettingsScreen` Compose). MATERI_MTS.md S6 [T1]: Activity dengan
 * `setContentView` + container, berisi [NotifSettingsFragment] (`PreferenceFragmentCompat`).
 */
@AndroidEntryPoint
class NotifSettingsActivity : AppCompatActivity() {
    private val vm: NotifSettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        findViewById<View>(R.id.settings_root).padSystemBars(ime = true)
        findViewById<MaterialToolbar>(R.id.settings_toolbar).apply {
            setTitle(R.string.notifs_settings)
            setSigapNavigation { finish() }
        }
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction().replace(R.id.settings_container, NotifSettingsFragment()).commit()
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.messages.collect { findViewById<View>(R.id.settings_root).sigapSnackbar(it.format(resources)) }
            }
        }
    }

    companion object {
        fun intent(context: Context): Intent = Intent(context, NotifSettingsActivity::class.java)
    }
}

/**
 * Isi pengaturan notifikasi (`res/xml/pref_notifications.xml`). Nilai tidak disimpan di SharedPreferences melainkan
 * dikirim ke server lewat [PreferenceDataStore] → [NotifSettingsViewModel]. [T2] mirip: S6 Settings.
 * Menyalakan jenis notifikasi = saat yang tepat meminta izin POST_NOTIFICATIONS (S12 [T1], hanya Android 13+).
 */
@AndroidEntryPoint
class NotifSettingsFragment : PreferenceFragmentCompat() {
    private val vm: NotifSettingsViewModel by activityViewModels()
    private var pendingType: String? = null

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        pendingType?.let { vm.setType(it, true) }
        pendingType = null
    }

    /** Jembatan Preference → server (Keputusan: pengaturan notifikasi dihitung server). */
    private val store = object : PreferenceDataStore() {
        private val s: NotificationSettings? get() = vm.settings.value
        override fun getBoolean(key: String, defValue: Boolean): Boolean = when {
            key == KEY_QUIET -> s?.quietEnabled ?: defValue
            key.startsWith(TYPE_PREFIX) -> s?.types?.get(key.removePrefix(TYPE_PREFIX)) ?: defValue
            else -> defValue
        }
        override fun putBoolean(key: String, value: Boolean) {
            when {
                key == KEY_QUIET -> vm.setQuiet(value)
                key.startsWith(TYPE_PREFIX) -> setType(key.removePrefix(TYPE_PREFIX), value)
            }
        }
        override fun getString(key: String, defValue: String?): String? = when (key) {
            KEY_FROM -> vm.quietFrom
            KEY_TO -> vm.quietTo
            else -> defValue
        }
        override fun putString(key: String, value: String?) {
            when (key) {
                KEY_FROM -> vm.updateQuietFrom(value.orEmpty())
                KEY_TO -> vm.updateQuietTo(value.orEmpty())
            }
        }
        override fun getInt(key: String, defValue: Int): Int = if (key == KEY_RADIUS) s?.notifyRadiusM ?: defValue else defValue
        override fun putInt(key: String, value: Int) { if (key == KEY_RADIUS) vm.setRadius(value) }
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        preferenceManager.preferenceDataStore = store
        setPreferencesFromResource(R.xml.pref_notifications, rootKey)
        listOf(KEY_FROM, KEY_TO).forEach { k ->
            findPreference<EditTextPreference>(k)?.setOnBindEditTextListener { it.inputType = InputType.TYPE_CLASS_DATETIME or InputType.TYPE_DATETIME_VARIATION_TIME }
        }
        // Ikon Material Symbols (glyph font, bukan vektor buatan).
        mapOf(KEY_FROM to "bedtime", KEY_TO to "wb_twilight", KEY_AREAS to "radar").forEach { (k, icon) ->
            findPreference<Preference>(k)?.icon = SymbolDrawable(requireContext(), icon).apply { setTint(requireContext().sigapColor(DsR.color.sigap_brand_800)) }
        }
        findPreference<SeekBarPreference>(KEY_RADIUS)?.setOnPreferenceChangeListener { p, v -> p.summary = formatRadius(v as Int); true }
        findPreference<Preference>(KEY_AREAS)?.setOnPreferenceClickListener {
            startActivity(Screens.tab(requireContext(), SigapNav.WATCH))
            activity?.finish()
            true
        }
        // Isi baru tersedia setelah server menjawab: muat ulang nilai yang tampil.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { vm.settings.collect { if (it != null) refresh(it) } }
        }
    }

    private fun refresh(s: NotificationSettings) {
        s.types.forEach { (k, on) -> findPreference<SwitchPreferenceCompat>(TYPE_PREFIX + k)?.isChecked = on }
        findPreference<SwitchPreferenceCompat>(KEY_QUIET)?.isChecked = s.quietEnabled
        findPreference<EditTextPreference>(KEY_FROM)?.text = vm.quietFrom
        findPreference<EditTextPreference>(KEY_TO)?.text = vm.quietTo
        findPreference<SeekBarPreference>(KEY_RADIUS)?.apply { value = s.notifyRadiusM; summary = formatRadius(s.notifyRadiusM) }
    }

    private fun setType(key: String, on: Boolean) {
        val needs = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (on && needs) {
            pendingType = key
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.setType(key, on)
        }
    }

    private companion object {
        const val TYPE_PREFIX = "type_"
        const val KEY_QUIET = "quiet"
        const val KEY_FROM = "quiet_from"
        const val KEY_TO = "quiet_to"
        const val KEY_RADIUS = "radius"
        const val KEY_AREAS = "areas"
    }
}
