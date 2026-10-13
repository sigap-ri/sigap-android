package id.sigapri.map

import android.content.Context
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import id.sigapri.designsystem.map.MapCamera
import id.sigapri.designsystem.theme.LocalSigapDarkTheme
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

/**
 * Peta MapLibre + tile OpenFreeMap. Style dari `assets/map/` (tools/map-style/gen-styles.mjs: warna token `map-*`,
 * varian gelap & offline). Rotasi, kemiringan, kompas, logo, dan atribusi bawaan dimatikan — atribusi
 * "© OpenStreetMap" digambar sendiri ([id.sigapri.designsystem.component.screen.OsmAttribution]) dan selalu terlihat.
 * Tile yang pernah dimuat tersimpan di cache MapLibre sehingga peta tetap tampil saat offline.
 */
object MapLibreRenderer : MapRenderer {
    @Composable
    override fun Render(state: SigapMapState, muted: Boolean, interactive: Boolean, modifier: Modifier) {
        val context = LocalContext.current
        val dark = LocalSigapDarkTheme.current
        val styleUri = "asset://map/" + styleAsset(dark, muted)
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        var map by remember { mutableStateOf<MapLibreMap?>(null) }
        val view = remember { createMapView(context) }

        DisposableEffect(lifecycle, view) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> view.onStart()
                    Lifecycle.Event.ON_RESUME -> view.onResume()
                    Lifecycle.Event.ON_PAUSE -> view.onPause()
                    Lifecycle.Event.ON_STOP -> view.onStop()
                    else -> Unit
                }
            }
            lifecycle.addObserver(observer)
            view.getMapAsync { m ->
                m.uiSettings.apply {
                    isCompassEnabled = false
                    isLogoEnabled = false
                    isAttributionEnabled = false
                }
                m.setMinZoomPreference(MapCamera.MIN_ZOOM)
                m.setMaxZoomPreference(MapCamera.MAX_ZOOM)
                val c = state.camera
                m.cameraPosition = CameraPosition.Builder().target(LatLng(c.lat, c.lng)).zoom(c.zoom).bearing(0.0).tilt(0.0).build()
                m.addOnCameraMoveListener {
                    val p = m.cameraPosition
                    p.target?.let { t -> state.onCameraMoved(MapCamera(t.latitude, t.longitude, p.zoom)) }
                }
                map = m
            }
            onDispose {
                lifecycle.removeObserver(observer)
                view.onStop()
                view.onDestroy()
            }
        }
        LaunchedEffect(map, styleUri) { map?.setStyle(Style.Builder().fromUri(styleUri)) }
        // Peta pemilih lokasi form Lapor tidak bisa digeser saat pin yang digeser (mode GPS); rotasi & kemiringan
        // selalu mati agar proyeksi overlay tetap sama.
        LaunchedEffect(map, interactive) {
            map?.uiSettings?.apply {
                setAllGesturesEnabled(interactive)
                isRotateGesturesEnabled = false
                isTiltGesturesEnabled = false
            }
        }
        LaunchedEffect(map, state.requestSeq) {
            val m = map ?: return@LaunchedEffect
            val target = state.request ?: return@LaunchedEffect
            m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(target.lat, target.lng), target.zoom), ANIMATION_MS)
        }
        AndroidView(factory = { view }, modifier = modifier)
    }

    private fun createMapView(context: Context): MapView {
        MapLibre.getInstance(context.applicationContext)
        return MapView(context).apply { onCreate(Bundle()) }
    }

    private fun styleAsset(dark: Boolean, muted: Boolean) = when {
        muted && dark -> "style-offline-gelap.json"
        muted -> "style-offline.json"
        dark -> "style-gelap.json"
        else -> "style-terang.json"
    }

    /** `--dur-long` (motion.css) untuk animasi kamera. */
    private val ANIMATION_MS = id.sigapri.designsystem.theme.SigapMotion.durLong
}
