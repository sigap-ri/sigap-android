package id.sigapri.feature.officer

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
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
import id.sigapri.core.data.remote.OfficerRules
import id.sigapri.core.format.SigapFormat
import id.sigapri.designsystem.view.CategoryGlyphView
import id.sigapri.designsystem.view.SigapTextArea
import id.sigapri.designsystem.view.SigapTextField
import id.sigapri.designsystem.view.StatusChipView
import id.sigapri.designsystem.view.SwitchRowView
import id.sigapri.designsystem.view.bindOfficerBar
import id.sigapri.designsystem.view.bindOfficialNotice
import id.sigapri.designsystem.view.setSigapNavigation
import id.sigapri.designsystem.view.sigapSnackbar
import id.sigapri.ui.key
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import id.sigapri.designsystem.R as DsR

/**
 * "Tulis Update Resmi" (officer.jsx `OfficialUpdateForm`; padanan `OfficialUpdateScreen`): pratinjau untuk warga sebelum
 * terbit. Terbit → `setResult` berisi pesan untuk Snackbar Detail (S3 [T2] Activity Result).
 */
@AndroidEntryPoint
class OfficialUpdateActivity : AppCompatActivity() {
    private val vm: OfficialUpdateViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_official_update)
        findViewById<View>(R.id.upd_root).padSystemBars(ime = true)
        findViewById<MaterialToolbar>(R.id.upd_toolbar).apply {
            setSigapNavigation("close") { finish() }
            navigationContentDescription = getString(DsR.string.sigap_cancel)
        }
        findViewById<SigapTextArea>(R.id.upd_body).doAfterTextChanged(vm::setBody)
        findViewById<SigapTextField>(R.id.upd_source).doAfterTextChanged(vm::setSource)
        findViewById<SwitchRowView>(R.id.upd_notify).apply {
            bind(getString(R.string.officer_form_notify), getString(R.string.officer_form_notify_desc))
            onCheckedChange = vm::setNotify
        }
        findViewById<View>(R.id.upd_publish).setOnClickListener { vm.publish() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    combine(vm.incident, vm.officer, vm.draft, vm.publishingFlow) { i, o, d, p -> listOf(i, o, d, p) }.collect { (i, o, d, p) ->
                        render(i as id.sigapri.core.model.Incident?, o as id.sigapri.core.model.OfficerRole?, d as OfficialUpdateDraft, p as Boolean)
                    }
                }
                launch {
                    vm.published.collect { m ->
                        setResult(Activity.RESULT_OK, Intent().putExtra(Screens.EXTRA_MESSAGE, m.format(resources)))
                        finish()
                    }
                }
                launch { vm.messages.collect { findViewById<View>(R.id.upd_root).sigapSnackbar(it.format(resources)) } }
            }
        }
    }

    private fun render(i: id.sigapri.core.model.Incident?, o: id.sigapri.core.model.OfficerRole?, d: OfficialUpdateDraft, publishing: Boolean) {
        if (i != null) {
            findViewById<CategoryGlyphView>(R.id.upd_glyph).bind(i.canonicalCategory.key, i.status.key)
            findViewById<TextView>(R.id.upd_title).text = i.title
            findViewById<StatusChipView>(R.id.upd_status).bind(i.status.key)
            findViewById<TextView>(R.id.upd_reports).text = getString(R.string.officer_form_reports, i.reportCount)
        }
        if (o != null) {
            findViewById<View>(R.id.upd_officer).bindOfficerBar(o.agency, SigapFormat.shortName(o.officerName))
            findViewById<View>(R.id.upd_preview_section).isVisible = d.body.isNotBlank()
            if (d.body.isNotBlank()) findViewById<View>(R.id.upd_preview).bindOfficialNotice(o.agency, d.body, SigapFormat.clock(vm.now), null, null)
            findViewById<TextView>(R.id.upd_footer).text = getString(R.string.officer_form_footer, o.agency, SigapFormat.shortName(o.officerName))
        }
        findViewById<SwitchRowView>(R.id.upd_notify).isChecked = d.notify
        val short = d.body.trim().length < OfficerRules.UPDATE_MIN
        findViewById<View>(R.id.upd_publish).isEnabled = !publishing && !short
        findViewById<TextView>(R.id.upd_publish_hint).apply {
            isVisible = short && !publishing
            text = getString(R.string.officer_form_min_hint, OfficerRules.UPDATE_MIN - d.body.trim().length)
        }
    }

    companion object {
        fun intent(context: Context, incidentId: String): Intent =
            Intent(context, OfficialUpdateActivity::class.java).putExtra(OfficialUpdateViewModel.ARG_ID, incidentId)
    }
}
