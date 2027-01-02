package id.sigapri.feature.watch

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.appbar.MaterialToolbar
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.data.remote.WatchAreaRules
import id.sigapri.core.model.SearchResult
import id.sigapri.core.model.WatchAreaKind
import id.sigapri.designsystem.model.SliderMark
import id.sigapri.designsystem.view.SigapIconView
import id.sigapri.designsystem.view.SigapSliderView
import id.sigapri.designsystem.view.SigapTextField
import id.sigapri.designsystem.view.SymbolDrawable
import id.sigapri.designsystem.view.setSigapNavigation
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.designsystem.view.sigapSnackbar
import id.sigapri.map.AreaMapView
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import id.sigapri.designsystem.R as DsR

/**
 * Tambah / ubah Area Pantau (watch-areas.jsx): radius langsung terlihat di peta.
 * Selesai → `setResult` berisi pesan untuk Snackbar daftar (S3 [T2] Activity Result).
 */
@AndroidEntryPoint
class WatchAreaEditActivity : AppCompatActivity() {
    private val vm: WatchAreaEditViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_watch_area_edit)
        findViewById<View>(R.id.edit_root).padSystemBars(ime = true)
        findViewById<MaterialToolbar>(R.id.edit_toolbar).apply {
            setSigapNavigation("close") { finish() }
            navigationContentDescription = getString(DsR.string.sigap_cancel)
        }
        val map = findViewById<AreaMapView>(R.id.edit_map)
        map.bindLifecycle(this)
        val name = findViewById<SigapTextField>(R.id.edit_name)
        val address = findViewById<SigapTextField>(R.id.edit_address)
        name.doAfterTextChanged(vm::setName)
        address.doAfterTextChanged(vm::setAddress)
        address.editText.imeOptions = EditorInfo.IME_ACTION_SEARCH
        address.editText.setOnEditorActionListener { v, action, _ ->
            if (action != EditorInfo.IME_ACTION_SEARCH) return@setOnEditorActionListener false
            vm.suggestions.value.firstOrNull()?.let(vm::choose)
            WindowCompat.getInsetsController(window, v).hide(WindowInsetsCompat.Type.ime())
            true
        }
        val radius = findViewById<SigapSliderView>(R.id.edit_radius)
        radius.configure(
            getString(R.string.areas_radius),
            WatchAreaRules.MIN_RADIUS_M.toFloat(), WatchAreaRules.MAX_RADIUS_M.toFloat(), WatchAreaRules.STEP_M.toFloat(),
            listOf(500f, 1000f, 2000f, 3000f).map { SliderMark(it, formatRadius(it.toInt())) },
        ) { formatRadius(it.toInt()) }
        radius.slider.addOnChangeListener { _, v, fromUser -> if (fromUser) vm.setRadius(v.toInt()) }
        findViewById<TextView>(R.id.edit_radius_note).setCompoundDrawablesRelativeWithIntrinsicBounds(
            SymbolDrawable(this, "notifications", 16f).apply { setTint(sigapColor(DsR.color.sigap_brand_800)) }, null, null, null,
        )
        findViewById<View>(R.id.edit_save).setOnClickListener { vm.save() }
        findViewById<View>(R.id.edit_delete).setOnClickListener { vm.delete() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    combine(vm.draft, vm.others, vm.savingFlow) { d, o, s -> Triple(d, o, s) }.collect { (d, others, saving) ->
                        d ?: return@collect
                        val a = d.area
                        val current = a.kind == WatchAreaKind.CURRENT
                        findViewById<MaterialToolbar>(R.id.edit_toolbar).title = getString(if (d.isNew) R.string.areas_edit_new else R.string.areas_edit_title)
                        map.onPick = if (current) null else vm::pick
                        map.bind(
                            others.filterNot { it.id == a.id } + a, a.center, selectedId = a.id, showFar = false,
                            hintSymbol = if (current) "my_location" else "open_with",
                            hintText = getString(if (current) R.string.areas_hint_current else R.string.areas_hint_pick),
                            sheetOverlap = resources.getDimensionPixelSize(DsR.dimen.sigap_layout_area_sheet_overlap),
                        )
                        findViewById<View>(R.id.edit_current).isVisible = current
                        findViewById<TextView>(R.id.edit_current_name).text = a.name
                        name.isVisible = !current
                        address.isVisible = !current
                        name.text = a.name
                        address.text = a.address.orEmpty()
                        radius.setValue(a.radiusM.toFloat())
                        findViewById<View>(R.id.edit_delete).isVisible = !d.isNew && !current
                        findViewById<View>(R.id.edit_save).isEnabled = !saving && a.name.isNotBlank()
                        // Alasan "Simpan area" nonaktif (Keputusan #33): nama wajib untuk area pilihan sendiri.
                        name.setHelper(if (!current && a.name.isBlank()) getString(R.string.areas_name_required) else null)
                    }
                }
                launch {
                    vm.done.collect { m ->
                        setResult(Activity.RESULT_OK, Intent().putExtra(Screens.EXTRA_MESSAGE, m.format(resources)))
                        finish()
                    }
                }
                launch { vm.suggestions.collect(::showSuggestions) }
                launch { vm.messages.collect { m -> findViewById<View>(R.id.edit_root).sigapSnackbar(m.format(resources)) } }
            }
        }
    }

    private fun showSuggestions(list: List<SearchResult>) {
        val box = findViewById<LinearLayout>(R.id.edit_suggestions)
        box.isVisible = list.isNotEmpty()
        box.removeAllViews()
        list.forEach { r ->
            val row = layoutInflater.inflate(R.layout.item_search_result, box, false)
            row.findViewById<SigapIconView>(R.id.result_icon).icon = "place"
            row.findViewById<TextView>(R.id.result_name).text = r.name
            row.findViewById<TextView>(R.id.result_meta).text = r.adminHierarchy
            row.findViewById<View>(R.id.result_active).isVisible = false
            row.findViewById<View>(R.id.result_row).setOnClickListener {
                vm.choose(r)
                WindowCompat.getInsetsController(window, it).hide(WindowInsetsCompat.Type.ime())
            }
            box.addView(row)
        }
    }

    companion object {
        /** [id] null = tambah area. */
        fun intent(context: Context, id: String?): Intent = Intent(context, WatchAreaEditActivity::class.java).apply {
            if (id != null) putExtra(WatchAreaEditViewModel.ARG_ID, id) else putExtra(WatchAreaEditViewModel.ARG_NEW, true)
        }
    }
}
