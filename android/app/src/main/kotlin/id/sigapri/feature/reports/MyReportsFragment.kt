package id.sigapri.feature.reports

import id.sigapri.ui.main.tabBottomClearance
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.fragment.app.setFragmentResult
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayout
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.model.PhotoUploadState
import id.sigapri.designsystem.view.EmptyStateView
import id.sigapri.designsystem.view.InfoNoteView
import id.sigapri.designsystem.view.MyReportCardData
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.SigapSheetFragment
import id.sigapri.designsystem.view.SigapTextArea
import id.sigapri.designsystem.view.bindMyReportCard
import id.sigapri.designsystem.view.sigapSnackbar
import id.sigapri.ui.confirmDeletePhoto
import id.sigapri.ui.main.Screens
import id.sigapri.ui.main.TabFragment
import kotlinx.coroutines.launch
import javax.inject.Inject
import id.sigapri.designsystem.R as DsR

/**
 * Tab "Laporan Saya" (my-reports.jsx): status teks & foto per laporan, dikelompokkan
 * "Sedang diproses" / "Selesai diproses", tab penyaring status (TabLayout), banding sekali untuk laporan yang dihapus.
 * Fragment tab di MainActivity (S8 [T1]); daftar = RecyclerView multi-tipe (S5 [T1]).
 */
@AndroidEntryPoint
class MyReportsFragment : Fragment(R.layout.fragment_my_reports), TabFragment {
    @Inject lateinit var auth: AuthBackend

    private val vm: MyReportsViewModel by viewModels()
    private var filter = ReportFilter.All
    private var state: MyReportsUiState? = null
    private var navInset = 0
    private lateinit var adapter: ReportsAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        savedInstanceState?.getString(KEY_FILTER)?.let { name -> ReportFilter.entries.firstOrNull { it.name == name }?.let { filter = it } }
        adapter = ReportsAdapter(
            onOpenIncident = { startActivity(Screens.incident(requireContext(), it)) },
            onDispute = { startActivity(Screens.incident(requireContext(), it, categorySheet = true)) },
            onModerationInfo = { startActivity(Screens.rules(requireContext())) },
            onAppeal = { id -> AppealSheet.of(id).show(childFragmentManager, AppealSheet.TAG) },
            onDeletePhoto = { id -> requireContext().confirmDeletePhoto { vm.deletePhoto(id) } },
        )
        val list = view.findViewById<RecyclerView>(R.id.reports_list)
        list.layoutManager = LinearLayoutManager(requireContext())
        list.adapter = adapter
        list.itemAnimator?.changeDuration = resources.getInteger(DsR.integer.sigap_dur_medium).toLong()

        val tabs = view.findViewById<TabLayout>(R.id.reports_tabs)
        ReportFilter.entries.forEach { tabs.addTab(tabs.newTab().setTag(it)) }
        tabs.getTabAt(filter.ordinal)?.select()
        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                filter = tab.tag as ReportFilter
                state?.let(::render)
                list.scrollToPosition(0)
            }
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })

        val top = view.findViewById<View>(R.id.reports_top)
        ViewCompat.setOnApplyWindowInsetsListener(view) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            navInset = bars.bottom
            top.updatePadding(top = bars.top)
            updateListPadding()
            insets
        }
        top.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateListPadding() }

        childFragmentManager.setFragmentResultListener(AppealSheet.REQUEST, viewLifecycleOwner) { _, r ->
            val id = r.getString(AppealSheet.KEY_ID) ?: return@setFragmentResultListener
            val text = r.getString(AppealSheet.KEY_TEXT).orEmpty()
            viewLifecycleOwner.lifecycleScope.launch { vm.appeal(id, text) }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.state.collect { render(it) } }
                launch {
                    vm.messages.collect { m ->
                        view.sigapSnackbar(m.format(resources), bottomMarginPx = resources.getDimensionPixelSize(DsR.dimen.sigap_layout_snackbar_above_nav) + navInset)
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_FILTER, filter.name)
    }

    override fun onReselected() {
        view?.findViewById<RecyclerView>(R.id.reports_list)?.smoothScrollToPosition(0)
    }

    private fun updateListPadding() {
        val v = view ?: return
        val top = v.findViewById<View>(R.id.reports_top).height
        val bottom = resources.tabBottomClearance(navInset)
        v.findViewById<View>(R.id.reports_list).updatePadding(top = top, bottom = bottom)
        v.findViewById<View>(R.id.reports_empty).updatePadding(top = top, bottom = bottom)
    }

    private fun render(s: MyReportsUiState) {
        val v = view ?: return
        state = s
        val ctx = requireContext()
        val tabs = v.findViewById<TabLayout>(R.id.reports_tabs)
        tabs.isVisible = s.loaded && s.reports.isNotEmpty()
        val labels = mapOf(
            ReportFilter.All to getString(R.string.reports_filter_all),
            ReportFilter.Processing to getString(R.string.reports_processing),
            ReportFilter.Done to getString(R.string.reports_filter_done),
        )
        // Angka hanya bila ada isinya (tidak menampilkan "0").
        ReportFilter.entries.forEachIndexed { i, f ->
            val n = s.inFilter(f).size
            tabs.getTabAt(i)?.text = if (n > 0) labels.getValue(f) + " " + n else labels.getValue(f)
        }

        val empty = s.loaded && s.reports.isEmpty()
        v.findViewById<View>(R.id.reports_empty).isVisible = empty
        v.findViewById<View>(R.id.reports_list).isVisible = s.loaded && !empty
        if (empty) {
            v.findViewById<EmptyStateView>(R.id.reports_empty_state).bind(
                title = getString(R.string.reports_empty_title),
                icon = "assignment",
                body = getString(R.string.reports_empty_body),
                primaryLabel = getString(R.string.reports_empty_action),
                onPrimary = {
                    val signedIn = auth.session.value != null
                    startActivity(if (signedIn) Screens.report(ctx) else Screens.login(ctx, Screens.LOGIN_NEXT_REPORT))
                },
            )
            v.findViewById<InfoNoteView>(R.id.reports_empty_note).bind("schedule_send", getString(R.string.reports_empty_note))
        }

        val rows = buildList {
            // Penjelasan teks vs foto hanya relevan selama masih ada foto yang diunggah (V84).
            if (s.reports.any { r -> r.photos.any { it.state != PhotoUploadState.DONE } }) add(ReportRow.Note(getString(R.string.reports_note)))
            fun cards(list: List<id.sigapri.core.model.OwnReport>) = list.forEach { add(ReportRow.Card(it.id, it.incidentId, ctx.ownReportCard(it, s.now))) }
            if (filter == ReportFilter.All) {
                if (s.processing.isNotEmpty()) { add(ReportRow.Head(getString(R.string.reports_processing), getString(R.string.reports_count, s.processing.size))); cards(s.processing) }
                if (s.done.isNotEmpty()) { add(ReportRow.Head(getString(R.string.reports_done), getString(R.string.reports_count, s.done.size))); cards(s.done) }
            } else {
                val list = s.inFilter(filter)
                if (list.isEmpty()) add(ReportRow.Empty(getString(R.string.reports_filter_empty)))
                cards(list)
            }
        }
        adapter.submitList(rows)
    }

    companion object {
        private const val KEY_FILTER = "filter"
    }
}

/** Baris daftar Laporan Saya. */
sealed interface ReportRow {
    data class Note(val text: String) : ReportRow
    data class Head(val title: String, val count: String) : ReportRow
    data class Empty(val text: String) : ReportRow
    data class Card(val id: String, val incidentId: String?, val data: MyReportCardData) : ReportRow
}

/** Adapter multi-tipe (S5 [T1] + [T2] `getItemViewType`; klik lewat lambda). */
class ReportsAdapter(
    private val onOpenIncident: (String) -> Unit,
    private val onDispute: (String) -> Unit,
    private val onModerationInfo: () -> Unit,
    private val onAppeal: (String) -> Unit,
    private val onDeletePhoto: (String) -> Unit,
) : ListAdapter<ReportRow, ReportsAdapter.Holder>(DIFF) {
    class Holder(view: View) : RecyclerView.ViewHolder(view)

    override fun getItemViewType(position: Int) = when (getItem(position)) {
        is ReportRow.Note -> R.layout.item_note_row
        is ReportRow.Head -> R.layout.item_group_head
        is ReportRow.Empty -> R.layout.item_empty_text
        is ReportRow.Card -> R.layout.item_my_report
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(LayoutInflater.from(parent.context).inflate(viewType, parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val v = holder.itemView
        when (val row = getItem(position)) {
            is ReportRow.Note -> v.findViewById<InfoNoteView>(R.id.note).bind("info", row.text)
            is ReportRow.Head -> {
                v.findViewById<TextView>(R.id.group_title).text = row.title
                v.findViewById<TextView>(R.id.group_count).text = row.count
            }
            is ReportRow.Empty -> v.findViewById<TextView>(R.id.empty_text).text = row.text
            is ReportRow.Card -> v.findViewById<View>(DsR.id.sigap_my_report).bindMyReportCard(
                row.data,
                onOpenIncident = { row.incidentId?.let(onOpenIncident) },
                onDisputeCategory = { row.incidentId?.let(onDispute) },
                onModerationInfo = onModerationInfo,
                onAppeal = { onAppeal(row.id) },
                onDeletePhoto = onDeletePhoto,
            )
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ReportRow>() {
            override fun areItemsTheSame(a: ReportRow, b: ReportRow) = when {
                a is ReportRow.Card && b is ReportRow.Card -> a.id == b.id
                a is ReportRow.Head && b is ReportRow.Head -> a.title == b.title
                else -> a::class == b::class
            }
            override fun areContentsTheSame(a: ReportRow, b: ReportRow) = a == b
        }
    }
}

/** Sheet "Ajukan banding" (my-reports.jsx): alasan 10–400 karakter. Hasil lewat Fragment Result [REQUEST]. */
class AppealSheet : SigapSheetFragment() {
    override val contentLayout = R.layout.sheet_appeal
    override val sheetTitle get() = getString(R.string.appeal_title)

    override fun onSheetCreated(view: View, savedInstanceState: Bundle?) {
        val text = view.findViewById<SigapTextArea>(R.id.appeal_text)
        val submit = view.findViewById<SigapButton>(R.id.appeal_submit)
        text.doAfterTextChanged { submit.isEnabled = it.trim().length >= MyReportsViewModel.APPEAL_MIN }
        view.findViewById<View>(R.id.appeal_cancel).setOnClickListener { dismiss() }
        submit.setOnClickListener {
            setFragmentResult(REQUEST, bundleOf(KEY_ID to requireArguments().getString(KEY_ID), KEY_TEXT to text.text.trim()))
            dismiss()
        }
    }

    companion object {
        const val TAG = "appeal"
        const val REQUEST = "appeal"
        const val KEY_ID = "id"
        const val KEY_TEXT = "text"
        fun of(reportId: String) = AppealSheet().apply { arguments = bundleOf(KEY_ID to reportId) }
    }
}
