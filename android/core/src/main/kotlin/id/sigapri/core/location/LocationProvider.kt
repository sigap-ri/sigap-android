package id.sigapri.core.location

import id.sigapri.core.model.GeoPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Lokasi pengguna terakhir yang diketahui. [areaLabel] = kelurahan untuk copy ("… · Kampung Melayu"), bila ada. */
data class UserLocation(val point: GeoPoint, val areaLabel: String? = null, val accuracyM: Int? = null)

/**
 * Sumber lokasi pengguna. Hanya "saat aplikasi digunakan" — tidak ada pelacakan latar belakang (CLAUDE.md » Aturan
 * produk). Prod: LocationManager perangkat (izin diminta di Tahap 6); mock: lokasi fixture + preset menu debug.
 * Null = belum diketahui (izin ditolak / belum ada fix): tombol "Saya melihat ini" tidak aktif.
 */
interface LocationProvider {
    val current: StateFlow<UserLocation?>

    /**
     * Meminta fix baru (dipanggil saat layar dibuka / tombol "Lokasi saya"). Bawaan kosong: penyedia lokasi tetap
     * (mock, uji) tidak punya fix baru untuk diminta; penyedia perangkat (prod) menimpanya.
     */
    @Suppress("EmptyMethod")
    suspend fun refresh() {}

    companion object {
        /** Pusat cadangan bila lokasi belum diketahui (izin belum diberikan): Monas, Jakarta Pusat. */
        val DEFAULT_CENTER = GeoPoint(-6.1754, 106.8272)
    }
}

/** Lokasi tetap yang bisa diganti — varian mock (preset debug) dan uji. */
class FixedLocationProvider(initial: UserLocation?) : LocationProvider {
    private val state = MutableStateFlow(initial)
    override val current: StateFlow<UserLocation?> = state.asStateFlow()
    fun set(location: UserLocation?) { state.value = location }
}
