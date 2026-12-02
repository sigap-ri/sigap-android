package id.sigapri.prod

import android.content.Context
import android.os.Build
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
import id.sigapri.platform.PhotoUrls
import id.sigapri.prod.api.IncidentApi
import id.sigapri.prod.api.OfficerApi
import id.sigapri.prod.api.ReportApi
import id.sigapri.prod.api.TusUploader
import id.sigapri.prod.api.UserApi
import id.sigapri.prod.auth.EncryptedTokenStore
import id.sigapri.prod.auth.RestAuth
import id.sigapri.prod.auth.SessionManager
import id.sigapri.prod.net.ApiClient
import id.sigapri.prod.net.HttpTransport
import id.sigapri.prod.net.asPathSegment
import id.sigapri.prod.push.FirebaseConfig
import id.sigapri.prod.push.FirebasePush
import id.sigapri.prod.push.PushTokenSync
import io.ktor.client.engine.okhttp.OkHttp
import javax.inject.Singleton

/**
 * Varian prod: backend NestJS lewat REST (alamat `sigap.api.url`), sesi terenkripsi di HP, push FCM, serta lokasi &
 * konektivitas perangkat. Susunan: [HttpTransport] → [SessionManager] + [ApiClient] → API per domain.
 */
@Module
@InstallIn(SingletonComponent::class)
object ProdModule {

    // ---------------- Jaringan & sesi ----------------

    @Provides @Singleton
    fun transport(): HttpTransport = HttpTransport(BuildConfig.SIGAP_API_URL, OkHttp.create())

    @Provides @Singleton
    fun sessions(@ApplicationContext context: Context, transport: HttpTransport): SessionManager =
        SessionManager(transport, EncryptedTokenStore(context))

    @Provides @Singleton
    fun apiClient(transport: HttpTransport, sessions: SessionManager): ApiClient = ApiClient(transport, sessions)

    @Provides @Singleton
    fun auth(transport: HttpTransport, api: ApiClient, sessions: SessionManager): AuthBackend =
        RestAuth(transport, api, sessions, deviceName = Build.MODEL.orEmpty())

    // ---------------- Data per domain ----------------

    @Provides fun incidentBackend(api: ApiClient): IncidentBackend = IncidentApi(api)
    @Provides fun reportBackend(api: ApiClient): ReportBackend = ReportApi(api, TusUploader(api))
    @Provides fun userApi(api: ApiClient): UserApi = UserApi(api)

    /** Data akun hanya saat masuk (tamu: tanpa Area Pantau/notifikasi) — sama dengan varian mock. */
    @Provides fun userBackend(users: UserApi, auth: AuthBackend): UserBackend = SessionGatedUserBackend(users, auth)
    @Provides fun officerBackend(api: ApiClient): OfficerBackend = OfficerApi(api)

    @Provides @Singleton
    fun photoUrls(transport: HttpTransport): PhotoUrls =
        PhotoUrls { id -> if (transport.isConfigured) transport.url("/v1/photos/${id.asPathSegment()}") else null }

    // ---------------- Push FCM ----------------

    /**
     * Firebase diinisialisasi di sini, sinkron saat [id.sigapri.SigapApp] disuntik — sebelum layanan FCM bisa menerima
     * pesan. Nilai `sigap.firebase.*` kosong → push nonaktif tanpa mengganggu fitur lain.
     */
    @Provides @Singleton
    fun pushTokenSync(@ApplicationContext context: Context, auth: AuthBackend, users: UserApi): PushTokenSync {
        val config = FirebaseConfig(BuildConfig.FIREBASE_APP_ID, BuildConfig.FIREBASE_API_KEY, BuildConfig.FIREBASE_PROJECT_ID, BuildConfig.FIREBASE_SENDER_ID)
        return PushTokenSync(auth, users, enabled = FirebasePush.initialize(context, config))
    }

    @Provides @Singleton
    fun startup(push: PushTokenSync): AppStartup = AppStartup { push.start() }

    // ---------------- Perangkat ----------------

    @Provides @Singleton
    fun connectivity(@ApplicationContext context: Context): ConnectivityStatus = DeviceConnectivity(context)

    @Provides @Singleton
    fun location(@ApplicationContext context: Context): LocationProvider = DeviceLocationProvider(context)

    @Provides @Singleton
    fun placeResolver(@ApplicationContext context: Context): PlaceResolver = DeviceGeocoder(context)

    /** Varian prod tidak punya menu debug. */
    @Provides @Singleton
    fun flavorNavigation(): FlavorNavigation = object : FlavorNavigation {}
}
