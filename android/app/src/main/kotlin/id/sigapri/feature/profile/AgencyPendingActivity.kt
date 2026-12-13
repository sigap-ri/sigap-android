package id.sigapri.feature.profile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.appbar.MaterialToolbar
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.designsystem.model.AuditKind
import id.sigapri.designsystem.view.OfficialBadgeView
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.bindAudit
import id.sigapri.designsystem.view.docNote
import id.sigapri.designsystem.view.setSigapNavigation
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import id.sigapri.designsystem.R as DsR

/** "Pengajuan sedang diperiksa" (agency-apply.jsx `AgencyPendingScreen`; padanan Compose). */
@AndroidEntryPoint
class AgencyPendingActivity : AppCompatActivity() {
    private val vm: AgencyPendingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_agency_pending)
        findViewById<View>(R.id.pending_root).padSystemBars()
        findViewById<MaterialToolbar>(R.id.pending_toolbar).apply {
            setSigapNavigation("close") { finish() }
            navigationContentDescription = getString(DsR.string.sigap_close)
        }
        val content = findViewById<LinearLayout>(R.id.pending_content)
        content.docNote(getString(R.string.agency_pending_note))
        content.addView(
            SigapButton.create(this, DsR.style.Widget_Sigap_Button_Secondary).apply {
                text = getString(R.string.help_title)
                setSymbol("menu_book")
                setOnClickListener { startActivity(Screens.help(this@AgencyPendingActivity)) }
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT),
        )
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.status.collect { status ->
                    findViewById<View>(R.id.pending_card).visibility = if (status != null) View.VISIBLE else View.GONE
                    status ?: return@collect
                    findViewById<OfficialBadgeView>(R.id.pending_badge).bind(status.agency, small = true)
                    findViewById<View>(R.id.pending_sent).bindAudit(
                        getString(R.string.agency_pending_you, SUBMITTED.format(status.submittedAt)), getString(R.string.agency_pending_sent),
                        AuditKind.Update, official = false, reason = null, time = null, last = false,
                    )
                    val eta = runCatching { ETA.format(LocalDate.parse(status.etaDate)) }.getOrDefault(status.etaDate)
                    findViewById<View>(R.id.pending_review).bindAudit(
                        getString(R.string.agency_pending_admin, eta), getString(R.string.agency_pending_review),
                        AuditKind.Status, official = false, reason = null, time = null, last = true,
                    )
                }
            }
        }
    }

    companion object {
        private val SUBMITTED = DateTimeFormatter.ofPattern("d MMM yyyy, HH.mm", Locale.forLanguageTag("id-ID")).withZone(SigapFormat.WIB)
        private val ETA = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"))

        fun intent(context: Context): Intent = Intent(context, AgencyPendingActivity::class.java)
    }
}
