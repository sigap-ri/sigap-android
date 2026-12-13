package id.sigapri.feature.profile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.chip.ChipGroup
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.designsystem.view.CategoryChipView
import id.sigapri.designsystem.view.OfficialBadgeView
import id.sigapri.designsystem.view.RadioOptionView
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.SigapIconView
import id.sigapri.designsystem.view.SigapTextField
import id.sigapri.designsystem.view.SwitchRowView
import id.sigapri.designsystem.view.docNote
import id.sigapri.designsystem.view.docPoint
import id.sigapri.designsystem.view.roundedBg
import id.sigapri.designsystem.view.setSigapNavigation
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.designsystem.view.sigapSnackbar
import id.sigapri.ui.categoryText
import id.sigapri.ui.key
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import kotlinx.coroutines.launch
import id.sigapri.designsystem.R as DsR

/**
 * Pengajuan akun instansi tiga langkah (agency-apply.jsx; padanan `AgencyApplyScreen` Compose). Surat tugas dipilih
 * lewat Storage Access Framework (`OpenDocument`, Activity Result API — S3 [T2]); dibaca di Dispatchers.IO di ViewModel.
 */
@AndroidEntryPoint
class AgencyApplyActivity : AppCompatActivity() {
    private val vm: AgencyViewModel by viewModels()
    private var shownStep = -1
    private val agencyOptions = mutableListOf<RadioOptionView>()

    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            var name = uri.lastPathSegment.orEmpty()
            var size = 0L
            runCatching {
                contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                    if (c.moveToFirst()) { name = c.getString(0) ?: name; size = c.getLong(1) }
                }
            }
            vm.setDocument(uri, AgencyDocument(name, size))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_agency_apply)
        findViewById<View>(R.id.agency_root).padSystemBars(ime = true)
        findViewById<MaterialToolbar>(R.id.agency_toolbar).setSigapNavigation { back() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) { override fun handleOnBackPressed() = back() })

        val list = findViewById<LinearLayout>(R.id.agency_list)
        vm.agencies.forEach { a -> RadioOptionView(this).apply { bind(a); setOnClickListener { vm.setAgency(a) } }.also { list.addView(it); agencyOptions += it } }
        val chips = findViewById<ChipGroup>(R.id.agency_scopes)
        vm.scopes.forEach { k -> chips.addView(CategoryChipView(this).apply { text = categoryText(k); setCategory(k.key); tag = k; setOnClickListener { vm.toggleScope(k) } }) }
        findViewById<SigapTextField>(R.id.agency_email).doAfterTextChanged(vm::setEmail)
        findViewById<SigapTextField>(R.id.agency_nip).doAfterTextChanged(vm::setEmployeeId)
        findViewById<View>(R.id.agency_doc).setOnClickListener {
            if (vm.state.value.document != null) vm.removeDocument() else picker.launch(arrayOf("application/pdf", "image/*"))
        }
        findViewById<LinearLayout>(R.id.agency_doc_note).docNote(getString(R.string.agency_doc_note), "lock")
        findViewById<SwitchRowView>(R.id.agency_agree).apply {
            bind(getString(R.string.agency_agree), getString(R.string.agency_agree_desc))
            onCheckedChange = vm::setAgree
        }
        findViewById<View>(R.id.agency_next).setOnClickListener { vm.next { u -> contentResolver.openInputStream(u)?.use { it.readBytes() } } }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.state.collect { render(it) } }
                launch { vm.messages.collect { findViewById<View>(R.id.agency_root).sigapSnackbar(it.format(resources)) } }
                launch { vm.submitted.collect { startActivity(Screens.agencyPending(this@AgencyApplyActivity)); finish() } }
            }
        }
    }

    private fun back() { if (!vm.back()) finish() }

    private fun render(s: AgencyFormState) {
        val toolbar = findViewById<MaterialToolbar>(R.id.agency_toolbar)
        toolbar.setSigapNavigation(if (s.step == 0) "close" else "arrow_back") { back() }
        toolbar.navigationContentDescription = getString(if (s.step == 0) DsR.string.sigap_close else DsR.string.sigap_back)
        val header = findViewById<View>(R.id.agency_header)
        val bar = header.findViewById<LinearLayout>(R.id.step_bar)
        if (bar.childCount == 0) repeat(AgencyFormState.STEPS) { bar.addView(View(this), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)) }
        for (i in 0 until bar.childCount) {
            bar.getChildAt(i).background = roundedBg(sigapColor(if (i <= s.step) DsR.color.sigap_brand_800 else DsR.color.sigap_line), resources.getDimension(DsR.dimen.sigap_radius_xs))
        }
        header.findViewById<TextView>(R.id.step_label).text = getString(R.string.perm_step, s.step + 1, AgencyFormState.STEPS)
        header.findViewById<TextView>(R.id.step_title).setText(
            when (s.step) { 0 -> R.string.agency_step1_title; 1 -> R.string.agency_step2_title; else -> R.string.agency_step3_title },
        )
        header.findViewById<TextView>(R.id.step_body).apply {
            isVisible = s.step < 2
            setText(if (s.step == 0) R.string.agency_step1_body else R.string.agency_step2_body)
        }
        findViewById<View>(R.id.agency_step1).isVisible = s.step == 0
        findViewById<View>(R.id.agency_step2).isVisible = s.step == 1
        findViewById<View>(R.id.agency_step3).isVisible = s.step == 2
        if (s.step != shownStep) { shownStep = s.step; findViewById<View>(R.id.agency_scroll).scrollTo(0, 0) }

        // Langkah 1.
        agencyOptions.forEachIndexed { i, v -> v.isChecked = vm.agencies[i] == s.agency }
        val chips = findViewById<ChipGroup>(R.id.agency_scopes)
        for (i in 0 until chips.childCount) (chips.getChildAt(i) as CategoryChipView).apply { isChecked = tag in s.scopes }
        val scopeLabels = vm.scopes.filter { it in s.scopes }.joinToString(", ") { categoryText(it) }
        findViewById<TextView>(R.id.agency_scope_note).text =
            if (s.scopes.isNotEmpty()) getString(R.string.agency_scope_selected, scopeLabels) else getString(R.string.agency_scope_none)

        // Langkah 2.
        findViewById<SigapTextField>(R.id.agency_email).apply {
            text = s.email
            setError(if (s.email.isNotBlank() && !s.emailOk) getString(R.string.agency_email_error) else null)
            setHelper(if (s.emailOk) getString(R.string.agency_email_helper) else null)
        }
        val done = s.document != null
        findViewById<View>(R.id.agency_doc).background = roundedBg(
            sigapColor(if (done) DsR.color.sigap_brand_50 else DsR.color.sigap_white), resources.getDimension(DsR.dimen.sigap_radius_md),
            sigapColor(if (done) DsR.color.sigap_brand_200 else DsR.color.sigap_line_strong), (1.5f * resources.displayMetrics.density).toInt(), dash = 5f,
        )
        findViewById<SigapIconView>(R.id.agency_doc_icon).apply {
            icon = if (done) "check_circle" else "upload_file"
            filled = done
            setTextColor(sigapColor(if (done) DsR.color.sigap_success else DsR.color.sigap_brand_800))
        }
        findViewById<TextView>(R.id.agency_doc_hint).text =
            s.document?.let { "${it.name}${getString(DsR.string.sigap_meta_separator)}${fileSize(it.bytes)}" } ?: getString(R.string.agency_doc_hint)
        findViewById<View>(R.id.agency_doc_close).isVisible = done

        // Langkah 3.
        if (s.step == 2) {
            val summary = findViewById<LinearLayout>(R.id.agency_summary)
            summary.removeAllViews()
            listOf(
                getString(R.string.agency_agency) to s.agency,
                getString(R.string.agency_summary_scope) to scopeLabels,
                getString(R.string.agency_email) to s.email,
                getString(R.string.agency_summary_nip) to s.employeeId,
                getString(R.string.agency_summary_doc) to (s.document?.name ?: getString(R.string.agency_summary_no_doc)),
            ).forEach { (k, v) ->
                summary.addView(layoutInflater.inflate(R.layout.item_summary_row, summary, false).apply {
                    findViewById<TextView>(R.id.summary_label).text = k
                    findViewById<TextView>(R.id.summary_value).text = v
                })
            }
            val can = findViewById<LinearLayout>(R.id.agency_can)
            while (can.childCount > 1) can.removeViewAt(1)
            can.docPoint("edit_note", getString(R.string.agency_can_update), getString(R.string.agency_can_update_body, s.agency), topDp = 10f)
            can.docPoint("swap_vert", getString(R.string.agency_can_status), getString(R.string.agency_can_status_body), topDp = 10f)
            can.docPoint("call_split", getString(R.string.agency_can_split), getString(R.string.agency_can_split_body), topDp = 10f)
            findViewById<SwitchRowView>(R.id.agency_agree).isChecked = s.agree
            findViewById<OfficialBadgeView>(R.id.agency_badge).bind(s.agency, small = true)
        }

        findViewById<SigapButton>(R.id.agency_next).apply {
            text = getString(if (s.step == 2) R.string.agency_submit else R.string.onboarding_next)
            setSymbol(if (s.step == 2) "send" else null)
            isEnabled = s.canNext
        }
    }


    companion object {
        fun intent(context: Context): Intent = Intent(context, AgencyApplyActivity::class.java)
    }
}
