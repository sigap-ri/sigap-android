package id.sigapri.feature.report

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.appbar.MaterialToolbar
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.Category
import id.sigapri.core.model.OtherSubtype
import id.sigapri.core.model.SigapJson
import id.sigapri.designsystem.model.LocationPickerMode
import id.sigapri.designsystem.view.CategoryTileView
import id.sigapri.designsystem.view.FormSectionHeadView
import id.sigapri.designsystem.view.InfoNoteView
import id.sigapri.designsystem.view.MediaTileView
import id.sigapri.designsystem.view.OfflineBannerView
import id.sigapri.designsystem.view.ProfileRowView
import id.sigapri.designsystem.view.SigapTextArea
import id.sigapri.designsystem.view.SwitchRowView
import id.sigapri.designsystem.view.SymbolDrawable
import id.sigapri.designsystem.view.TileGridLayout
import id.sigapri.designsystem.view.setSigapNavigation
import id.sigapri.designsystem.view.sigapHapticConfirm
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.map.LocationPickerView
import id.sigapri.ui.key
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import id.sigapri.ui.showImage
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import id.sigapri.designsystem.R as DsR

/**
 * Form Lapor (report-form.jsx). Data dari [ReportFormViewModel]
 * (isi draf bertahan lewat SavedStateHandle). "Kirim Laporan" menulis outbox Room dulu (offline-first) lalu membuka
 * "Laporan tersimpan" (Intent, S3). Kamera dibuka dengan `registerForActivityResult` dan mengembalikan foto (S3 [T2]).
 * Kategori = ubin ikon dalam kisi; pemilih lokasi = peta MapLibre ([LocationPickerView]).
 */
@AndroidEntryPoint
class ReportFormActivity : AppCompatActivity() {
    private val vm: ReportFormViewModel by viewModels()
    private val categoryTiles = mutableMapOf<Category, CategoryTileView>()
    private val subtypeTiles = mutableMapOf<OtherSubtype, CategoryTileView>()
    private lateinit var story: SigapTextArea
    private lateinit var picker: LocationPickerView
    private var shownPhotos: List<FormPhoto>? = null
    /** Baris "Pengaturan kiriman" terbuka (Keputusan #34); default tertutup. */
    private var optionsOpen = false

    private val camera = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val json = r.data?.getStringExtra(CameraActivity.EXTRA_PHOTOS)
        if (r.resultCode == Activity.RESULT_OK && json != null) {
            runCatching { SigapJson.decodeFromString(ReportFormViewModel.PhotoListSerializer, json) }.onSuccess(vm::addPhotos)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        optionsOpen = savedInstanceState?.getBoolean(KEY_OPTIONS_OPEN) ?: false
        setContentView(R.layout.activity_report_form)
        findViewById<View>(R.id.form_root).padSystemBars(ime = true)
        findViewById<MaterialToolbar>(R.id.form_toolbar).setSigapNavigation("close") { close() }
        findViewById<MaterialToolbar>(R.id.form_toolbar).navigationContentDescription = getString(DsR.string.sigap_close)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) { override fun handleOnBackPressed() = close() })

        val cats = findViewById<TileGridLayout>(R.id.form_categories)
        FORM_CATEGORIES.forEach { c ->
            cats.addView(CategoryTileView(this).apply { bind(c.key); setOnClickListener { vm.selectCategory(c) } }.also { categoryTiles[c] = it })
        }
        val subs = findViewById<TileGridLayout>(R.id.form_subtypes)
        OtherSubtype.entries.forEach { s ->
            subs.addView(CategoryTileView(this).apply { bind(s.key); setOnClickListener { vm.selectSubtype(s) } }.also { subtypeTiles[s] = it })
        }

        picker = findViewById(R.id.form_picker)
        picker.bindLifecycle(this)
        picker.onPinMoved = vm::movePin
        picker.onRecenter = vm::recenter
        picker.onManualCenter = vm::moveManualCenter

        story = findViewById(R.id.form_story)
        story.text = vm.snapshot().draft.text
        story.doAfterTextChanged { vm.setText(it) }

        findViewById<View>(R.id.form_add_photo).setOnClickListener { camera.launch(CameraActivity.intent(this, vm.snapshot().draft.photos.size)) }
        findViewById<InfoNoteView>(R.id.form_photo_privacy).bind("privacy_tip", getString(R.string.form_photo_privacy))
        findViewById<TextView>(R.id.form_photo_estimate).setCompoundDrawablesRelativeWithIntrinsicBounds(
            SymbolDrawable(this, "sd_card", 16f).apply { setTint(sigapColor(DsR.color.sigap_ink_3)) }, null, null, null,
        )
        findViewById<SwitchRowView>(R.id.form_wifi).onCheckedChange = vm::setWifiOnly
        findViewById<SwitchRowView>(R.id.form_anon).apply {
            bind(getString(R.string.form_anon_label), getString(R.string.form_anon_desc))
            onCheckedChange = vm::setAnonymous
        }
        findViewById<ProfileRowView>(R.id.form_options).setOnClickListener {
            optionsOpen = !optionsOpen
            vm.state.value.let(::render)
        }
        findViewById<View>(R.id.form_submit).setOnClickListener { it.sigapHapticConfirm(); vm.submit() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.state.collect { render(it) } }
                launch {
                    vm.events.collect { e ->
                        if (e is FormEvent.Saved) {
                            startActivity(Screens.reportSaved(this@ReportFormActivity, e.reportId))
                            finish()
                        }
                    }
                }
            }
        }
    }

    private fun close() {
        vm.discardDraft()
        finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_OPTIONS_OPEN, optionsOpen)
    }

    private fun render(s: ReportFormUiState) {
        findViewById<OfflineBannerView>(R.id.form_offline).apply {
            isVisible = !s.online
            if (!s.online) bind(s.lastSync?.let(SigapFormat::clock) ?: "–", getString(R.string.form_offline_detail))
        }
        categoryTiles.forEach { (c, v) -> v.isChecked = s.draft.category == c }
        findViewById<View>(R.id.form_subtypes).isVisible = s.draft.category == Category.OTHER
        subtypeTiles.forEach { (t, v) -> v.isChecked = s.draft.subtype == t }

        picker.bind(s.mode, s.draft.category.key, s.user?.point, s.user?.accuracyM, s.reportPoint, s.manualCenter)
        val place = findViewById<TextView>(R.id.form_place)
        val area = findViewById<TextView>(R.id.form_place_area)
        val note = findViewById<TextView>(R.id.form_place_note)
        when (s.mode) {
            LocationPickerMode.Offline -> {
                place.text = getString(R.string.form_gps_coords, coordsText(s.reportPoint))
                area.isVisible = false
                note.isVisible = true
                note.setText(R.string.form_offline_location_note)
            }
            LocationPickerMode.Gps -> {
                place.text = s.place?.street ?: coordsText(s.reportPoint)
                area.isVisible = s.place?.area != null
                area.text = s.place?.area
                note.isVisible = s.pinShiftM > 0
                note.text = getString(R.string.form_pin_moved, s.pinShiftM)
            }
            LocationPickerMode.Manual -> {
                place.text = s.place?.street ?: coordsText(s.reportPoint)
                area.isVisible = s.place?.area != null
                area.text = s.place?.area
                note.isVisible = true
                note.setText(R.string.form_manual_note)
            }
        }
        if (story.text != s.draft.text) story.text = s.draft.text

        // Foto.
        val photos = s.draft.photos
        findViewById<FormSectionHeadView>(R.id.form_photo_head).setHint(getString(R.string.form_photo_hint, photos.size))
        findViewById<View>(R.id.form_add_photo).isVisible = s.canAddPhoto
        if (photos != shownPhotos) {
            shownPhotos = photos
            val row = findViewById<LinearLayout>(R.id.form_photos)
            while (row.childCount > 1) row.removeViewAt(1)
            val size = resources.getDimensionPixelSize(DsR.dimen.sigap_layout_form_media_tile)
            photos.forEachIndexed { i, p ->
                val tile = MediaTileView(this).apply { bind(false, false, SigapFormat.clock(p.capturedAt), revealByDefault = true, onOpen = null) }
                tile.setOnRemove(getString(DsR.string.sigap_photo_delete, getString(R.string.form_photo_name, i + 1))) { vm.removePhoto(p) }
                row.addView(tile, LinearLayout.LayoutParams(size, size))
                if (File(p.path).exists()) tile.showImage(File(p.path))
            }
        }
        findViewById<View>(R.id.form_photo_extra).isVisible = photos.isNotEmpty()
        findViewById<TextView>(R.id.form_photo_estimate).text = getString(R.string.form_photo_estimate, megabytes(s.photoBytes))
        findViewById<SwitchRowView>(R.id.form_wifi).apply {
            bind(getString(R.string.form_wifi_label), getString(if (s.wifiOnly) R.string.form_wifi_on else R.string.form_wifi_off))
            isChecked = s.wifiOnly
        }
        findViewById<SwitchRowView>(R.id.form_anon).isChecked = s.anonymous
        // Baris ringkas: nilai saat ini dalam satu kalimat; switch hanya terlihat bila dibuka (Keputusan #34).
        findViewById<ProfileRowView>(R.id.form_options).apply {
            setValue(listOf(
                getString(if (s.anonymous) R.string.form_options_anon else R.string.form_options_named),
                getString(if (s.wifiOnly) R.string.form_options_wifi else R.string.form_options_cellular),
            ).joinToString(getString(DsR.string.sigap_meta_separator)))
            setTrailingSymbol(if (optionsOpen) "expand_less" else "expand_more")
            ViewCompat.setStateDescription(this, getString(if (optionsOpen) R.string.form_options_opened else R.string.form_options_closed))
        }
        findViewById<View>(R.id.form_options_body).isVisible = optionsOpen
        findViewById<View>(R.id.form_submit).isEnabled = s.canSubmit
        // Satu-satunya alasan Kirim nonaktif (selain sedang mengirim): Lainnya tanpa jenis.
        findViewById<View>(R.id.form_submit_hint).isVisible = !s.canSubmit && !s.submitting
    }

    companion object {
        private const val KEY_OPTIONS_OPEN = "options_open"
        /** Urutan ubin kategori (report-form.jsx). */
        private val FORM_CATEGORIES = listOf(Category.FLOOD, Category.FIRE, Category.ROAD, Category.LANDSLIDE, Category.OTHER)

        fun intent(context: Context): Intent = Intent(context, ReportFormActivity::class.java)
    }
}

/** "-6,1912, 106,7879" (data-2.js `coords`): 4 desimal, desimal koma. */
fun coordsText(p: id.sigapri.core.model.GeoPoint): String = String.format(Locale.forLanguageTag("id-ID"), "%.4f, %.4f", p.lat, p.lng)

/** "1,1" — MB satu desimal, desimal koma (report-form.jsx `toFixed(1).replace('.', ',')`). */
internal fun megabytes(bytes: Long): String =
    String.format(Locale.forLanguageTag("id-ID"), "%.1f", (bytes / 1_048_576.0).coerceAtLeast(0.1))
