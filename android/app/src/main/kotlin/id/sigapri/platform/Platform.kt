package id.sigapri.platform

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import id.sigapri.core.platform.ConnectivityStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Hook start per flavor (mock: simulator & data contoh; prod: impor laporan dan kirim ulang outbox setelah masuk). Dipanggil sekali dari [id.sigapri.SigapApp]. */
fun interface AppStartup {
    suspend fun onStart(scope: CoroutineScope)
}

/**
 * Konektivitas perangkat dari ConnectivityManager (dipantau lewat NetworkCallback, bukan polling).
 * "Online" = ada jaringan dengan kapabilitas INTERNET yang tervalidasi.
 */
class DeviceConnectivity(context: Context) : ConnectivityStatus {
    private val manager = context.getSystemService(ConnectivityManager::class.java)
    private val online = MutableStateFlow(currentlyOnline())
    override val isOnline: StateFlow<Boolean> = online.asStateFlow()

    init {
        val request = NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
        manager?.registerNetworkCallback(
            request,
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) { online.value = currentlyOnline() }
                override fun onLost(network: Network) { online.value = currentlyOnline() }
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { online.value = currentlyOnline() }
            },
        )
    }

    private fun currentlyOnline(): Boolean {
        val caps = manager?.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}
