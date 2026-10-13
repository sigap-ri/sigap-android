package id.sigapri.prod

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import id.sigapri.BuildConfig
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.IncidentBackend
import id.sigapri.core.data.remote.OfficerBackend
import id.sigapri.core.data.remote.ReportBackend
import id.sigapri.core.data.remote.SessionGatedUserBackend
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.location.PlaceResolver
import id.sigapri.core.platform.ConnectivityStatus
import id.sigapri.navigation.FlavorNavigation
import id.sigapri.platform.AppStartup
import id.sigapri.platform.DeviceConnectivity
import id.sigapri.platform.DeviceGeocoder
import id.sigapri.platform.DeviceLocationProvider
import javax.inject.Singleton

/** Varian prod: Supabase (kredensial dari local.properties) + konektivitas perangkat. */
@Module
@InstallIn(SingletonComponent::class)
object ProdModule {
    /** Satu klien Supabase untuk data dan Auth (sesi yang sama dipakai RPC). */
    private val supabase by lazy { createSigapSupabase(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY) }
    private fun client() = supabase

    @Provides @Singleton
    fun backend(): ProdBackend =
        if (BuildConfig.SUPABASE_URL.isBlank() || BuildConfig.SUPABASE_ANON_KEY.isBlank()) UnconfiguredBackend() else SupabaseBackend(client())

    @Provides fun incidentBackend(b: ProdBackend): IncidentBackend = b
    @Provides fun reportBackend(b: ProdBackend): ReportBackend = b
    /** Data akun hanya saat masuk (tamu: tanpa Area Pantau/notifikasi) — sama dengan varian mock. */
    @Provides fun userBackend(b: ProdBackend, auth: AuthBackend): UserBackend = SessionGatedUserBackend(b, auth)
    @Provides fun officerBackend(b: ProdBackend): OfficerBackend = b

    @Provides @Singleton
    fun auth(): AuthBackend =
        if (BuildConfig.SUPABASE_URL.isBlank() || BuildConfig.SUPABASE_ANON_KEY.isBlank()) UnconfiguredAuth() else SupabaseAuth(client())

    @Provides @Singleton
    fun connectivity(@ApplicationContext context: Context): ConnectivityStatus = DeviceConnectivity(context)

    @Provides @Singleton
    fun startup(): AppStartup = AppStartup { }

    @Provides @Singleton
    fun location(@ApplicationContext context: Context): LocationProvider = DeviceLocationProvider(context)

    @Provides @Singleton
    fun placeResolver(@ApplicationContext context: Context): PlaceResolver = DeviceGeocoder(context)

    /** Varian prod tidak punya menu debug. */
    @Provides @Singleton
    fun flavorNavigation(): FlavorNavigation = object : FlavorNavigation {}
}
