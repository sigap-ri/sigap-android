package id.sigapri.feature.notifications

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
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
import androidx.preference.Preference
import androidx.preference.PreferenceDataStore
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.model.NotificationSettings
import id.sigapri.designsystem.view.SigapNav
import id.sigapri.designsystem.view.setSigapNavigation
import id.sigapri.designsystem.view.sigapSnackbar
import id.sigapri.feature.watch.formatRadius
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import id.sigapri.ui.settings.QuietHoursPreference
import id.sigapri.ui.settings.RangeSeekBarPreference
import id.sigapri.ui.settings.applySigapCards
import id.sigapri.ui.settings.setSymbol
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * Pengaturan notifikasi (settings.jsx). MATERI_MTS.md S6 [T1]: Activity dengan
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
        override fun getInt(key: String, defValue: Int): Int = if (key == KEY_RADIUS) s?.notifyRadiusM ?: defValue else defValue
        override fun putInt(key: String, value: Int) { if (key == KEY_RADIUS) vm.setRadius(value) }
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        preferenceManager.preferenceDataStore = store
        setPreferencesFromResource(R.xml.pref_notifications, rootKey)
        // Ikon Material Symbols (glyph font, bukan vektor buatan) di ubin baris (Keputusan #37).
        mapOf(
            TYPE_PREFIX + "area" to "my_location",
            TYPE_PREFIX + "official" to "account_balance",
            TYPE_PREFIX + "following" to "notifications_active",
            TYPE_PREFIX + "mine" to "assignment",
            TYPE_PREFIX + "ask" to "help",
            KEY_QUIET to "bedtime",
            KEY_AREAS to "my_location",
        ).forEach { (k, icon) -> findPreference<Preference>(k)?.setSymbol(icon) }
        findPreference<QuietHoursPreference>(KEY_HOURS)?.onPick = ::pickTime
        findPreference<RangeSeekBarPreference>(KEY_RADIUS)?.format = ::formatRadius
        findPreference<RangeSeekBarPreference>(KEY_RADIUS)?.setOnPreferenceChangeListener { p, v -> p.summary = formatRadius(v as Int); true }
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
        findPreference<QuietHoursPreference>(KEY_HOURS)?.apply { from = vm.quietFrom; to = vm.quietTo }
        findPreference<RangeSeekBarPreference>(KEY_RADIUS)?.apply { value = s.notifyRadiusM; summary = formatRadius(s.notifyRadiusM) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applySigapCards()
        // Pemilih jam yang masih terbuka setelah rotasi: sambungkan lagi tombol OK-nya.
        listOf(true, false).forEach { start ->
            (childFragmentManager.findFragmentByTag(pickerTag(start)) as? MaterialTimePicker)?.let { listen(it, start) }
        }
    }

    /** Jam senyap: pemilih jam 24 jam (bukan ketik "22.00"). Nilai awal = jam tersimpan, atau 00.00 bila belum ada. */
    private fun pickTime(start: Boolean) {
        if (childFragmentManager.findFragmentByTag(pickerTag(start)) != null) return
        val (h, m) = parseTime(if (start) vm.quietFrom else vm.quietTo)?.split(':')?.map { it.toInt() } ?: listOf(0, 0)
        MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(h)
            .setMinute(m)
            .setTitleText(if (start) R.string.notif_quiet_from else R.string.notif_quiet_to)
            .build()
            .also { listen(it, start) }
            .show(childFragmentManager, pickerTag(start))
    }

    private fun listen(picker: MaterialTimePicker, start: Boolean) = picker.addOnPositiveButtonClickListener {
        val t = String.format(Locale.ROOT, "%02d.%02d", picker.hour, picker.minute)
        if (start) vm.updateQuietFrom(t) else vm.updateQuietTo(t)
        findPreference<QuietHoursPreference>(KEY_HOURS)?.apply { if (start) from = t else to = t }
    }

    private fun pickerTag(start: Boolean) = if (start) TAG_PICK_FROM else TAG_PICK_TO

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
        const val KEY_HOURS = "quiet_hours"
        const val TAG_PICK_FROM = "pick_quiet_from"
        const val TAG_PICK_TO = "pick_quiet_to"
        const val KEY_RADIUS = "radius"
        const val KEY_AREAS = "areas"
    }
}
