package id.sigapri.core.data.geo

import id.sigapri.core.model.GeoPoint
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Perhitungan jarak/arah sederhana (haversine) untuk radius konfirmasi 500 m, geser pin 150 m, penggabungan 300 m. */
object Geo {
    private const val EARTH_RADIUS_M = 6_371_000.0

    fun distanceM(a: GeoPoint, b: GeoPoint): Double {
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLng = Math.toRadians(b.lng - a.lng)
        val h = sin(dLat / 2).let { it * it } +
            cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLng / 2).let { it * it }
        return 2 * EARTH_RADIUS_M * atan2(sqrt(h), sqrt(1 - h))
    }

    /** Arah dari [from] ke [to] dalam derajat (0 = utara, searah jarum jam). */
    fun bearingDeg(from: GeoPoint, to: GeoPoint): Double {
        val lat1 = Math.toRadians(from.lat)
        val lat2 = Math.toRadians(to.lat)
        val dLng = Math.toRadians(to.lng - from.lng)
        val y = sin(dLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
        return (Math.toDegrees(atan2(y, x)) + 360) % 360
    }

    /** Titik pada jarak [distanceM] dan arah [bearingDeg] dari [origin]. */
    fun offset(origin: GeoPoint, bearingDeg: Double, distanceM: Double): GeoPoint {
        val b = Math.toRadians(bearingDeg)
        val d = distanceM / EARTH_RADIUS_M
        val lat1 = Math.toRadians(origin.lat)
        val lng1 = Math.toRadians(origin.lng)
        val lat2 = kotlin.math.asin(sin(lat1) * cos(d) + cos(lat1) * sin(d) * cos(b))
        val lng2 = lng1 + atan2(sin(b) * sin(d) * cos(lat1), cos(d) - sin(lat1) * sin(lat2))
        return GeoPoint(Math.toDegrees(lat2), Math.toDegrees(lng2))
    }

    /** Batasi [target] agar paling jauh [maxM] dari [origin] (geser pin maks 150 m). */
    fun clamp(origin: GeoPoint, target: GeoPoint, maxM: Double): GeoPoint {
        val d = distanceM(origin, target)
        return if (d <= maxM) target else offset(origin, bearingDeg(origin, target), maxM)
    }
}
