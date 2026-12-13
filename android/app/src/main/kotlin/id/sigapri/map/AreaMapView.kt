package id.sigapri.map

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.widget.FrameLayout
import androidx.core.view.isVisible
import androidx.lifecycle.LifecycleOwner
import id.sigapri.R
import id.sigapri.core.data.geo.Geo
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.WatchArea
import id.sigapri.designsystem.map.MapCamera
import id.sigapri.designsystem.map.MapProjection
import id.sigapri.designsystem.view.AreaCircleData
import id.sigapri.designsystem.view.AreaOverlayView
import id.sigapri.designsystem.view.MapHintView
import id.sigapri.feature.watch.AREA_METERS_PER_DP
import id.sigapri.feature.watch.ds
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import id.sigapri.designsystem.R as DsR

/**
 * Peta Area Pantau (watch-areas.jsx `AreaMap`; padanan `AreaMap` Compose): peta tidak bisa digeser, berpusat di fokus
 * dengan skala 15 m/dp, lingkaran semua area ([AreaOverlayView]), chip area di luar peta ("Kantor · 6,8 km dari sini").
 * [onPick] (ubah area) = ketuk peta untuk memindahkan titik pusat. [T2] mirip: S11 peta.
 */
class AreaMapView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : FrameLayout(context, attrs) {
    private val density = resources.displayMetrics.density
    private val map = SigapMapView(context)
    private val overlay = AreaOverlayView(context)
    private val hint = MapHintView(context)
    private val far = MapHintView(context)
    private val attribution = LayoutInflater.from(context).inflate(DsR.layout.sigap_view_osm_attribution, this, false)
    private var focus: GeoPoint? = null
    private var areas: List<WatchArea> = emptyList()
    private var selectedId: String? = null
    private var showFar = true
    var onPick: ((GeoPoint) -> Unit)? = null

    private val tap = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent) = onPick != null
        override fun onSingleTapUp(e: MotionEvent): Boolean {
            val f = focus ?: return false
            onPick?.invoke(pointAt(f, e.x - width / 2f, e.y - height / 2f))
            return true
        }
    })

    init {
        setBackgroundColor(context.getColor(DsR.color.sigap_map_land))
        addView(map, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(overlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        val m8 = (8 * density).toInt()
        addView(hint, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.START).apply { setMargins(m8, m8, 0, 0) })
        addView(far, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.START).apply { setMargins(m8, 0, 0, m8) })
        attribution.setOnClickListener {
            runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.openstreetmap.org/copyright"))) }
        }
        addView(attribution, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.END))
        map.setInteractive(false)
        hint.isVisible = false
    }

    fun bindLifecycle(owner: LifecycleOwner) = map.bindLifecycle(owner)

    /** [hintSymbol]/[hintText] = chip petunjuk kiri atas; [sheetOverlap] = tinggi tepi bawah yang tertutup sheet (px). */
    fun bind(areas: List<WatchArea>, focus: GeoPoint, selectedId: String? = null, showFar: Boolean = true, hintSymbol: String? = null, hintText: String? = null, sheetOverlap: Int = 0) {
        this.areas = areas
        this.selectedId = selectedId
        this.showFar = showFar
        if (focus != this.focus) {
            this.focus = focus
            map.setCamera(MapCamera(focus.lat, focus.lng, MapProjection.zoomFor(focus.lat, AREA_METERS_PER_DP)))
        }
        hint.isVisible = hintText != null
        if (hintSymbol != null && hintText != null) hint.bind(hintSymbol, hintText)
        (attribution.layoutParams as LayoutParams).apply {
            val pad = resources.getDimensionPixelSize(DsR.dimen.sigap_layout_attribution_padding)
            rightMargin = pad
            bottomMargin = sheetOverlap + pad - resources.getDimensionPixelSize(DsR.dimen.sigap_space_3)
        }
        attribution.requestLayout()
        render()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        post { render() }
    }

    private fun render() {
        val f = focus ?: return
        if (width == 0) return
        val pxPerM = density / AREA_METERS_PER_DP
        val all = areas.map { a ->
            val dyM = (a.center.lat - f.lat) * M_PER_DEG
            val dxM = (a.center.lng - f.lng) * M_PER_DEG * cos(f.lat * PI / 180.0)
            AreaCircleData(
                a.id, a.kind.ds, a.name,
                (width / 2f + dxM * pxPerM).toFloat(), (height / 2f - dyM * pxPerM).toFloat(),
                (a.radiusM * pxPerM).toFloat(), a.enabled, a.id == selectedId,
            )
        }
        val visible = all.filter { it.x in 0f..width.toFloat() && it.y in 0f..height.toFloat() }
        overlay.bind(visible, context.getString(R.string.areas_new_name))
        val outside = areas.firstOrNull { a -> a.id !in visible.map { it.id } && a.id != selectedId }?.takeIf { showFar }
        far.isVisible = outside != null
        if (outside != null) {
            val d = SigapFormat.distance(Geo.distanceM(f, outside.center))
            far.bind(directionIcon(Geo.bearingDeg(f, outside.center)), context.getString(R.string.areas_far, outside.name, d))
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = onPick != null

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean = tap.onTouchEvent(event) || super.onTouchEvent(event)

    private fun pointAt(center: GeoPoint, px: Float, py: Float): GeoPoint {
        val mPerPx = AREA_METERS_PER_DP / density
        return GeoPoint(center.lat - py * mPerPx / M_PER_DEG, center.lng + px * mPerPx / (M_PER_DEG * cos(center.lat * PI / 180.0)))
    }

    private companion object {
        const val M_PER_DEG = 111_320.0

        /** Ikon panah ke arah area yang di luar peta (watch-areas.jsx `south_west`). */
        fun directionIcon(bearing: Double): String =
            arrayOf("north", "north_east", "east", "south_east", "south", "south_west", "west", "north_west")[(((bearing % 360 + 360) % 360 + 22.5) / 45.0).toInt() % 8]

        @Suppress("unused") fun near(a: Double, b: Double) = abs(a - b) < 1e-9
    }
}
