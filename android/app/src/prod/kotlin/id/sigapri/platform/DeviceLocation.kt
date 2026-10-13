package id.sigapri.platform

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.location.UserLocation
import id.sigapri.core.model.GeoPoint
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Lokasi perangkat lewat LocationManager (tanpa Google Play Services), hanya saat aplikasi digunakan: fix diminta
 * ketika layar dibuka atau tombol "Lokasi saya" ditekan — tidak ada pelacakan latar belakang (CLAUDE.md » Aturan
 * produk). Tanpa izin lokasi (diminta di onboarding, Tahap 6) → null. Nama kelurahan dari Geocoder bila tersedia.
 */
class DeviceLocationProvider(private val context: Context) : LocationProvider {
    private val state = MutableStateFlow<UserLocation?>(null)
    override val current: StateFlow<UserLocation?> = state.asStateFlow()
    private val manager = context.getSystemService(LocationManager::class.java)

    private fun granted(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    override suspend fun refresh() {
        val lm = manager ?: return
        if (!granted()) return
        val providers = lm.getProviders(true)
        providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }?.let { publish(it) }
        val provider = when {
            LocationManager.GPS_PROVIDER in providers -> LocationManager.GPS_PROVIDER
            LocationManager.NETWORK_PROVIDER in providers -> LocationManager.NETWORK_PROVIDER
            else -> return
        }
        val fresh: Location? = withTimeoutOrNull(FIX_TIMEOUT) {
            suspendCancellableCoroutine { cont ->
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                LocationManagerCompat.getCurrentLocation(
                    lm,
                    provider,
                    signal,
                    ContextCompat.getMainExecutor(context),
                    { loc -> if (cont.isActive) cont.resume(loc) },
                )
            }
        }
        if (fresh != null) publish(fresh)
    }

    private suspend fun publish(loc: Location) {
        val point = GeoPoint(loc.latitude, loc.longitude)
        state.value = UserLocation(point, state.value?.areaLabel, if (loc.hasAccuracy()) loc.accuracy.roundToInt() else null)
        val area = areaOf(point)
        if (area != null) state.value = state.value?.copy(areaLabel = area)
    }

    @Suppress("DEPRECATION")
    private suspend fun areaOf(p: GeoPoint): String? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        runCatching {
            val geocoder = Geocoder(context, Locale.forLanguageTag("id-ID"))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(p.lat, p.lng, 1) { list -> if (cont.isActive) cont.resume(list.firstOrNull()?.subLocality) }
                }
            } else {
                geocoder.getFromLocation(p.lat, p.lng, 1)?.firstOrNull()?.subLocality
            }
        }.getOrNull()
    }

    private companion object { val FIX_TIMEOUT = 10_000.milliseconds }
}
