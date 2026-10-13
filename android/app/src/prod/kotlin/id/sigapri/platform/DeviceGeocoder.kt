package id.sigapri.platform

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import id.sigapri.core.location.PlaceName
import id.sigapri.core.location.PlaceResolver
import id.sigapri.core.model.GeoPoint
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Reverse geocode titik pin form Lapor lewat `Geocoder` perangkat (varian prod). Biasanya butuh jaringan; gagal atau
 * offline → null, dan alamat dilengkapi server dari `report_status` setelah laporan terkirim (api-gaps G5).
 */
class DeviceGeocoder(private val context: Context) : PlaceResolver {
    override suspend fun placeAt(point: GeoPoint): PlaceName? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        withTimeoutOrNull(TIMEOUT) {
            runCatching { lookup(point) }.getOrNull()?.let { a ->
                val street = a.thoroughfare ?: a.featureName
                val area = listOfNotNull(a.subLocality, a.locality, a.subAdminArea).distinct().joinToString(", ").ifEmpty { null }
                if (street == null && area == null) null else PlaceName(street, area)
            }
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun lookup(p: GeoPoint): Address? {
        val geocoder = Geocoder(context, Locale.forLanguageTag("id-ID"))
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(p.lat, p.lng, 1) { list -> if (cont.isActive) cont.resume(list.firstOrNull()) }
            }
        } else {
            geocoder.getFromLocation(p.lat, p.lng, 1)?.firstOrNull()
        }
    }

    private companion object { val TIMEOUT = 4_000.milliseconds }
}
