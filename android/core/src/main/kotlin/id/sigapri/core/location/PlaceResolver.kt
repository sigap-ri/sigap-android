package id.sigapri.core.location

import id.sigapri.core.model.GeoPoint

/** Nama tempat untuk titik laporan: jalan ("Jl. Kemanggisan Raya") dan wilayah ("Kemanggisan, Palmerah, Jakarta Barat"). */
data class PlaceName(val street: String?, val area: String?)

/**
 * Reverse geocode titik pin di form Lapor (api-gaps G5). Prod: `Geocoder` perangkat (butuh jaringan; offline →
 * null dan alamat dilengkapi server setelah laporan terkirim). Mock: tempat terdekat dari fixture.
 */
fun interface PlaceResolver {
    suspend fun placeAt(point: GeoPoint): PlaceName?
}
