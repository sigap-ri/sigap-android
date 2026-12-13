package id.sigapri.map

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.util.AttributeSet
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.lifecycle.LifecycleOwner
import id.sigapri.R
import id.sigapri.core.model.GeoPoint
import id.sigapri.designsystem.map.MapCamera
import id.sigapri.designsystem.map.MapProjection
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.LOCATION_PICKER_MAX_SHIFT_M
import id.sigapri.designsystem.model.LocationPickerMode
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.view.AccuracyChipView
import id.sigapri.designsystem.view.MapHintView
import id.sigapri.designsystem.view.MapPinView
import id.sigapri.designsystem.view.RoundedOutline
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.sigapColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import id.sigapri.designsystem.R as DsR

/**
 * Pemilih titik kejadian (location-picker.jsx; padanan `LocationPicker` + `MapLocationPicker` Compose): kotak 208dp
 * radius-lg berisi peta MapLibre, lingkaran batas putus-putus 78dp = 150 m, titik pengguna, pin yang bisa digeser
 * (ujung dibatasi lingkaran), chip akurasi, chip petunjuk, atribusi OSM, dan tombol "Kembali ke lokasiku".
 * - Gps: kamera tetap di lokasi pengguna, peta tidak bisa digeser; pin digeser dengan sentuhan (OnTouchListener).
 * - Offline: pin terkunci di lokasi GPS, peta pudar.
 * - Manual (tanpa lokasi): peta digeser, pin tetap di tengah; pusat peta = titik laporan.
 * [T2] mirip: S11 peta + S4 custom View/FrameLayout.
 */
class LocationPickerView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : FrameLayout(context, attrs) {
    private val density = resources.displayMetrics.density
    private val boundaryPx = BOUNDARY_DP * density
    val map = SigapMapView(context)
    private val overlay = PickerOverlay(context)
    private val pin = MapPinView(context)
    private val accuracy = AccuracyChipView(context)
    private val hint = MapHintView(context)
    private var mode = LocationPickerMode.Gps
    private lateinit var recenterButton: SigapButton
    private var anchor: GeoPoint? = null
    private var dragX = 0f
    private var dragY = 0f

    var onPinMoved: (GeoPoint) -> Unit = {}
    var onRecenter: () -> Unit = {}
    var onManualCenter: (GeoPoint) -> Unit = {}

    init {
        clipToOutline = true
        outlineProvider = RoundedOutline(resources.getDimension(DsR.dimen.sigap_radius_lg))
        setBackgroundColor(context.sigapColor(DsR.color.sigap_map_land))
        foreground = context.getDrawable(R.drawable.bg_picker_border)
        addView(map, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(overlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(pin, LayoutParams((48 * density).toInt(), (52 * density).toInt()))
        addView(accuracy, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.START).apply {
            setMargins((8 * density).toInt(), (8 * density).toInt(), 0, 0)
        })
        addView(hint, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.START).apply {
            setMargins((8 * density).toInt(), 0, 0, (8 * density).toInt())
        })
        val attribution = LayoutInflater.from(context).inflate(DsR.layout.sigap_view_osm_attribution, this, false)
        attribution.setOnClickListener {
            runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(OSM_COPYRIGHT_URL))) }
        }
        addView(attribution, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END).apply {
            setMargins(0, (-3 * density).toInt(), (8 * density).toInt(), 0)
        })
        // Tombol "Kembali ke lokasiku": IconButton Surface (kaca + elevasi) di kanan bawah.
        val styled = SigapButton.create(context, DsR.style.Widget_Sigap_IconButton_Surface)
        styled.setSymbol("my_location")
        styled.contentDescription = context.getString(DsR.string.sigap_picker_recenter)
        styled.setOnClickListener {
            dragX = 0f; dragY = 0f
            placePin()
            onRecenter()
        }
        addView(styled, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.END).apply {
            setMargins(0, 0, (6 * density).toInt(), (6 * density).toInt())
        })
        recenterButton = styled
        map.setInteractive(false)
        map.onCameraIdle = { cam -> if (mode == LocationPickerMode.Manual) onManualCenter(GeoPoint(cam.lat, cam.lng)) }
        setupDrag()
    }


    fun bindLifecycle(owner: LifecycleOwner) = map.bindLifecycle(owner)

    /**
     * Perbarui keadaan. [user] = lokasi pengguna (null = Manual); [reportPoint] = titik laporan saat ini (pin); [category]
     * menentukan warna/ikon pin.
     */
    fun bind(mode: LocationPickerMode, category: CategoryKey, user: GeoPoint?, accuracyM: Int?, reportPoint: GeoPoint, manualCenter: GeoPoint) {
        val modeChanged = mode != this.mode
        this.mode = mode
        pin.bind(category, StatusKey.Active, null, null)
        // ViewCompat: View.stateDescription baru ada di API 30 (minSdk 29 — crash di Android 10).
        ViewCompat.setStateDescription(
            pin,
            when (mode) {
                LocationPickerMode.Gps -> context.getString(DsR.string.sigap_picker_hint_drag)
                LocationPickerMode.Offline -> context.getString(DsR.string.sigap_picker_hint_locked)
                LocationPickerMode.Manual -> null
            },
        )
        overlay.mode = mode
        overlay.invalidate()
        map.setMuted(mode == LocationPickerMode.Offline)
        map.setInteractive(mode == LocationPickerMode.Manual)
        accuracy.isVisible = accuracyM != null && mode != LocationPickerMode.Manual
        accuracy.bind(accuracyM)
        hint.isVisible = mode != LocationPickerMode.Manual
        if (mode == LocationPickerMode.Gps) hint.bind("open_with", context.getString(DsR.string.sigap_picker_hint_drag))
        if (mode == LocationPickerMode.Offline) hint.bind("lock", context.getString(DsR.string.sigap_picker_hint_locked))
        recenterButton.isVisible = mode == LocationPickerMode.Gps

        val newAnchor = user ?: manualCenter
        if (mode == LocationPickerMode.Manual) {
            if (modeChanged || anchor == null) map.setCamera(cameraAt(newAnchor))
            anchor = null
            dragX = 0f; dragY = 0f
        } else {
            if (user != anchor) { anchor = user; map.setCamera(cameraAt(newAnchor)) }
            // Selisih proyeksi titik laporan dari pusat (meter → dp).
            val mPerPx = METERS_PER_DP / density
            val dyM = (reportPoint.lat - newAnchor.lat) * METERS_PER_DEG_LAT
            val dxM = (reportPoint.lng - newAnchor.lng) * METERS_PER_DEG_LAT * cos(newAnchor.lat * PI / 180.0)
            if (mode == LocationPickerMode.Gps && !dragging) { dragX = (dxM / mPerPx).toFloat(); dragY = (-dyM / mPerPx).toFloat() }
            if (mode == LocationPickerMode.Offline) { dragX = 0f; dragY = 0f }
        }
        placePin()
    }

    private var dragging = false

    @SuppressLint("ClickableViewAccessibility")
    private fun setupDrag() {
        var startX = 0f
        var startY = 0f
        var baseX = 0f
        var baseY = 0f
        pin.setOnTouchListener { _, e ->
            if (mode != LocationPickerMode.Gps) return@setOnTouchListener false
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dragging = true
                    parent?.requestDisallowInterceptTouchEvent(true)
                    startX = e.rawX; startY = e.rawY; baseX = dragX; baseY = dragY
                }
                MotionEvent.ACTION_MOVE -> {
                    val nx = baseX + (e.rawX - startX)
                    val ny = baseY + (e.rawY - startY)
                    val d = hypot(nx, ny)
                    if (d <= boundaryPx) { dragX = nx; dragY = ny } else { dragX = nx * boundaryPx / d; dragY = ny * boundaryPx / d }
                    placePin()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    dragging = false
                    parent?.requestDisallowInterceptTouchEvent(false)
                    anchor?.let { onPinMoved(pointAt(it, dragX, dragY)) }
                }
            }
            true
        }
    }

    private fun pointAt(center: GeoPoint, px: Float, py: Float): GeoPoint {
        val mPerPx = METERS_PER_DP / density
        val dLat = -(py * mPerPx) / METERS_PER_DEG_LAT
        val dLng = (px * mPerPx) / (METERS_PER_DEG_LAT * cos(center.lat * PI / 180.0))
        return GeoPoint(center.lat + dLat, center.lng + dLng)
    }

    private fun placePin() {
        if (width == 0) { post { placePin() }; return }
        val tipX = width / 2f + if (mode == LocationPickerMode.Gps) dragX else 0f
        val tipY = height / 2f + if (mode == LocationPickerMode.Gps) dragY else 0f
        pin.x = tipX - pin.width.coerceAtLeast((48 * density).toInt()) / 2f
        pin.y = tipY - pin.height.coerceAtLeast((52 * density).toInt())
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        placePin()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) =
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec((HEIGHT_DP * density).toInt(), MeasureSpec.EXACTLY))

    private fun cameraAt(p: GeoPoint) = MapCamera(p.lat, p.lng, MapProjection.zoomFor(p.lat, METERS_PER_DP))

    /** Lingkaran batas + titik pengguna di tengah (digambar di atas peta, di bawah pin). */
    private class PickerOverlay(context: Context) : View(context) {
        var mode = LocationPickerMode.Gps
        private val d = resources.displayMetrics.density
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f * d
            pathEffect = DashPathEffect(floatArrayOf(5 * d, 4 * d), 0f)
        }
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f * d }

        init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }

        override fun onDraw(canvas: Canvas) {
            if (mode == LocationPickerMode.Manual) return
            val cx = width / 2f
            val cy = height / 2f
            val brand = context.sigapColor(DsR.color.sigap_brand_800)
            if (mode == LocationPickerMode.Gps) {
                fill.color = (brand and 0x00FFFFFF) or (0x14 shl 24)
                canvas.drawCircle(cx, cy, BOUNDARY_DP * d, fill)
                line.color = context.sigapColor(DsR.color.sigap_brand_600)
                canvas.drawCircle(cx, cy, BOUNDARY_DP * d, line)
            }
            val user = context.sigapColor(DsR.color.sigap_user_location)
            fill.color = (user and 0x00FFFFFF) or (0x2E shl 24)
            canvas.drawCircle(cx, cy, (if (mode == LocationPickerMode.Offline) 30f else 12f) * d, fill)
            fill.color = user
            canvas.drawCircle(cx, cy, 6 * d, fill)
            ring.color = context.sigapColor(DsR.color.sigap_pin_ring)
            canvas.drawCircle(cx, cy, 6 * d, ring)
        }
    }

    companion object {
        /** Tinggi kotak peta 208 dp (location-picker.jsx `H`). */
        const val HEIGHT_DP = 208f
        /** Jari-jari lingkaran batas 78 dp = 150 m (location-picker.jsx `R`). */
        const val BOUNDARY_DP = 78f
        private const val METERS_PER_DP = LOCATION_PICKER_MAX_SHIFT_M / BOUNDARY_DP.toDouble()
        private const val METERS_PER_DEG_LAT = 111_320.0
        private const val OSM_COPYRIGHT_URL = "https://www.openstreetmap.org/copyright"
    }
}
