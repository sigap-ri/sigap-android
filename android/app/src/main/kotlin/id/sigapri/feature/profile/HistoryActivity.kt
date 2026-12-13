package id.sigapri.feature.profile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.util.Pair as UtilPair
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.chip.ChipGroup
import com.google.android.material.datepicker.MaterialDatePicker
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.Category
import id.sigapri.core.model.Incident
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.view.CategoryChipView
import id.sigapri.designsystem.view.CategoryGlyphView
import id.sigapri.designsystem.view.EmptyStateView
import id.sigapri.designsystem.view.InfoNoteView
import id.sigapri.designsystem.view.SymbolDrawable
import id.sigapri.designsystem.view.applySymbols
import id.sigapri.designsystem.view.setSigapNavigation
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.ui.categoryText
import id.sigapri.ui.key
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import id.sigapri.designsystem.R as DsR

/**
 * Riwayat kejadian selesai 90 hari (history.jsx; padanan `HistoryScreen` Compose): filter "Laporan saya", kategori, dan
 * rentang tanggal (MaterialDatePicker, komponen Date picker M3 — MATERI_MTS.md §3.2 [T2]). Daftar = RecyclerView (S5).
 */
@AndroidEntryPoint
class HistoryActivity : AppCompatActivity() {
    private val vm: HistoryViewModel by viewModels()
    private var mine = false
    private val cats = mutableSetOf<Category>()
    private var range: DateRange? = null
    private var state: HistoryUiState? = null
    private val adapter = HistoryAdapter(onOpen = { startActivity(Screens.incident(this, it.id)) }, onClear = { cats.clear(); mine = false; range = null; render() })

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)
        findViewById<View>(R.id.history_root).padSystemBars()
        savedInstanceState?.let { b ->
            mine = b.getBoolean(KEY_MINE)
            b.getStringArrayList(KEY_CATS)?.forEach { cats += Category.valueOf(it) }
            b.getLongArray(KEY_RANGE)?.let { range = DateRange(LocalDate.ofEpochDay(it[0]), LocalDate.ofEpochDay(it[1])) }
        }
        val toolbar = findViewById<MaterialToolbar>(R.id.history_toolbar)
        toolbar.setSigapNavigation { finish() }
        toolbar.inflateMenu(R.menu.menu_history)
        toolbar.menu.applySymbols(this, mapOf(R.id.action_range to "calendar_month"))
        toolbar.setOnMenuItemClickListener { pickRange(); true }
        findViewById<RecyclerView>(R.id.history_list).apply {
            layoutManager = LinearLayoutManager(this@HistoryActivity)
            adapter = this@HistoryActivity.adapter
        }
        supportFragmentManager.setFragmentResultListener(RANGE_TAG, this) { _, _ -> }
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { vm.state.collect { state = it; render() } } }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_MINE, mine)
        outState.putStringArrayList(KEY_CATS, ArrayList(cats.map { it.name }))
        range?.let { outState.putLongArray(KEY_RANGE, longArrayOf(it.from.toEpochDay(), it.to.toEpochDay())) }
    }

    private fun pickRange() {
        val r = range
        val picker = MaterialDatePicker.Builder.dateRangePicker()
            .setTitleText(R.string.history_pick_range)
            .apply { if (r != null) setSelection(UtilPair(r.from.millis(), r.to.millis())) }
            .build()
        picker.addOnPositiveButtonClickListener { sel ->
            val start = sel.first ?: return@addOnPositiveButtonClickListener
            val end = sel.second ?: start
            range = DateRange(start.toDate(), end.toDate())
            render()
        }
        picker.show(supportFragmentManager, RANGE_TAG)
    }

    private fun LocalDate.millis() = atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    private fun Long.toDate() = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

    private fun rangeLabel(r: DateRange): String {
        fun d(x: LocalDate) = SigapFormat.day(x.atStartOfDay(SigapFormat.WIB).toInstant())
        return if (r.from == r.to) d(r.from) else "${d(r.from)} – ${d(r.to)}"
    }

    private fun render() {
        val s = state ?: return
        val chips = findViewById<ChipGroup>(R.id.history_chips)
        chips.removeAllViews()
        range?.let { r ->
            chips.addView(CategoryChipView(this).apply { text = rangeLabel(r); setSymbol("calendar_month"); isChecked = true; setOnClickListener { range = null; render() } })
        }
        chips.addView(CategoryChipView(this).apply {
            text = getString(R.string.history_mine_filter); setSymbol("person"); isChecked = mine
            setOnClickListener { mine = !mine; render() }
        })
        HISTORY_CATEGORIES.forEach { k ->
            chips.addView(CategoryChipView(this).apply {
                text = categoryText(k); setCategory(k.key); isChecked = k in cats
                setOnClickListener { if (k in cats) cats -= k else cats += k; render() }
            })
        }
        val r = range
        val list = s.incidents.filter { i ->
            val day = (i.resolvedAt ?: i.lastActivityAt).atZone(SigapFormat.WIB).toLocalDate()
            (cats.isEmpty() || i.canonicalCategory in cats) && (!mine || i.viewerParticipated) &&
                (r == null || (!day.isBefore(r.from) && !day.isAfter(r.to)))
        }
        adapter.now = s.now
        adapter.submit(list, showEmpty = list.isEmpty() && !s.loading)
    }

    companion object {
        private const val KEY_MINE = "mine"
        private const val KEY_CATS = "cats"
        private const val KEY_RANGE = "range"
        private const val RANGE_TAG = "range"

        /** Urutan chip kategori Riwayat (history.jsx). */
        private val HISTORY_CATEGORIES = listOf(Category.FIRE, Category.FLOOD, Category.ROAD, Category.LANDSLIDE, Category.OTHER)

        fun intent(context: Context): Intent = Intent(context, HistoryActivity::class.java)
    }
}

/** Adapter Riwayat: catatan di atas, kartu, atau keadaan kosong (S5 [T1] + multi-tipe [T2]). */
class HistoryAdapter(private val onOpen: (Incident) -> Unit, private val onClear: () -> Unit) : RecyclerView.Adapter<HistoryAdapter.Holder>() {
    class Holder(view: View) : RecyclerView.ViewHolder(view)
    var now: Instant = Instant.now()
    private var items: List<Incident> = emptyList()
    private var empty = false

    @android.annotation.SuppressLint("NotifyDataSetChanged")
    fun submit(list: List<Incident>, showEmpty: Boolean) {
        items = list
        empty = showEmpty
        notifyDataSetChanged()
    }

    override fun getItemCount() = 1 + items.size + if (empty) 1 else 0

    override fun getItemViewType(position: Int) = when {
        position == 0 -> R.layout.item_note_row
        position <= items.size -> R.layout.item_history
        else -> R.layout.item_history_empty
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(LayoutInflater.from(parent.context).inflate(viewType, parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val v = holder.itemView
        val ctx = v.context
        when (getItemViewType(position)) {
            R.layout.item_note_row -> {
                v.setPadding(0, 0, 0, 0)
                v.findViewById<InfoNoteView>(R.id.note).bind("history", ctx.getString(R.string.history_note))
            }
            R.layout.item_history_empty -> v.findViewById<EmptyStateView>(R.id.hist_empty).bind(
                title = ctx.getString(R.string.history_empty_title),
                icon = "filter_alt_off",
                body = ctx.getString(R.string.history_empty_body),
                primaryLabel = ctx.getString(R.string.history_clear),
                onPrimary = onClear,
            )
            else -> {
                val i = items[position - 1]
                val sep = ctx.getString(DsR.string.sigap_meta_separator)
                val end = i.resolvedAt ?: i.lastActivityAt
                val duration = durationText(Duration.between(i.startedAt, end))
                v.findViewById<CategoryGlyphView>(R.id.hist_glyph).bind(i.canonicalCategory.key, StatusKey.Resolved)
                v.findViewById<TextView>(R.id.hist_title).text = ctx.categoryText(i.canonicalCategory) + sep + i.street
                v.findViewById<TextView>(R.id.hist_sub).text = i.areaShort + sep + historyPeriod(i.startedAt, end, now)
                v.findViewById<TextView>(R.id.hist_reports).text = ctx.getString(DsR.string.sigap_reports_count, i.reportCount)
                v.findViewById<TextView>(R.id.hist_mine).apply {
                    isVisible = i.viewerParticipated
                    setCompoundDrawablesRelativeWithIntrinsicBounds(SymbolDrawable(ctx, "person", 14f).apply { setTint(ctx.sigapColor(DsR.color.sigap_brand_800)) }, null, null, null)
                }
                v.findViewById<TextView>(R.id.hist_duration).text =
                    i.subtype?.let { ctx.getString(it.key.labelRes) + sep + duration } ?: ctx.getString(R.string.history_duration, duration)
                v.findViewById<TextView>(R.id.hist_closed).apply {
                    isVisible = i.resolvedBy != null
                    text = i.resolvedBy?.let { ctx.getString(R.string.history_closed_by, it) }
                    setCompoundDrawablesRelativeWithIntrinsicBounds(SymbolDrawable(ctx, "account_balance", 14f, filled = true).apply { setTint(ctx.sigapColor(DsR.color.sigap_brand_800)) }, null, null, null)
                }
                v.findViewById<View>(R.id.hist_card).setOnClickListener { onOpen(i) }
            }
        }
    }
}
