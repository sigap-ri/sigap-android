package id.sigapri.designsystem.map

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Proyeksi Web Mercator (tile 512 dp, sama dengan MapLibre) dan pengelompokan pin < 48 dp. */
class MapMathTest {
    private val camera = MapCamera(-6.2249, 106.8667, MapCamera.DEFAULT_ZOOM)
    private val projection = MapProjection(camera, 360.dp, 800.dp)

    @Test
    fun pusatKameraBeradaDiTengahViewport() {
        val p = projection.toScreen(camera.lat, camera.lng)
        assertEquals(180f, p.x.value, 0.01f)
        assertEquals(400f, p.y.value, 0.01f)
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
    fun utaraKeAtasTimurKeKanan() {
        val north = projection.toScreen(camera.lat + 0.001, camera.lng)
        val east = projection.toScreen(camera.lat, camera.lng + 0.001)
        assertTrue(north.y.value < 400f)
        assertTrue(east.x.value > 180f)
    }

    @Test
    fun pinBerjarakKurangDari48dpDigabung() {
        val groups = clusterPins(
            listOf(
                "a" to DpPoint(100.dp, 100.dp),
                "b" to DpPoint(130.dp, 100.dp), // 30 dp dari a → satu cluster
                "c" to DpPoint(200.dp, 100.dp), // 85 dp dari pusat (a,b) → terpisah
            ),
        )
        assertEquals(2, groups.size)
        val cluster = groups.first { it.isCluster }
        assertEquals(listOf("a", "b"), cluster.items)
        assertEquals(115f, cluster.x.value, 0.01f)
        assertEquals(listOf("c"), groups.first { !it.isCluster }.items)
    }

    @Test
    fun clusterYangMenjadiBerdekatanDigabungLagi() {
        // d bergabung ke c (pusat 70), b ke a (pusat 23); kedua pusat lalu berjarak 47 < 48 → satu cluster berisi empat.
        val groups = clusterPins(
            listOf(
                "a" to DpPoint(0.dp, 0.dp),
                "c" to DpPoint(90.dp, 0.dp),
                "d" to DpPoint(50.dp, 0.dp),
                "b" to DpPoint(46.dp, 0.dp),
            ),
        )
        assertEquals(1, groups.size)
        assertEquals(4, groups.single().items.size)
    }

    @Test
    fun pinBerjarakTepat48dpTidakDigabung() {
        val groups = clusterPins(listOf(1 to DpPoint(0.dp, 0.dp), 2 to DpPoint(48.dp, 0.dp)))
        assertEquals(2, groups.size)
    }
}
