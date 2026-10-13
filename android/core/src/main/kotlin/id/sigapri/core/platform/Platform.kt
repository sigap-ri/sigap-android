package id.sigapri.core.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.util.UUID

/** Jam yang bisa diganti di uji. `reported_at` laporan diambil dari jam HP (UTC) lewat sini. */
fun interface SigapClock {
    fun now(): Instant

    companion object {
        val System: SigapClock = SigapClock { Instant.now() }
    }
}

/** Pembuat ID laporan/foto: UUID v4 di klien, dipakai sebagai kunci idempotensi (daftar-kesepakatan #3). */
fun interface IdGenerator {
    fun newId(): String

    companion object {
        val Random: IdGenerator = IdGenerator { UUID.randomUUID().toString() }
    }
}

/**
 * Kondisi jaringan untuk simulator di varian mock (Tahap 3 · menu debug). [SERVER_DOWN]: perangkat online tetapi
 * server tidak merespons (Beranda — error: "Server SIGAP RI tidak merespons").
 */
enum class NetworkCondition { ONLINE, OFFLINE, FLAKY, SLOW, SERVER_DOWN }

/**
 * Status konektivitas yang dipakai UI (banner offline, sheet "Ada laporan serupa" hanya saat online) dan repository.
 * Varian prod: dari ConnectivityManager. Varian mock: gabungan konektivitas perangkat + [NetworkSimulator].
 */
interface ConnectivityStatus {
    val isOnline: StateFlow<Boolean>
}

/** Simulator jaringan (varian mock): diubah dari menu debug; memengaruhi setiap panggilan backend palsu. */
class NetworkSimulator(initial: NetworkCondition = NetworkCondition.ONLINE) : ConnectivityStatus {
    private val _condition = MutableStateFlow(initial)
    val condition: StateFlow<NetworkCondition> = _condition.asStateFlow()
    private val _online = MutableStateFlow(initial != NetworkCondition.OFFLINE)
    override val isOnline: StateFlow<Boolean> = _online.asStateFlow()

    fun set(condition: NetworkCondition) {
        _condition.value = condition
        _online.value = condition != NetworkCondition.OFFLINE
    }
}
