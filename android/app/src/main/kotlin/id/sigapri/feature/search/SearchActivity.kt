package id.sigapri.feature.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.SearchResult
import id.sigapri.core.model.SearchResultKind
import id.sigapri.designsystem.view.CategoryChipView
import id.sigapri.designsystem.view.EmptyStateView
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.SigapIconView
import id.sigapri.designsystem.view.SigapNav
import id.sigapri.ui.categoryText
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import kotlinx.coroutines.launch
import id.sigapri.designsystem.R as DsR

/**
 * Pencarian (search.jsx; padanan `SearchScreen` Compose). Activity tersendiri yang dibuka dengan Intent dari Beranda
 * (MATERI_MTS.md S3 [T1]); riwayat & hasil di satu RecyclerView dengan beberapa tipe baris (S5 [T1] + [T2] multi-viewType).
 * - Hasil berisi kejadian berlangsung → Detail. Hasil lain → kembali ke Beranda dan peta dipusatkan ke tempat itu.
 * - Field fokus otomatis; IME "Cari" memilih hasil pertama.
 */
@AndroidEntryPoint
class SearchActivity : AppCompatActivity() {
    private val vm: SearchViewModel by viewModels()
    private lateinit var input: EditText
    private val adapter = SearchAdapter(
        onNearMe = { finish() },
        onWatchAreas = { startActivity(Screens.tab(this, SigapNav.WATCH)); finish() },
        onRecent = { setQuery(it) },
        onForget = { vm.forget(it) },
        onPick = { pick(it) },
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search)
        findViewById<View>(R.id.search_root).padSystemBars(ime = true)

        input = findViewById(R.id.search_input)
        val clear = findViewById<SigapButton>(R.id.search_clear)
        findViewById<SigapButton>(R.id.search_back).setOnClickListener { finish() }
        clear.setOnClickListener { setQuery("") }
        input.doAfterTextChanged { vm.setQuery(it?.toString().orEmpty()) }
        input.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_SEARCH) {
                vm.state.value.results?.firstOrNull()?.let(::pick)
                true
            } else {
                false
            }
        }
        if (savedInstanceState == null) input.requestFocus()

        findViewById<RecyclerView>(R.id.search_list).apply {
            layoutManager = LinearLayoutManager(this@SearchActivity)
            adapter = this@SearchActivity.adapter
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { render(it) }
            }
        }
    }

    private fun setQuery(q: String) {
        input.setText(q)
        input.setSelection(q.length)
    }

    private fun pick(r: SearchResult) {
        vm.remember(r.name)
        val incident = r.incidentId
        if (incident != null) {
            startActivity(Screens.incident(this, incident))
        } else {
            r.center?.let { startActivity(Screens.focusMap(this, it.lat, it.lng)) }
        }
        finish()
    }

    private fun render(s: SearchUiState) {
        val typing = s.query.isNotBlank()
        findViewById<View>(R.id.search_clear).isVisible = typing
        val results = s.results
        val noResult = typing && results != null && results.isEmpty()
        findViewById<View>(R.id.search_list).isVisible = !noResult
        findViewById<EmptyStateView>(R.id.search_empty).apply {
            isVisible = noResult
            if (noResult) bind(
                title = getString(R.string.search_empty_title, s.query.trim()),
                icon = "search_off",
                body = getString(R.string.search_empty_body),
                primaryLabel = getString(R.string.search_pick_on_map),
                onPrimary = { finish() },
            )
        }
        adapter.submitList(
            when {
                !typing -> buildList {
                    add(SearchRow.Shortcuts)
                    if (s.recent.isNotEmpty()) {
                        add(SearchRow.Heading(getString(R.string.search_recent)))
                        s.recent.forEach { add(SearchRow.Recent(it)) }
                    }
                }
                results.isNullOrEmpty() -> emptyList()
                else -> listOf(SearchRow.Divider) + results.map { SearchRow.Result(it) }
            },
        )
    }
}

/** Baris daftar pencarian. */
sealed interface SearchRow {
    data object Shortcuts : SearchRow
    data object Divider : SearchRow
    data class Heading(val title: String) : SearchRow
    data class Recent(val text: String) : SearchRow
    data class Result(val result: SearchResult) : SearchRow
}

private val SearchResultKind.icon: String
    get() = when (this) {
        SearchResultKind.STREET -> "road"
        SearchResultKind.AREA -> "location_city"
        SearchResultKind.PLACE -> "place"
    }

/** Adapter multi-tipe (S5 [T1] Adapter + ViewHolder; [T2] `getItemViewType`). */
class SearchAdapter(
    private val onNearMe: () -> Unit,
    private val onWatchAreas: () -> Unit,
    private val onRecent: (String) -> Unit,
    private val onForget: (String) -> Unit,
    private val onPick: (SearchResult) -> Unit,
) : ListAdapter<SearchRow, SearchAdapter.Holder>(DIFF) {
    class Holder(view: View) : RecyclerView.ViewHolder(view)

    override fun getItemViewType(position: Int): Int = when (getItem(position)) {
        SearchRow.Shortcuts -> R.layout.item_search_shortcuts
        SearchRow.Divider -> DsR.layout.sigap_divider_row
        is SearchRow.Heading -> R.layout.item_section_heading
        is SearchRow.Recent -> R.layout.item_search_recent
        is SearchRow.Result -> R.layout.item_search_result
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context).inflate(viewType, parent, false)
        if (viewType == R.layout.item_search_shortcuts) {
            view.findViewById<CategoryChipView>(R.id.search_near_me).apply { setSymbol("my_location"); isCheckable = false }
            view.findViewById<CategoryChipView>(R.id.search_watch_areas).apply { setSymbol("radar"); isCheckable = false }
        }
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val v = holder.itemView
        val ctx = v.context
        when (val row = getItem(position)) {
            SearchRow.Shortcuts -> {
                v.findViewById<View>(R.id.search_near_me).setOnClickListener { onNearMe() }
                v.findViewById<View>(R.id.search_watch_areas).setOnClickListener { onWatchAreas() }
            }
            SearchRow.Divider -> Unit
            is SearchRow.Heading -> v.findViewById<TextView>(R.id.section_title).text = row.title
            is SearchRow.Recent -> {
                v.findViewById<TextView>(R.id.recent_text).text = row.text
                v.findViewById<View>(R.id.recent_row).setOnClickListener { onRecent(row.text) }
                v.findViewById<SigapButton>(R.id.recent_remove).apply {
                    contentDescription = ctx.getString(R.string.search_remove_recent, row.text)
                    setOnClickListener { onForget(row.text) }
                }
            }
            is SearchRow.Result -> {
                val r = row.result
                val sep = ctx.getString(DsR.string.sigap_meta_separator)
                v.findViewById<SigapIconView>(R.id.result_icon).icon = r.kind.icon
                v.findViewById<TextView>(R.id.result_name).text = r.name
                v.findViewById<TextView>(R.id.result_meta).text =
                    listOfNotNull(r.adminHierarchy, r.distanceM?.let { SigapFormat.distance(it.toDouble()) }).joinToString(sep)
                val active = when {
                    r.activeIncidentCount == 1 && r.activeCategory != null ->
                        ctx.getString(R.string.search_active_one, ctx.categoryText(r.activeCategory!!))
                    r.activeIncidentCount > 0 -> ctx.getString(R.string.search_active_many, r.activeIncidentCount)
                    else -> null
                }
                v.findViewById<View>(R.id.result_active).isVisible = active != null
                v.findViewById<TextView>(R.id.result_active_text).text = active
                v.findViewById<View>(R.id.result_row).setOnClickListener { onPick(r) }
            }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<SearchRow>() {
            override fun areItemsTheSame(a: SearchRow, b: SearchRow) = when {
                a is SearchRow.Recent && b is SearchRow.Recent -> a.text == b.text
                a is SearchRow.Result && b is SearchRow.Result -> a.result.name == b.result.name
                else -> a::class == b::class
            }
            override fun areContentsTheSame(a: SearchRow, b: SearchRow) = a == b
        }
    }
}
