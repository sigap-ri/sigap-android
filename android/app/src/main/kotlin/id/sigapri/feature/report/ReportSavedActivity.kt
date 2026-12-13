package id.sigapri.feature.report

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.appbar.MaterialToolbar
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.designsystem.view.SigapNav
import id.sigapri.designsystem.view.bindMyReportCard
import id.sigapri.designsystem.view.setSigapNavigation
import id.sigapri.feature.reports.ownReportCard
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import kotlinx.coroutines.launch
import id.sigapri.designsystem.R as DsR

/**
 * "Laporan tersimpan" (report-saved.jsx; padanan `ReportSavedScreen` Compose): tombol kirim tidak pernah gagal karena
 * jaringan — laporan sudah di HP. Kartu mengikuti outbox (status teks & foto berubah saat WorkManager berjalan).
 * Activity + Intent extra id laporan (S3 [T1]).
 */
@AndroidEntryPoint
class ReportSavedActivity : AppCompatActivity() {
    private val vm: ReportSavedViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report_saved)
        findViewById<View>(R.id.saved_root).padSystemBars()
        findViewById<MaterialToolbar>(R.id.saved_toolbar).apply {
            setSigapNavigation("close") { toTab(SigapNav.HOME) }
            navigationContentDescription = getString(DsR.string.sigap_close)
        }
        findViewById<View>(R.id.saved_my_reports).setOnClickListener { toTab(SigapNav.REPORTS) }
        findViewById<View>(R.id.saved_back).setOnClickListener { toTab(SigapNav.HOME) }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { s ->
                    val card = findViewById<View>(R.id.saved_card)
                    card.isVisible = s.report != null
                    s.report?.let { r -> card.bindMyReportCard(ownReportCard(r, s.now, highlight = false), {}, {}, {}, {}) }
                }
            }
        }
    }

    private fun toTab(key: String) {
        startActivity(Screens.tab(this, key))
        finish()
    }

    companion object {
        fun intent(context: Context, reportId: String): Intent =
            Intent(context, ReportSavedActivity::class.java).putExtra(ReportSavedViewModel.ARG_ID, reportId)
    }
}
