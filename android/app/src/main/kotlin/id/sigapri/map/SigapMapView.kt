package id.sigapri.map

import android.content.Context
import android.content.res.Configuration
import android.graphics.PointF
import android.os.Bundle
import android.util.AttributeSet
import android.view.View
import android.widget.FrameLayout
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import id.sigapri.core.model.GeoPoint
import id.sigapri.designsystem.R as DsR
import id.sigapri.designsystem.map.MapCamera
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.view.ClusterPinView
import id.sigapri.designsystem.view.MapPinView
import id.sigapri.designsystem.view.PinGroupPx
import id.sigapri.designsystem.view.UserDotView
import id.sigapri.designsystem.view.clusterPoints
import id.sigapri.designsystem.view.sigapColor
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

/**
 * Peta MapLibre + tile OpenFreeMap untuk layout XML.
 * Google Maps tidak wajib (CLAUDE.md #31) — MapLibre `MapView` sudah berbasis View. [T2] mirip: S11 Maps (`MapView`,
 * `moveCamera`, marker) dengan pustaka peta terbuka.
 * - Style dari `assets/map/` (terang/gelap, versi pudar untuk offline/error). Rotasi, kompas, logo, atribusi bawaan mati;
 *   atribusi "© OpenStreetMap" digambar layar (wajib terlihat).
 * - Overlay: pin kejadian ([MapPinView]), cluster bila jarak < 48 dp ([ClusterPinView]), titik pengguna — diposisikan
 *   ulang dari proyeksi MapLibre setiap kamera bergerak (benar juga saat peta dimiringkan).
 * - Panggil [bindLifecycle] dari Fragment (`viewLifecycleOwner`).
 */
class SigapMapView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : FrameLayout(context, attrs) {

    /** Satu pin kejadian. */
    data class Pin(val id: String, val point: GeoPoint, val category: CategoryKey, val status: id.sigapri.designsystem.model.StatusKey, val count: Int?, val label: String?)

    private val mapView: MapView
    private val overlay = FrameLayout(context).apply { clipChildren = false; clipToPadding = false }
    private var map: MapLibreMap? = null
    private var pins: List<Pin> = emptyList()
    private var user: GeoPoint? = null
    private var muted = false
    private var allowTilt = false
    private var interactive = true
    private var styleUri: String? = null
    private val density = resources.displayMetrics.density

    var onPinClick: (String) -> Unit = {}
    var onClusterClick: (List<Pin>) -> Unit = {}
    /** Dipanggil setiap kamera bergerak (pusat + zoom) dan kemiringan berubah. */
    var onCameraMoved: (MapCamera, Double) -> Unit = { _, _ -> }
    /** Dipanggil saat kamera berhenti bergerak (mis. pemilih lokasi manual). */
    var onCameraIdle: (MapCamera) -> Unit = {}
    /** Ketuk peta di luar pin. */
    var onTap: (GeoPoint) -> Unit = {}

    /** Kamera terakhir yang dilaporkan peta. */
    var camera: MapCamera = MapCamera(-6.1754, 106.8272, MapCamera.DEFAULT_ZOOM)
        private set
    var tilt: Double = 0.0
        private set

    init {
        clipChildren = false
        MapLibre.getInstance(context.applicationContext)
        val options = MapLibreMapOptions.createFromAttributes(context).textureMode(true)
            .foregroundLoadColor(context.sigapColor(DsR.color.sigap_map_land)) // bawaan MapLibre krem
        mapView = MapView(context, options).apply { onCreate(Bundle()) }
        addView(mapView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(overlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        mapView.getMapAsync { m ->
            m.uiSettings.apply {
                isCompassEnabled = false
                isLogoEnabled = false
                isAttributionEnabled = false
                isRotateGesturesEnabled = false
                isTiltGesturesEnabled = allowTilt
            }
            m.setMinZoomPreference(MapCamera.MIN_ZOOM)
            m.setMaxZoomPreference(MapCamera.MAX_ZOOM)
            m.setMaxPitchPreference(MAX_TILT)
            m.cameraPosition = CameraPosition.Builder().target(LatLng(camera.lat, camera.lng)).zoom(camera.zoom).bearing(0.0).tilt(0.0).build()
            m.addOnCameraMoveListener { reportCamera(m) }
            m.addOnCameraIdleListener { reportCamera(m); onCameraIdle(camera) }
            m.addOnMapClickListener { onTap(GeoPoint(it.latitude, it.longitude)); false }
            map = m
            setInteractive(interactive)
            applyStyle()
            layoutOverlay()
        }
    }

    /** Mengikuti siklus hidup Fragment/Activity (MapView wajib menerima onStart/onResume/…). */
    fun bindLifecycle(owner: LifecycleOwner) {
        owner.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = mapView.onStart()
            override fun onResume(owner: LifecycleOwner) = mapView.onResume()
            override fun onPause(owner: LifecycleOwner) = mapView.onPause()
            override fun onStop(owner: LifecycleOwner) = mapView.onStop()
            override fun onDestroy(owner: LifecycleOwner) = mapView.onDestroy()
        })
    }

    /** Peta Beranda boleh dimiringkan (bangunan 3D); peta lain datar. */
    fun setAllowTilt(allow: Boolean) {
        allowTilt = allow
        map?.uiSettings?.isTiltGesturesEnabled = allow
    }

    fun setInteractive(interactive: Boolean) {
        this.interactive = interactive
        map?.uiSettings?.apply {
            setAllGesturesEnabled(interactive)
            isRotateGesturesEnabled = false
            isTiltGesturesEnabled = interactive && allowTilt
        }
    }

    /** Peta pudar untuk offline/error. */
    fun setMuted(muted: Boolean) {
        if (this.muted == muted) return
        this.muted = muted
        applyStyle()
    }

    fun setPins(pins: List<Pin>) {
        this.pins = pins
        layoutOverlay()
    }

    fun setUser(point: GeoPoint?) {
        user = point
        layoutOverlay()
    }

    /** Langsung set kamera awal tanpa animasi (sebelum peta siap juga). */
    fun setCamera(target: MapCamera) {
        camera = target
        map?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(target.lat, target.lng), target.zoom))
    }

    /** Animasi kamera ke [target] (`--dur-long`). */
    fun moveTo(target: MapCamera) {
        val m = map ?: run { camera = target; return }
        m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(target.lat, target.lng), target.zoom), ANIMATION_MS)
    }

    /** Tampilan 3D (miring 55°, zoom ≥ 16,8 agar bangunan timbul) atau kembali datar. */
    fun toggle3d() {
        val m = map ?: return
        if (!allowTilt) return
        val p = m.cameraPosition
        val target = if (tilt > 1.0) 0.0 else TILT_3D
        val zoom = if (target > 0.0) maxOf(p.zoom, ZOOM_3D) else p.zoom
        m.animateCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder(p).tilt(target).zoom(zoom).build()), ANIMATION_MS)
    }

    private fun reportCamera(m: MapLibreMap) {
        val p = m.cameraPosition
        p.target?.let { camera = MapCamera(it.latitude, it.longitude, p.zoom) }
        tilt = p.tilt
        onCameraMoved(camera, tilt)
        layoutOverlay()
    }

    private fun applyStyle() {
        val m = map ?: return // belum siap: getMapAsync memanggil ulang
        val dark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val uri = "asset://map/" + when {
            muted && dark -> "style-offline-gelap.json"
            muted -> "style-offline.json"
            dark -> "style-gelap.json"
            else -> "style-terang.json"
        }
        if (uri == styleUri) return
        styleUri = uri
        m.setStyle(Style.Builder().fromUri(uri))
    }

    private fun layoutOverlay() {
        val m = map ?: return
        if (width == 0) { post { layoutOverlay() }; return }
        overlay.removeAllViews()
        val proj = m.projection
        val margin = 48 * density
        fun visible(p: PointF) = p.x >= -margin && p.y >= -margin && p.x <= width + margin && p.y <= height + margin

        user?.let { u ->
            val p = proj.toScreenLocation(LatLng(u.lat, u.lng))
            if (visible(p)) {
                val dot = UserDotView(context)
                val s = (44 * density).toInt()
                overlay.addView(dot, LayoutParams(s, s).apply { leftMargin = (p.x - s / 2).toInt(); topMargin = (p.y - s / 2).toInt() })
            }
        }
        val points = pins.map { it to proj.toScreenLocation(LatLng(it.point.lat, it.point.lng)) }.filter { visible(it.second) }
        val groups: List<PinGroupPx<Pin>> = clusterPoints(points, CLUSTER_DP * density)
        groups.forEach { g ->
            if (g.isCluster) {
                val v = ClusterPinView(context).apply {
                    bind(g.items.size)
                    setOnClickListener { onClusterClick(g.items) }
                }
                val s = (56 * density).toInt()
                // Pusat cluster di kepala pin (bukan ujung): naik 28 dp seperti PinHeadOffsetY.
                overlay.addView(v, LayoutParams(s, s).apply { leftMargin = (g.x - s / 2).toInt(); topMargin = (g.y - PIN_HEAD_DP * density - s / 2).toInt() })
                v.elevation = 2f
            } else {
                val pin = g.items.single()
                val v = MapPinView(context).apply {
                    bind(pin.category, pin.status, pin.count, pin.label)
                    setOnClickListener { onPinClick(pin.id) }
                }
                val w = (48 * density).toInt()
                val h = (52 * density).toInt()
                overlay.addView(v, LayoutParams(w, h).apply { leftMargin = (g.x - w / 2).toInt(); topMargin = (g.y - h).toInt() })
                v.elevation = 1f
            }
        }
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility == VISIBLE) layoutOverlay()
    }

    companion object {
        private const val MAX_TILT = 60.0
        private const val TILT_3D = 55.0
        private const val ZOOM_3D = 16.8
        private const val CLUSTER_DP = 48f
        private const val PIN_HEAD_DP = 28f
        private val ANIMATION_MS = 350
        const val CLUSTER_ZOOM_STEP = 1.5

        /** Kamera yang memperbesar cluster sehingga pinnya terpisah (+1,5 zoom, home-screen.jsx "Peta diperbesar"). */
        fun zoomInto(items: List<Pin>, current: MapCamera): MapCamera = MapCamera(
            items.map { it.point.lat }.average(),
            items.map { it.point.lng }.average(),
            (current.zoom + CLUSTER_ZOOM_STEP).coerceAtMost(MapCamera.MAX_ZOOM),
        )
    }
}
