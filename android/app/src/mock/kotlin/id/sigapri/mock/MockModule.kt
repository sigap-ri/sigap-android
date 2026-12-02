package id.sigapri.mock

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import id.sigapri.core.data.fake.FakeAuth
import id.sigapri.core.data.fake.FakeBackend
import id.sigapri.core.data.fake.SessionStore
import id.sigapri.core.data.fake.FixtureSource
import id.sigapri.core.data.local.OutboxDao
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.AuthSession
import id.sigapri.core.data.remote.IncidentBackend
import id.sigapri.core.data.remote.OfficerBackend
import id.sigapri.core.data.remote.ReportBackend
import id.sigapri.core.data.remote.SessionGatedUserBackend
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.data.repository.ReportRepository
import id.sigapri.core.location.FixedLocationProvider
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.location.PlaceResolver
import id.sigapri.core.location.UserLocation
import id.sigapri.core.platform.ConnectivityStatus
import id.sigapri.core.platform.IdGenerator
import id.sigapri.core.platform.NetworkCondition
import id.sigapri.core.platform.NetworkSimulator
import id.sigapri.core.platform.SigapClock
import id.sigapri.core.work.OutboxScheduler
import id.sigapri.navigation.FlavorNavigation
import id.sigapri.platform.AppStartup
import id.sigapri.platform.DeviceConnectivity
import id.sigapri.platform.PhotoUrls
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Singleton

/** Varian mock: backend palsu dari fixture + simulator jaringan (CLAUDE.md » Stack: Fake di build variant mock). */
@Module
@InstallIn(SingletonComponent::class)
object MockModule {
    @Provides @Singleton
    fun simulator(): NetworkSimulator = NetworkSimulator(NetworkCondition.ONLINE)

    @Provides @Singleton
    fun fakeBackend(@ApplicationContext context: Context, clock: SigapClock, simulator: NetworkSimulator): FakeBackend =
        FakeBackend(AssetFixtureSource(context), clock, simulator)

    @Provides fun incidentBackend(fake: FakeBackend): IncidentBackend = fake
    @Provides fun reportBackend(fake: FakeBackend): ReportBackend = fake
    /** Data akun hanya saat masuk (tamu: tanpa Area Pantau/notifikasi) — sama dengan varian prod. */
    @Provides fun userBackend(fake: FakeBackend, auth: AuthBackend): UserBackend = SessionGatedUserBackend(fake, auth)
    @Provides fun officerBackend(fake: FakeBackend): OfficerBackend = fake

    /** Masuk OTP palsu: kode apa pun kecuali 000000; sesi disimpan agar tetap masuk setelah aplikasi ditutup. */
    @Provides @Singleton
    fun auth(@ApplicationContext context: Context, simulator: NetworkSimulator, ids: IdGenerator): AuthBackend =
        FakeAuth(simulator, PrefsSessionStore(context), ids)

    @Provides @Singleton
    fun connectivity(@ApplicationContext context: Context, simulator: NetworkSimulator): ConnectivityStatus =
        MockConnectivity(DeviceConnectivity(context), simulator)

    /** Lokasi contoh dari fixture (Kampung Melayu); preset lain dipilih di menu debug. */
    @Provides @Singleton
    fun fixedLocation(fake: FakeBackend): FixedLocationProvider =
        FixedLocationProvider(UserLocation(fake.userLocation, fake.userArea, FIXTURE_ACCURACY_M))

    @Provides fun location(p: FixedLocationProvider): LocationProvider = p

    /** Geocoder palsu: jalan & wilayah kejadian fixture terdekat. */
    @Provides fun placeResolver(fake: FakeBackend): PlaceResolver = PlaceResolver { fake.placeAt(it) }

    @Provides @Singleton
    fun flavorNavigation(): FlavorNavigation = MockFlavorNavigation

    /** Fixture tanpa file foto: Detail & penampil memakai placeholder bergaris prototipe. */
    @Provides @Singleton
    fun photoUrls(): PhotoUrls = PhotoUrls { null }

    @Provides @Singleton
    fun conditionStore(@ApplicationContext context: Context): NetworkConditionStore = NetworkConditionStore(context)

    @Provides @Singleton
    fun startup(
        simulator: NetworkSimulator,
        store: NetworkConditionStore,
        scheduler: OutboxScheduler,
        dao: OutboxDao,
        reports: ReportRepository,
        fake: FakeBackend,
    ): AppStartup = AppStartup { scope ->
        simulator.set(store.read())
        fake.officerRole = store.readRole().officer
        runCatching { reports.importServerReports() } // "Laporan Saya" contoh dari fixture
        scope.launch {
            simulator.condition.drop(1).collect { condition ->
                store.save(condition)
                // Jaringan kembali: jadwalkan ulang segera, tanpa menunggu backoff (demo & uji manual lebih cepat).
                if (condition != NetworkCondition.OFFLINE) scheduler.reconcile(dao, replace = true)
            }
        }
    }

    private const val FIXTURE_ACCURACY_M = 15
}

/** Fixture dari assets `fixtures/` (hasil tools/fixtures/normalize.mjs). */
class AssetFixtureSource(private val context: Context) : FixtureSource {
    override fun read(name: String): String = context.assets.open("fixtures/$name").bufferedReader().use { it.readText() }
}

/** Sesi masuk mock di SharedPreferences (sinkron, kecil). */
class PrefsSessionStore(context: Context) : SessionStore {
    private val prefs = context.getSharedPreferences("mock_auth", Context.MODE_PRIVATE)
    override fun load(): AuthSession? {
        val id = prefs.getString("user_id", null) ?: return null
        return AuthSession(id, prefs.getString("phone", null).orEmpty())
    }
    override fun save(session: AuthSession?) {
        prefs.edit().apply {
            if (session == null) clear() else putString("user_id", session.userId).putString("phone", session.phone)
        }.apply()
    }
}

/** Online = perangkat online DAN simulator tidak OFFLINE. */
class MockConnectivity(device: ConnectivityStatus, simulator: NetworkSimulator) : ConnectivityStatus {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    override val isOnline: StateFlow<Boolean> = combine(device.isOnline, simulator.isOnline) { d, s -> d && s }
        .stateIn(scope, SharingStarted.Eagerly, device.isOnline.value && simulator.isOnline.value)
}

private val Context.mockDataStore: DataStore<Preferences> by preferencesDataStore(name = "mock_debug")

/** Menyimpan pilihan simulator jaringan agar bertahan saat proses dimatikan (menu debug). */
class NetworkConditionStore(private val context: Context) {
    private val key = stringPreferencesKey("network_condition")

    suspend fun read(): NetworkCondition =
        context.mockDataStore.data.first()[key]?.let { runCatching { NetworkCondition.valueOf(it) }.getOrNull() } ?: NetworkCondition.ONLINE

    suspend fun save(condition: NetworkCondition) {
        context.mockDataStore.edit { it[key] = condition.name }
    }

    private val roleKey = stringPreferencesKey("account_role")

    suspend fun readRole(): MockRole =
        context.mockDataStore.data.first()[roleKey]?.let { runCatching { MockRole.valueOf(it) }.getOrNull() } ?: MockRole.CITIZEN

    suspend fun saveRole(role: MockRole) {
        context.mockDataStore.edit { it[roleKey] = role.name }
    }
}

/** Peran akun contoh (menu debug): warga, petugas BPBD DKI Jakarta, petugas Damkar Jakarta Timur (officer.jsx). */
enum class MockRole(val officer: id.sigapri.core.model.OfficerRole?) {
    CITIZEN(null),
    BPBD(FakeBackend.OFFICER_BPBD),
    DAMKAR(FakeBackend.OFFICER_DAMKAR),
}
