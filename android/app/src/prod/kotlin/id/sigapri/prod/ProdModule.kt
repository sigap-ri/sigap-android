package id.sigapri.prod

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import id.sigapri.BuildConfig
import id.sigapri.core.data.local.OutboxDao
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.IncidentBackend
import id.sigapri.core.data.remote.OfficerBackend
import id.sigapri.core.data.remote.ReportBackend
import id.sigapri.core.data.remote.SessionGatedUserBackend
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.data.repository.ReportRepository
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.location.PlaceResolver
import id.sigapri.core.platform.ConnectivityStatus
import id.sigapri.core.settings.FeatureFlags
import id.sigapri.core.work.OutboxScheduler
import id.sigapri.navigation.FlavorNavigation
import id.sigapri.platform.AppStartup
import id.sigapri.platform.DeviceConnectivity
import id.sigapri.platform.DeviceGeocoder
import id.sigapri.platform.DeviceLocationProvider
import id.sigapri.platform.DevicePlaceSearch
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import javax.inject.Singleton

/** Varian prod: REST sigap-be lewat Retrofit (`sigap.api.url` di local.properties) + konektivitas perangkat. */
@Module
@InstallIn(SingletonComponent::class)
object ProdModule {
    /** Tanpa `sigap.api.url`, semua panggilan gagal sebagai IOException: laporan tetap tersimpan di outbox. */
    @Provides @Singleton
    fun clients(@ApplicationContext context: Context): SigapBeClients =
        createSigapBeClients(BuildConfig.SIGAP_API_URL.ifBlank { "https://belum-dikonfigurasi.invalid" }, PrefsSessionStore(context))

    @Provides @Singleton
    fun backend(@ApplicationContext context: Context, clients: SigapBeClients): ProdBackend =
        SigapBeBackend(clients, PrefsAreaStore(context), DevicePlaceSearch(context))

    @Provides @Singleton fun featureFlags(): FeatureFlags = FeatureFlags(fullBackend = false)

    @Provides fun incidentBackend(b: ProdBackend): IncidentBackend = b
    @Provides fun reportBackend(b: ProdBackend): ReportBackend = b
    /** Data akun hanya saat masuk (tamu: tanpa Area Pantau/notifikasi) — sama dengan varian mock. */
    @Provides fun userBackend(b: ProdBackend, auth: AuthBackend): UserBackend = SessionGatedUserBackend(b, auth)
    @Provides fun officerBackend(b: ProdBackend): OfficerBackend = b

    @Provides @Singleton
    fun auth(clients: SigapBeClients): AuthBackend = SigapBeAuth(clients)

    @Provides @Singleton
    fun connectivity(@ApplicationContext context: Context): ConnectivityStatus = DeviceConnectivity(context)

    @Provides @Singleton
    fun startup(auth: AuthBackend, reports: ReportRepository, scheduler: OutboxScheduler, dao: OutboxDao): AppStartup = AppStartup { scope ->
        // Setiap ada sesi: isi "Laporan Saya" di perangkat baru dan kirim laporan yang menunggu akun.
        scope.launch {
            auth.session.filterNotNull().collect {
                runCatching { reports.importServerReports() }
                scheduler.reconcile(dao, replace = true)
            }
        }
    }

    @Provides @Singleton
    fun location(@ApplicationContext context: Context): LocationProvider = DeviceLocationProvider(context)

    @Provides @Singleton
    fun placeResolver(@ApplicationContext context: Context): PlaceResolver = DeviceGeocoder(context)

    /** Varian prod tidak punya menu debug. */
    @Provides @Singleton
    fun flavorNavigation(): FlavorNavigation = object : FlavorNavigation {}
}
