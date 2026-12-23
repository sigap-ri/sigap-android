package id.sigapri.feature.watch

import id.sigapri.ui.main.tabBottomClearance
import android.app.Activity
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.WatchAreaRules
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.WatchArea
import id.sigapri.core.model.WatchAreaKind
import id.sigapri.designsystem.view.EmptyStateView
import id.sigapri.designsystem.view.InfoNoteView
import id.sigapri.designsystem.view.WatchAreaItemView
import id.sigapri.designsystem.view.sigapSnackbar
import id.sigapri.map.AreaMapView
import id.sigapri.ui.main.Screens
import id.sigapri.ui.main.TabFragment
import kotlinx.coroutines.launch
import javax.inject.Inject
import id.sigapri.designsystem.R as DsR

/**
 * Tab Area Pantau (watch-areas.jsx). Fragment tab (S8 [T1]); daftar area =
 * RecyclerView (S5 [T1]); ubah/tambah area dibuka dengan Activity Result API dan mengembalikan pesan Snackbar (S3 [T2]).
 * Area milik akun: tamu masuk dulu sebelum menambah.
 */
@AndroidEntryPoint
class WatchAreasFragment : Fragment(R.layout.fragment_watch_areas), TabFragment {
    @Inject lateinit var auth: AuthBackend

    private val vm: WatchAreasViewModel by viewModels()
    private var navInset = 0
    private val adapter = AreaAdapter(
        onToggle = { a, on -> vm.toggle(a, on) },
        onEdit = { id -> edit.launch(Screens.watchAreaEdit(requireContext(), id)) },
    )

    private val edit = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringExtra(Screens.EXTRA_MESSAGE)?.takeIf { r.resultCode == Activity.RESULT_OK }?.let(::toast)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<AreaMapView>(R.id.areas_map).bindLifecycle(viewLifecycleOwner)
        view.findViewById<RecyclerView>(R.id.areas_list).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@WatchAreasFragment.adapter
        }
        view.findViewById<View>(R.id.areas_add).setOnClickListener { add() }
        val top = view.findViewById<View>(R.id.areas_top)
        ViewCompat.setOnApplyWindowInsetsListener(view) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            navInset = bars.bottom
            top.updatePadding(top = bars.top)
            updatePadding()
            insets
        }
        top.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updatePadding() }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.state.collect { render(it) } }
                launch { vm.messages.collect { toast(it.format(resources)) } }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Setiap layar tampil (kembali dari ubah area) — satu kali muat, bukan polling.
        vm.refresh()
    }

    private fun add() {
        val ctx = requireContext()
        if (auth.session.value != null) edit.launch(Screens.watchAreaEdit(ctx, null)) else startActivity(Screens.login(ctx, Screens.LOGIN_NEXT_BACK))
    }

    private fun toast(text: String) {
        view?.sigapSnackbar(text, bottomMarginPx = resources.getDimensionPixelSize(DsR.dimen.sigap_layout_snackbar_above_nav) + navInset)
    }

    private fun updatePadding() {
        val v = view ?: return
        val topH = v.findViewById<View>(R.id.areas_top).height
        v.findViewById<View>(R.id.areas_content).updatePadding(top = topH)
        v.findViewById<View>(R.id.areas_scroll).updatePadding(
            // + space_6 seperti Laporan Saya/Feed: kapsul navigasi punya margin, item terakhir tidak boleh tertutup.
            bottom = resources.tabBottomClearance(navInset),
        )
    }

    private fun render(s: WatchAreasUiState) {
        val v = view ?: return
        val error = s.failed && s.areas.isEmpty()
        val empty = !s.loading && !s.failed && s.areas.isEmpty()
        val list = s.areas.isNotEmpty()
        v.findViewById<View>(R.id.areas_content).isVisible = !error && (empty || list)
        v.findViewById<EmptyStateView>(R.id.areas_error).apply {
            isVisible = error
            if (error) bind(title = getString(R.string.areas_error_title), error = true, primaryLabel = getString(DsR.string.sigap_retry), onPrimary = { vm.refresh() })
        }
        // Peta: daftar = setinggi area_map; kosong = pudar + lingkaran putus-putus.
        val box = v.findViewById<View>(R.id.areas_map_box)
        box.layoutParams.height = resources.getDimensionPixelSize(if (empty) DsR.dimen.sigap_layout_area_empty_map else DsR.dimen.sigap_layout_area_map)
        box.requestLayout()
        v.findViewById<AreaMapView>(R.id.areas_map).apply {
            alpha = if (empty) EMPTY_MAP_ALPHA else 1f
            bind(if (empty) emptyList() else s.areas, s.focus)
        }
        v.findViewById<View>(R.id.areas_empty_circle).isVisible = empty
        v.findViewById<View>(R.id.areas_list_box).isVisible = list
        v.findViewById<View>(R.id.areas_empty_box).isVisible = empty
        if (empty) {
            v.findViewById<EmptyStateView>(R.id.areas_empty_state).bind(
                title = getString(R.string.areas_empty_title),
                icon = "radar",
                body = getString(R.string.areas_empty_body),
                primaryLabel = getString(R.string.areas_add),
                onPrimary = ::add,
            )
            v.findViewById<InfoNoteView>(R.id.areas_empty_note).bind("visibility_off", getString(R.string.areas_empty_note))
        }
        v.findViewById<TextView>(R.id.areas_count).text = getString(R.string.areas_count, s.areas.size, WatchAreaRules.MAX_AREAS)
        v.findViewById<View>(R.id.areas_add).isEnabled = s.canAdd
        v.findViewById<TextView>(R.id.areas_add_hint).apply {
            isVisible = !s.canAdd
            text = getString(R.string.areas_add_full, WatchAreaRules.MAX_AREAS)
        }
        adapter.submitList(s.areas.map { a ->
            AreaRow(
                a,
                note = when {
                    !a.enabled -> getString(R.string.areas_notif_off)
                    a.kind == WatchAreaKind.CURRENT -> a.updatedAt?.let { getString(R.string.areas_current_updated, SigapFormat.clock(it)) }
                    else -> null
                },
            )
        })
    }

    private companion object {
        const val EMPTY_MAP_ALPHA = 0.55f
    }
}

/** Satu baris daftar area + catatannya. */
data class AreaRow(val area: WatchArea, val note: String?)

/** Adapter daftar Area Pantau (S5 [T1]; klik & sakelar lewat lambda). */
class AreaAdapter(
    private val onToggle: (WatchArea, Boolean) -> Unit,
    private val onEdit: (String) -> Unit,
) : ListAdapter<AreaRow, AreaAdapter.Holder>(DIFF) {
    class Holder(view: View) : RecyclerView.ViewHolder(view)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_watch_area, parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val (a, note) = getItem(position)
        holder.itemView.findViewById<View>(R.id.area_divider).isVisible = position > 0
        holder.itemView.findViewById<WatchAreaItemView>(R.id.area_item).bind(
            name = a.name,
            enabled = a.enabled,
            kind = a.kind.ds,
            address = a.address,
            radiusText = formatRadius(a.radiusM),
            activeCount = if (a.enabled) a.activeIncidentCount else null,
            note = note,
            onToggle = { on -> onToggle(a, on) },
            onEdit = { onEdit(a.id) },
        )
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<AreaRow>() {
            override fun areItemsTheSame(a: AreaRow, b: AreaRow) = a.area.id == b.area.id
            override fun areContentsTheSame(a: AreaRow, b: AreaRow) = a == b
        }
    }
}
