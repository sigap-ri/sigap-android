package id.sigapri.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import id.sigapri.core.model.GeoPoint
import id.sigapri.designsystem.component.incident.ClusterPin
import id.sigapri.designsystem.component.incident.MapPin
import id.sigapri.designsystem.component.screen.UserDot
import id.sigapri.designsystem.map.ClusterPinSize
import id.sigapri.designsystem.map.DpPoint
import id.sigapri.designsystem.map.MapCamera
import id.sigapri.designsystem.map.MapProjection
import id.sigapri.designsystem.map.PinGroup
import id.sigapri.designsystem.map.PinHeadOffsetY
import id.sigapri.designsystem.map.StaticMapSurface
import id.sigapri.designsystem.map.centerAt
import id.sigapri.designsystem.map.clusterPins
import id.sigapri.designsystem.map.pinTipAt
import id.sigapri.designsystem.map.userDotAt
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.theme.SigapLayout

/**
 * Keadaan kamera peta. Kamera hanya pusat + zoom (tanpa rotasi/kemiringan) sehingga overlay Compose dan MapLibre
 * memakai proyeksi yang sama ([MapProjection]). [moveTo] meminta renderer menganimasikan kamera.
 */
@Stable
class SigapMapState(initial: MapCamera) {
    var camera: MapCamera by mutableStateOf(initial)
        internal set

    /** Permintaan kamera terakhir untuk renderer (MapLibre menganimasikan, statis langsung lompat). */
    var request: MapCamera? by mutableStateOf(null)
        private set
    var requestSeq: Int by mutableIntStateOf(0)
        private set

    /**
     * Meminta kamera pindah. [camera] TIDAK langsung diubah: MapLibre menganimasikan peta dan melaporkan posisinya lewat
     * [onCameraMoved] (overlay pin ikut bergerak bersama peta); renderer statis langsung menerapkannya.
     */
    fun moveTo(target: MapCamera) {
        request = target
        requestSeq++
    }

    /** Dipanggil renderer saat pengguna menggeser/men-zoom peta. */
    fun onCameraMoved(camera: MapCamera) {
        this.camera = camera
    }

    companion object {
        val Saver: Saver<SigapMapState, List<Double>> = Saver(
            save = { listOf(it.camera.lat, it.camera.lng, it.camera.zoom) },
            restore = { SigapMapState(MapCamera(it[0], it[1], it[2])) },
        )
    }
}

@Composable
fun rememberSigapMapState(initial: () -> MapCamera): SigapMapState =
    rememberSaveable(saver = SigapMapState.Saver) { SigapMapState(initial()) }

/** Penggambar latar peta. Aplikasi: [MapLibreRenderer]; preview & screenshot test: [StaticMapRenderer]. */
interface MapRenderer {
    @Composable
    fun Render(state: SigapMapState, muted: Boolean, interactive: Boolean, modifier: Modifier)
}

object StaticMapRenderer : MapRenderer {
    @Composable
    override fun Render(state: SigapMapState, muted: Boolean, interactive: Boolean, modifier: Modifier) {
        LaunchedEffect(state.requestSeq) { state.request?.let(state::onCameraMoved) }
        StaticMapSurface(modifier, muted)
    }
}

val LocalMapRenderer = staticCompositionLocalOf<MapRenderer> { MapLibreRenderer }

/** Satu pin kejadian di peta. */
data class MapPinUi(
    val id: String,
    val point: GeoPoint,
    val category: CategoryKey,
    val status: StatusKey,
    val count: Int?,
    val label: String?,
)

/**
 * Peta + overlay: pin kejadian (komponen DS [MapPin]) di posisi proyeksi, cluster bila jarak < 48 dp
 * ([clusterPins]), dan titik pengguna. Overlay hanya menangkap ketukan pada pin; geser/zoom tetap milik peta.
 */
@Composable
fun SigapMap(
    state: SigapMapState,
    pins: List<MapPinUi>,
    modifier: Modifier = Modifier,
    user: GeoPoint? = null,
    muted: Boolean = false,
    selectedId: String? = null,
    onPinClick: (String) -> Unit = {},
    onClusterClick: (PinGroup<MapPinUi>) -> Unit = {},
) {
    val renderer = LocalMapRenderer.current
    BoxWithConstraints(modifier.fillMaxSize()) {
        renderer.Render(state, muted, interactive = true, modifier = Modifier.fillMaxSize())
        val projection = remember(state.camera, maxWidth, maxHeight) { MapProjection(state.camera, maxWidth, maxHeight) }
        val groups = remember(projection, pins) {
            val visible = pins
                .map { it to projection.toScreen(it.point.lat, it.point.lng) }
                .filter { (_, p) -> projection.isVisible(p, SigapLayout.clusterDistance) }
            clusterPins(visible)
        }
        Box(Modifier.fillMaxSize()) {
            user?.let {
                val p: DpPoint = projection.toScreen(it.lat, it.lng)
                if (projection.isVisible(p)) UserDot(Modifier.userDotAt(p.x, p.y))
            }
            groups.forEach { g ->
                if (g.isCluster) {
                    ClusterPin(
                        count = g.items.size,
                        categories = g.items.map { it.category }.distinct(),
                        modifier = Modifier.centerAt(g.x, g.y - PinHeadOffsetY, ClusterPinSize),
                        onClick = { onClusterClick(g) },
                    )
                } else {
                    val pin = g.items.single()
                    MapPin(
                        category = pin.category,
                        status = pin.status,
                        count = pin.count,
                        label = pin.label,
                        selected = pin.id == selectedId,
                        modifier = Modifier.pinTipAt(g.x, g.y),
                        onClick = { onPinClick(pin.id) },
                    )
                }
            }
        }
    }
}

/** Kamera yang memperbesar cluster sehingga pinnya terpisah (+1,5 zoom, home-screen.jsx "Peta diperbesar"). */
fun zoomInto(group: PinGroup<MapPinUi>, current: MapCamera): MapCamera {
    val lat = group.items.map { it.point.lat }.average()
    val lng = group.items.map { it.point.lng }.average()
    return MapCamera(lat, lng, (current.zoom + CLUSTER_ZOOM_STEP).coerceAtMost(MapCamera.MAX_ZOOM))
}

const val CLUSTER_ZOOM_STEP = 1.5
