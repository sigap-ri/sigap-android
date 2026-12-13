package id.sigapri.feature.onboarding

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.google.android.material.appbar.MaterialToolbar
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.settings.AppPreferences
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.SigapIconView
import id.sigapri.designsystem.view.setSigapNavigation
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.ui.main.MainActivity
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import kotlinx.coroutines.launch
import javax.inject.Inject
import id.sigapri.designsystem.R as DsR

/**
 * Penjelasan izin lalu dialog sistem (permissions.jsx). MATERI_MTS.md S11 [T1]: `registerForActivityResult(
 * RequestMultiplePermissions)`; lokasi hanya FINE/COARSE "saat aplikasi digunakan" — tanpa latar belakang. Ditolak →
 * keadaan "izin ditolak" (apa yang tetap bisa dipakai + buka Pengaturan HP). Onboarding: lokasi (1) → kamera (2) → Beranda.
 */
@AndroidEntryPoint
class PermissionActivity : AppCompatActivity() {
    @Inject lateinit var location: LocationProvider
    @Inject lateinit var prefs: AppPreferences

    private lateinit var kind: PermissionKind
    private var step = 0
    private var onboarding = false
    private var denied = false

    private val request = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) granted() else { denied = true; render() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_permission)
        findViewById<View>(R.id.perm_root).padSystemBars()
        kind = PermissionKind.valueOf(intent.getStringExtra(EXTRA_KIND) ?: PermissionKind.Location.name)
        step = intent.getIntExtra(EXTRA_STEP, 0)
        onboarding = intent.getBooleanExtra(EXTRA_ONBOARDING, false)
        denied = savedInstanceState?.getBoolean(KEY_DENIED) ?: false
        findViewById<MaterialToolbar>(R.id.perm_toolbar).setSigapNavigation { denied = false; render() }
        findViewById<View>(R.id.perm_continue).setOnClickListener { request.launch(kind.permissions()) }
        findViewById<View>(R.id.perm_open_settings).setOnClickListener { openAppSettings(this) }
        findViewById<View>(R.id.perm_later).setOnClickListener { proceed() }
        // Sudah diizinkan → langsung lanjut.
        if (savedInstanceState == null && hasPermission(kind)) { granted(); return }
        render()
    }

    override fun onResume() {
        super.onResume()
        // Kembali dari Pengaturan HP dengan izin menyala → alur berlanjut sendiri.
        if (denied && hasPermission(kind)) granted()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_DENIED, denied)
    }

    private fun granted() {
        if (kind == PermissionKind.Location) lifecycleScope.launch { location.refresh() }
        proceed()
    }

    /** Onboarding: lokasi → kamera → Beranda; di luar onboarding: kembali. */
    private fun proceed() {
        if (onboarding) {
            if (kind == PermissionKind.Location) {
                startActivity(Screens.permission(this, PermissionKind.Camera, step = 2, onboarding = true))
            } else {
                lifecycleScope.launch {
                    prefs.setOnboardingDone(true)
                    startActivity(Intent(this@PermissionActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
        }
        finish()
    }

    /** Isi butir penjelasan (`item_perm_point.xml`). */
    private fun point(id: Int, icon: String, title: Int, body: Int) {
        val row = findViewById<View>(id)
        row.findViewById<SigapIconView>(R.id.point_icon).icon = icon
        row.findViewById<TextView>(R.id.point_title).setText(title)
        row.findViewById<TextView>(R.id.point_body).setText(body)
    }

    /** Isi baris daftar (`item_perm_check.xml`); [text] null = baris disembunyikan. */
    private fun check(id: Int, text: Int?, icon: String, tint: Int) {
        val row = findViewById<View>(id)
        row.isVisible = text != null
        if (text == null) return
        row.findViewById<SigapIconView>(R.id.check_icon).apply { this.icon = icon; setTextColor(sigapColor(tint)) }
        row.findViewById<TextView>(R.id.check_text).setText(text)
    }

    private fun render() {
        val loc = kind == PermissionKind.Location
        findViewById<View>(R.id.perm_toolbar).isVisible = denied
        findViewById<View>(R.id.perm_explain).isVisible = !denied
        findViewById<View>(R.id.perm_denied).isVisible = denied
        findViewById<View>(R.id.perm_continue).isVisible = !denied
        findViewById<View>(R.id.perm_open_settings).isVisible = denied
        findViewById<TextView>(R.id.perm_later_note).isVisible = !denied
        findViewById<SigapButton>(R.id.perm_later).setText(if (denied) R.string.denied_continue else R.string.perm_later)
        if (!denied) {
            findViewById<TextView>(R.id.perm_step).apply { isVisible = step > 0; text = getString(R.string.perm_step, step, PERMISSION_STEPS) }
            findViewById<SigapIconView>(R.id.perm_badge).icon = if (loc) "location_on" else "photo_camera"
            findViewById<TextView>(R.id.perm_title).setText(if (loc) R.string.perm_loc_title else R.string.perm_cam_title)
            findViewById<TextView>(R.id.perm_body).setText(if (loc) R.string.perm_loc_body else R.string.perm_cam_body)
            if (loc) {
                point(R.id.perm_point_1, "schedule", R.string.perm_loc_p1, R.string.perm_loc_p1_body)
                point(R.id.perm_point_2, "visibility_off", R.string.perm_loc_p2, R.string.perm_loc_p2_body)
                point(R.id.perm_point_3, "settings", R.string.perm_loc_p3, R.string.perm_loc_p3_body)
            } else {
                point(R.id.perm_point_1, "touch_app", R.string.perm_cam_p1, R.string.perm_cam_p1_body)
                point(R.id.perm_point_2, "send", R.string.perm_cam_p2, R.string.perm_cam_p2_body)
                point(R.id.perm_point_3, "image", R.string.perm_cam_p3, R.string.perm_cam_p3_body)
            }
            findViewById<TextView>(R.id.perm_later_note).setText(if (loc) R.string.perm_loc_later else R.string.perm_cam_later)
        } else {
            findViewById<SigapIconView>(R.id.denied_badge).icon = if (loc) "location_off" else "no_photography"
            findViewById<TextView>(R.id.denied_title).setText(if (loc) R.string.denied_loc_title else R.string.denied_cam_title)
            findViewById<TextView>(R.id.denied_body).setText(if (loc) R.string.denied_loc_body else R.string.denied_cam_body)
            val works = if (loc) listOf(R.string.denied_loc_w1, R.string.denied_loc_w2, R.string.denied_loc_w3) else listOf(R.string.denied_cam_w1, R.string.denied_cam_w2, R.string.denied_cam_w3)
            val blocked = if (loc) listOf(R.string.denied_loc_b1, R.string.denied_loc_b2, R.string.denied_loc_b3) else listOf(R.string.denied_cam_b1)
            listOf(R.id.denied_works_1, R.id.denied_works_2, R.id.denied_works_3).forEachIndexed { i, id -> check(id, works.getOrNull(i), "check_circle", DsR.color.sigap_success) }
            listOf(R.id.denied_blocked_1, R.id.denied_blocked_2, R.id.denied_blocked_3).forEachIndexed { i, id -> check(id, blocked.getOrNull(i), "remove_circle_outline", DsR.color.sigap_ink_3) }
            findViewById<TextView>(R.id.denied_steps).setText(if (loc) R.string.denied_loc_steps else R.string.denied_cam_steps)
        }
    }

    companion object {
        const val EXTRA_KIND = "kind"
        const val EXTRA_STEP = "step"
        const val EXTRA_ONBOARDING = "onboarding"
        private const val KEY_DENIED = "denied"

        fun intent(context: Context, kind: PermissionKind, step: Int = 0, onboarding: Boolean = false): Intent =
            Intent(context, PermissionActivity::class.java)
                .putExtra(EXTRA_KIND, kind.name)
                .putExtra(EXTRA_STEP, step)
                .putExtra(EXTRA_ONBOARDING, onboarding)
    }
}
