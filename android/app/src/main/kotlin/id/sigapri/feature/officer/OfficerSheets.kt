package id.sigapri.feature.officer

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.setFragmentResult
import com.google.android.material.chip.ChipGroup
import id.sigapri.R
import id.sigapri.core.data.remote.OfficerRules
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.IncidentStatus
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.view.CategoryChipView
import id.sigapri.designsystem.view.CategoryGlyphView
import id.sigapri.designsystem.view.CheckRowView
import id.sigapri.designsystem.view.InfoNoteView
import id.sigapri.designsystem.view.RadioOptionView
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.SigapSheetFragment
import id.sigapri.designsystem.view.SigapTextArea
import id.sigapri.designsystem.view.asRadioGroup
import id.sigapri.ui.key
import id.sigapri.designsystem.R as DsR

/** Opsi status untuk petugas (officer.jsx `OFFICER_STATUS`) — "Belum terkonfirmasi" hanya dari sistem. */
private val OFFICER_STATUSES = listOf(
    Triple(IncidentStatus.ACTIVE, R.string.officer_status_active_desc, listOf(R.string.officer_reason_active_1, R.string.officer_reason_active_2)),
    Triple(
        IncidentStatus.MONITORING,
        R.string.officer_status_monitoring_desc,
        listOf(R.string.officer_reason_monitoring_1, R.string.officer_reason_monitoring_2, R.string.officer_reason_monitoring_3),
    ),
    Triple(
        IncidentStatus.RESOLVED,
        R.string.officer_status_resolved_desc,
        listOf(R.string.officer_reason_resolved_1, R.string.officer_reason_resolved_2, R.string.officer_reason_resolved_3),
    ),
)

/**
 * "Ubah status kejadian" (officer.jsx `StatusSheet`). Hasil lewat Fragment Result [REQUEST]: [KEY_STATUS] + [KEY_REASON].
 * [T2] mirip: Fragment (MATERI_MTS.md S8).
 */
class StatusSheet : SigapSheetFragment() {
    override val contentLayout = R.layout.sheet_officer_status
    override val sheetTitle get() = getString(R.string.officer_status_title)
    private lateinit var selected: IncidentStatus

    override fun onSheetCreated(view: View, savedInstanceState: Bundle?) {
        val a = requireArguments()
        val current = IncidentStatus.valueOf(a.getString(ARG_CURRENT)!!)
        val category = CategoryKey.entries[a.getInt(ARG_CATEGORY)]
        selected = savedInstanceState?.getString(STATE_SELECTED)?.let(IncidentStatus::valueOf)
            ?: if (current == IncidentStatus.ACTIVE) IncidentStatus.MONITORING else current
        view.findViewById<TextView>(R.id.status_incident).text = a.getString(ARG_TITLE)
        val reason = view.findViewById<SigapTextArea>(R.id.status_reason)
        val save = view.findViewById<SigapButton>(R.id.status_save)
        val chips = view.findViewById<ChipGroup>(R.id.status_reasons)
        val resolvedNote = view.findViewById<InfoNoteView>(R.id.status_resolved_note)
        resolvedNote.bind("info", getString(R.string.officer_resolved_note))
        fun refresh() {
            save.isEnabled = selected != current && reason.text.trim().length >= OfficerRules.REASON_MIN
            resolvedNote.isVisible = selected == IncidentStatus.RESOLVED
        }
        fun renderChips() {
            chips.removeAllViews()
            OFFICER_STATUSES.firstOrNull { it.first == selected }?.third?.forEach { r ->
                val text = getString(r)
                chips.addView(CategoryChipView(requireContext()).apply {
                    this.text = text
                    isChecked = reason.text == text
                    setOnClickListener { reason.text = text; isChecked = true; refresh() }
                })
            }
        }
        val box = view.findViewById<LinearLayout>(R.id.status_options)
        val options = OFFICER_STATUSES.map { (status, desc, _) ->
            RadioOptionView(requireContext()).apply {
                val label = getString(status.key.labelRes) + if (status == current) getString(R.string.officer_status_current) else ""
                bind(label, getString(desc))
                setTrailing(CategoryGlyphView(requireContext()).apply {
                    val s = resources.getDimensionPixelSize(DsR.dimen.sigap_layout_detail_glyph)
                    layoutParams = LinearLayout.LayoutParams(s, s)
                    bind(category, status.key)
                })
                box.addView(this, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = resources.getDimensionPixelSize(DsR.dimen.sigap_space_3)
                })
            }
        }
        options.asRadioGroup(OFFICER_STATUSES.indexOfFirst { it.first == selected }) { i ->
            selected = OFFICER_STATUSES[i].first
            reason.text = ""
            renderChips()
            refresh()
        }
        reason.doAfterTextChanged { refresh() }
        renderChips()
        refresh()
        view.findViewById<View>(R.id.status_cancel).setOnClickListener { dismiss() }
        save.setOnClickListener {
            setFragmentResult(REQUEST, bundleOf(KEY_STATUS to selected.name, KEY_REASON to reason.text.trim()))
            dismiss()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::selected.isInitialized) outState.putString(STATE_SELECTED, selected.name)
    }

    companion object {
        const val TAG = "status"
        const val REQUEST = "officer_status"
        const val KEY_STATUS = "status"
        const val KEY_REASON = "reason"
        private const val ARG_CURRENT = "current"
        private const val ARG_CATEGORY = "category"
        private const val ARG_TITLE = "title"
        private const val STATE_SELECTED = "selected"

        fun of(current: IncidentStatus, category: CategoryKey, title: String) = StatusSheet().apply {
            arguments = bundleOf(ARG_CURRENT to current.name, ARG_CATEGORY to category.ordinal, ARG_TITLE to title)
        }
    }
}

/** Satu laporan untuk [SplitSheet]. */
data class SplitItem(val id: String, val title: String, val body: String)

/**
 * "Pisahkan laporan" (officer.jsx `SplitSheet`). Hasil lewat Fragment Result [REQUEST]: [KEY_IDS] + [KEY_REASON].
 */
class SplitSheet : SigapSheetFragment() {
    override val contentLayout = R.layout.sheet_officer_split
    override val sheetTitle get() = getString(R.string.officer_split_title)
    private val picked = linkedSetOf<String>()

    override fun onSheetCreated(view: View, savedInstanceState: Bundle?) {
        savedInstanceState?.getStringArrayList(STATE_PICKED)?.let { picked.addAll(it) }
        val a = requireArguments()
        val ids = a.getStringArrayList(ARG_IDS).orEmpty()
        val titles = a.getStringArrayList(ARG_TITLES).orEmpty()
        val bodies = a.getStringArrayList(ARG_BODIES).orEmpty()
        val items = ids.indices.map { SplitItem(ids[it], titles[it], bodies[it]) }
        val reason = view.findViewById<SigapTextArea>(R.id.split_reason)
        val confirm = view.findViewById<SigapButton>(R.id.split_confirm)
        fun refresh() { confirm.isEnabled = picked.isNotEmpty() && reason.text.trim().length >= OfficerRules.REASON_MIN }
        val box = view.findViewById<LinearLayout>(R.id.split_reports)
        items.forEachIndexed { i, r ->
            box.addView(CheckRowView(requireContext()).apply {
                bind(r.title, r.body, divider = i > 0)
                isChecked = r.id in picked
                onCheckedChange = { on -> if (on) picked += r.id else picked -= r.id; refresh() }
            })
        }
        box.clipToOutline = true
        reason.doAfterTextChanged { refresh() }
        refresh()
        view.findViewById<View>(R.id.split_cancel).setOnClickListener { dismiss() }
        confirm.setOnClickListener {
            val ids = items.map { it.id }.filter { it in picked }
            setFragmentResult(REQUEST, bundleOf(KEY_IDS to ArrayList(ids), KEY_REASON to reason.text.trim()))
            dismiss()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(STATE_PICKED, ArrayList(picked))
    }

    companion object {
        const val TAG = "split"
        const val REQUEST = "officer_split"
        const val KEY_IDS = "ids"
        const val KEY_REASON = "reason"
        private const val ARG_IDS = "ids"
        private const val ARG_TITLES = "titles"
        private const val ARG_BODIES = "bodies"
        private const val STATE_PICKED = "picked"

        fun of(context: android.content.Context, reports: List<id.sigapri.core.model.PublicReport>) = SplitSheet().apply {
            val sep = context.getString(DsR.string.sigap_meta_separator)
            arguments = bundleOf(
                ARG_IDS to ArrayList(reports.map { it.id }),
                ARG_TITLES to ArrayList(reports.map { it.displayName + sep + SigapFormat.clock(it.reportedAt) }),
                ARG_BODIES to ArrayList(reports.map { it.text }),
            )
        }
    }
}
