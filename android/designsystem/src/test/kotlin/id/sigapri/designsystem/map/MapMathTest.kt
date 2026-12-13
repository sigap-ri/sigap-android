package id.sigapri.designsystem.map

import android.graphics.PointF
import id.sigapri.designsystem.view.clusterPoints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Proyeksi Web Mercator (tile 512 dp, sama dengan MapLibre) dan pengelompokan pin < 48 dp (`clusterPoints`). */
@RunWith(RobolectricTestRunner::class)
class MapMathTest {
    private val camera = MapCamera(-6.2249, 106.8667, MapCamera.DEFAULT_ZOOM)
    private val projection = MapProjection(camera, 360.0, 800.0)

    @Test
    fun pusatKameraBeradaDiTengahViewport() {
        val p = projection.toScreen(camera.lat, camera.lng)
        assertEquals(180.0, p.x, 0.01)
        assertEquals(400.0, p.y, 0.01)
    }

    @Test
    fun fromScreenAdalahKebalikanToScreen() {
        val p = projection.toScreen(-6.2218, 106.8659)
        val (lat, lng) = projection.fromScreen(p.x, p.y)
        assertEquals(-6.2218, lat, 1e-6)
        assertEquals(106.8659, lng, 1e-6)
    }

    @Test
    fun skalaZoomAwalSetaraPrototipe() {
        // map-view.jsx: 350 m ≈ 74 px → ±4,7 m/px. Zoom 14 di Jakarta ≈ 4,75 m/dp.
        assertEquals(4.75, projection.metersPerDp, 0.05)
    }

    @Test
    fun zoomForMenghasilkanSkalaYangDiminta() {
        // Pemilih lokasi: lingkaran 78 dp = 150 m.
        val z = MapProjection.zoomFor(camera.lat, 150.0 / 78.0)
        assertEquals(150.0 / 78.0, MapProjection(MapCamera(camera.lat, camera.lng, z), 360.0, 208.0).metersPerDp, 1e-6)
    }

    @Test
    fun utaraKeAtasTimurKeKanan() {
        val north = projection.toScreen(camera.lat + 0.001, camera.lng)
        val east = projection.toScreen(camera.lat, camera.lng + 0.001)
        assertTrue(north.y < 400.0)
        assertTrue(east.x > 180.0)
    }

    @Test
    fun pinBerjarakKurangDari48Digabung() {
        val groups = clusterPoints(
            listOf("a" to PointF(100f, 100f), "b" to PointF(130f, 100f), "c" to PointF(200f, 100f)),
            48f,
        )
        assertEquals(2, groups.size)
        val cluster = groups.first { it.isCluster }
        assertEquals(listOf("a", "b"), cluster.items)
        assertEquals(115f, cluster.x, 0.01f)
        assertEquals(listOf("c"), groups.first { !it.isCluster }.items)
    }

    @Test
    fun pinBerjarakTepat48TidakDigabung() {
        val groups = clusterPoints(listOf(1 to PointF(0f, 0f), 2 to PointF(48f, 0f)), 48f)
        assertEquals(2, groups.size)
    }
}
