package id.sigapri.mock

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.appbar.MaterialToolbar
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.designsystem.view.RadioOptionView
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.SwitchRowView
import id.sigapri.designsystem.view.asRadioGroup
import id.sigapri.designsystem.view.setSigapNavigation
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import id.sigapri.designsystem.R as DsR

/**
 * Menu debug varian mock versi XML (padanan `DebugMenuScreen` Compose): simulator jaringan, preset lokasi, skenario,
 * Laporan Saya, peran akun, notifikasi contoh. Bukan bagian design — alat pengembang (visual-diff V25).
 */
@AndroidEntryPoint
class DebugActivity : AppCompatActivity() {
    private val vm: DebugMenuViewModel by viewModels()
    private lateinit var box: LinearLayout

    private val pushPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) vm.sendSamplePush() }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_debug)
        findViewById<View>(R.id.debug_root).padSystemBars()
        findViewById<MaterialToolbar>(R.id.debug_toolbar).setSigapNavigation { finish() }
        box = findViewById(R.id.debug_content)

        heading("Simulator jaringan")
        radios(ConditionLabels.map { it.second }, ConditionLabels.indexOfFirst { it.first == vm.condition.value }) { vm.set(ConditionLabels[it].first) }
        heading("Lokasi pengguna")
        val preset = if (vm.currentLocation.value == null) LocationPreset.UNKNOWN else LocationPreset.FIXTURE
        radios(LocationPreset.entries.map { it.label to it.description }, preset.ordinal) { vm.setLocation(LocationPreset.entries[it]) }
        heading("Skenario")
        box.addView(SwitchRowView(this).apply {
            bind("Komentar Banjir Jl. Jatinegara Barat dibuka", "Matikan = ditutup sementara oleh moderator")
            isChecked = true
            onCheckedChange = { vm.setCommentsOpen(it) }
        })
        button("Tampilkan \"Masih terjadi?\"") { vm.stillHappeningId?.let { startActivity(Screens.stillHappening(this, it, reporter = false)) } }
        button("Tampilkan pengingat pelapor (tiap 3 jam)") { vm.stillHappeningId?.let { startActivity(Screens.stillHappening(this, it, reporter = true)) } }
        button("Tampilkan lagi petunjuk Detail") { vm.showTipAgain() }
        button("Hapus cache kejadian") { vm.clearCache() }
        heading("Laporan Saya")
        button("Sembunyikan sementara satu laporan") { vm.hideOneReport() }
        button("Kosongkan Laporan Saya") { vm.clearReports() }
        button("Isi ulang contoh Laporan Saya") { vm.reloadReports() }
        heading("Peran akun")
        radios(RoleLabels.map { it.second }, RoleLabels.indexOfFirst { it.first == vm.role.value }) { vm.setRole(RoleLabels[it].first) }
        heading("Notifikasi & akun")
        button("Kirim contoh notifikasi sistem") {
            val needs = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            if (needs) pushPermission.launch(Manifest.permission.POST_NOTIFICATIONS) else vm.sendSamplePush()
        }
        button("Tampilkan lagi onboarding & masuk") {
            vm.resetOnboarding {
                startActivity(Screens.onboarding(this))
                finish()
            }
        }
        button("Keluar akun") { vm.signOut() }
    }

    private fun heading(text: String) {
        box.addView(TextView(this).apply {
            setTextAppearance(DsR.style.TextAppearance_Sigap_TitleM)
            setTextColor(sigapColor(DsR.color.sigap_text_primary))
            this.text = text
            isAccessibilityHeading = true
            setPadding(0, resources.getDimensionPixelSize(DsR.dimen.sigap_space_2), 0, 0)
        })
    }

    private fun radios(items: List<Pair<String, String>>, selected: Int, onSelect: (Int) -> Unit) {
        items.map { (t, d) -> RadioOptionView(this).apply { bind(t, d) }.also { box.addView(it) } }.asRadioGroup(selected, onSelect)
    }

    private fun button(text: String, onClick: () -> Unit) {
        box.addView(
            SigapButton.create(this, DsR.style.Widget_Sigap_Button_Secondary).apply {
                this.text = text
                setOnClickListener { onClick() }
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT),
        )
    }

    companion object {
        fun intent(context: Context): Intent = Intent(context, DebugActivity::class.java)
    }
}
