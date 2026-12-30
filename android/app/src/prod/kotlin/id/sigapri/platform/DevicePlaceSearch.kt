package id.sigapri.platform

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import id.sigapri.core.data.geo.Geo
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.SearchResult
import id.sigapri.core.model.SearchResultKind
import id.sigapri.prod.PlaceSearch
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Pencarian tempat di Jakarta lewat `Geocoder` perangkat (butuh jaringan; tanpa layanan geocoder → kosong). */
class DevicePlaceSearch(private val context: Context) : PlaceSearch {
    override suspend fun search(query: String, near: GeoPoint): List<SearchResult> = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext emptyList()
        lookup(query).filter { it.hasLatitude() && it.hasLongitude() }.map { a ->
            val point = GeoPoint(a.latitude, a.longitude)
            val area = listOfNotNull(a.subLocality, a.locality, a.subAdminArea).distinct()
            val name = a.thoroughfare ?: a.featureName ?: area.firstOrNull() ?: query
            SearchResult(
                kind = if (a.thoroughfare != null) SearchResultKind.STREET else if (name in area) SearchResultKind.AREA else SearchResultKind.PLACE,
                name = name,
                adminHierarchy = area.filter { it != name }.joinToString(", "),
                distanceM = Geo.distanceM(near, point).roundToInt(),
                center = point,
            )
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun lookup(query: String): List<Address> {
        val geocoder = Geocoder(context, Locale.forLanguageTag("id-ID"))
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocationName(query, MAX, SOUTH, WEST, NORTH, EAST, object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<Address>) { if (cont.isActive) cont.resume(addresses) }
                    override fun onError(errorMessage: String?) { if (cont.isActive) cont.resume(emptyList()) }
                })
            }
        } else {
            geocoder.getFromLocationName(query, MAX, SOUTH, WEST, NORTH, EAST).orEmpty()
        }
    }

    private companion object {
        const val MAX = 5

        /** Kotak batas DKI Jakarta daratan. */
        const val SOUTH = -6.38
        const val WEST = 106.68
        const val NORTH = -6.08
        const val EAST = 106.98
    }
}
