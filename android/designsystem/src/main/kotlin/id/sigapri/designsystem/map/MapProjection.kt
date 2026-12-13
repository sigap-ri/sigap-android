package id.sigapri.designsystem.map

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

/** Posisi kamera peta: pusat (derajat WGS84) dan zoom MapLibre. Rotasi selalu 0. */
data class MapCamera(val lat: Double, val lng: Double, val zoom: Double) {
    companion object {
        /**
         * Zoom awal Beranda: ±4,75 m per dp di Jakarta, setara skala prototipe (350 m ≈ 74 px di map-view.jsx),
         * sehingga radius 2 km pas di layar 360 dp.
         */
        const val DEFAULT_ZOOM = 14.0
        const val MIN_ZOOM = 9.0
        const val MAX_ZOOM = 18.0
    }
}

/** Titik layar dalam dp relatif pojok kiri atas viewport. */
data class DpPoint(val x: Double, val y: Double)

/**
 * Proyeksi Web Mercator dengan tile 512 dp — sama dengan MapLibre Android saat rotasi & kemiringan 0. Ukuran viewport
 * [width] × [height] dalam dp. Dipakai untuk skala peta (pemilih lokasi, Area Pantau) dan uji matematika peta.
 */
class MapProjection(val camera: MapCamera, val width: Double, val height: Double) {
    private val worldSize = TILE_DP * 2.0.pow(camera.zoom)
    private val centerX = worldX(camera.lng)
    private val centerY = worldY(camera.lat)

    private fun worldX(lng: Double) = (lng + 180.0) / 360.0 * worldSize
    private fun worldY(lat: Double): Double {
        val rad = lat.coerceIn(-MAX_LAT, MAX_LAT) * PI / 180.0
        return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * worldSize
    }

    fun toScreen(lat: Double, lng: Double): DpPoint = DpPoint(worldX(lng) - centerX + width / 2.0, worldY(lat) - centerY + height / 2.0)

    /** Kebalikan [toScreen]: (lat, lng) untuk titik layar. */
    fun fromScreen(x: Double, y: Double): Pair<Double, Double> {
        val wx = x - width / 2.0 + centerX
        val wy = y - height / 2.0 + centerY
        val lng = wx / worldSize * 360.0 - 180.0
        val n = PI - 2.0 * PI * wy / worldSize
        val lat = 180.0 / PI * atan(0.5 * (exp(n) - exp(-n)))
        return lat to lng
    }

    /** Meter per dp di pusat kamera. */
    val metersPerDp: Double get() = EARTH_CIRCUMFERENCE_M * cos(camera.lat * PI / 180.0) / worldSize

    fun isVisible(p: DpPoint, margin: Double = 0.0): Boolean =
        p.x >= -margin && p.y >= -margin && p.x <= width + margin && p.y <= height + margin

    companion object {
        const val TILE_DP = 512.0
        private const val MAX_LAT = 85.05112878
        private const val EARTH_CIRCUMFERENCE_M = 40_075_016.686

        /** Zoom yang menghasilkan [metersPerDp] di lintang [lat] (mis. pemilih lokasi: 150 m = 78 dp). */
        fun zoomFor(lat: Double, metersPerDp: Double): Double =
            ln(EARTH_CIRCUMFERENCE_M * cos(lat * PI / 180.0) / metersPerDp / TILE_DP) / ln(2.0)
    }
}
