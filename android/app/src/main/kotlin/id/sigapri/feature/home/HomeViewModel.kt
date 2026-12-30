package id.sigapri.feature.home

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.geo.Geo
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.data.repository.IncidentRepository
import id.sigapri.core.data.repository.ReportRepository
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.location.UserLocation
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.Incident
import id.sigapri.core.model.SafetyContact
import id.sigapri.core.model.StillHappeningAnswer
import id.sigapri.core.platform.ConnectivityStatus
import id.sigapri.core.platform.SigapClock
import id.sigapri.core.settings.FeatureFlags
import java.time.Instant
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Satu kejadian di Beranda beserta jarak & arah dari pengguna (dihitung klien) dan keadaan konfirmasi pengguna. */
data class IncidentItem(
    val incident: Incident,
    val distanceM: Double?,
    val bearingDeg: Double?,
    val corroborated: Boolean = false,
)

/**
 * Keadaan Beranda (peta + feed). Data selalu dari cache Room; [online] menentukan banner offline. [loading] dan
 * [loadFailed] hanya memengaruhi tampilan saat cache kosong (states.jsx: memuat / error).
 */
data class HomeUiState(
    val now: Instant,
    val online: Boolean = true,
    val loading: Boolean = false,
    val loadFailed: Boolean = false,
    val lastSync: Instant? = null,
    val pendingReports: Int = 0,
    val user: UserLocation? = null,
    val incidents: List<IncidentItem> = emptyList(),
    val unread: Int = 0,
    /** Flag `citizenComments` (Keputusan tambahan #2): tombol Komentar di kartu Feed. */
    val commentsEnabled: Boolean = true,
    /** Flag `safetyCheck` (Keputusan tambahan #23): baris "Kabari keluarga" — dibekukan, default OFF. */
    val safetyEnabled: Boolean = false,
) {
    val phase: HomePhase
        get() = when {
            incidents.isNotEmpty() || !online -> HomePhase.Ready
            loadFailed -> HomePhase.Error
            loading || lastSync == null -> HomePhase.Loading
            else -> HomePhase.Ready
        }
}

enum class HomePhase { Loading, Error, Ready }

/** Pesan singkat (Snackbar) dari ViewModel. */
data class UiMessage(@StringRes val res: Int, val arg: Any? = null, val arg2: Any? = null) {
    fun format(resources: android.content.res.Resources): String {
        val args = listOfNotNull(arg, arg2).toTypedArray()
        return if (args.isEmpty()) resources.getString(res) else resources.getString(res, *args)
    }
}

/** Penolakan server menampilkan alasannya ("Kamu tidak bisa vote laporanmu sendiri"); selain itu pesan jaringan umum. */
fun failureMessage(e: Throwable?): UiMessage =
    if (e is BackendException) UiMessage(R.string.action_rejected, e.message) else UiMessage(R.string.action_failed)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val incidents: IncidentRepository,
    reports: ReportRepository,
    private val users: UserBackend,
    private val location: LocationProvider,
    connectivity: ConnectivityStatus,
    private val clock: SigapClock,
    private val flags: FeatureFlags,
    auth: AuthBackend,
) : ViewModel() {
    private data class Refresh(val running: Boolean = false, val failed: Boolean = false)

    private val refresh = MutableStateFlow(Refresh())
    private val unread = MutableStateFlow(0)
    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<UiMessage> = _messages

    private val _contacts = MutableStateFlow<List<SafetyContact>>(emptyList())
    val contacts: StateFlow<List<SafetyContact>> = _contacts.asStateFlow()

    /** Detak menit agar umur relatif ("25 mnt lalu") tetap segar tanpa polling jaringan. */
    private val ticker = flow { while (true) { emit(clock.now()); delay(TICK) } }

    private val items = combine(incidents.observeIncidentsWithDetail(), location.current) { rows, user ->
        rows.map { (inc, detail) ->
            IncidentItem(
                incident = inc,
                distanceM = user?.let { Geo.distanceM(it.point, inc.center) },
                bearingDeg = user?.let { Geo.bearingDeg(it.point, inc.center) },
                corroborated = detail?.viewer?.corroborated == true,
            )
        }.sortedBy { it.distanceM ?: Double.MAX_VALUE }
    }

    val state: StateFlow<HomeUiState> = combine(
        combine(items, location.current, ticker) { list, user, now -> Triple(list, user, now) },
        combine(connectivity.isOnline, refresh, incidents.observeLastSync()) { online, r, sync -> Triple(online, r, sync) },
        combine(reports.observePendingCount(), unread) { pending, u -> pending to u },
    ) { (list, user, now), (online, r, sync), (pending, u) ->
        HomeUiState(
            now = now,
            online = online,
            loading = r.running,
            loadFailed = r.failed,
            lastSync = sync,
            pendingReports = pending,
            user = user,
            incidents = list,
            unread = u,
            commentsEnabled = flags.citizenComments,
            safetyEnabled = flags.safetyCheck,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeout = STOP), HomeUiState(now = clock.now(), loading = true))

    init {
        viewModelScope.launch { location.refresh() }
        // Muat ulang saat lokasi diketahui/berubah dan saat jaringan kembali.
        viewModelScope.launch {
            location.current.map { it?.point }.distinctUntilChanged().collect { refresh() }
        }
        // Masuk setelah Beranda terbuka (varian prod: semua data butuh akun).
        viewModelScope.launch {
            auth.session.map { it != null }.distinctUntilChanged().drop(1).filter { it }.collect { refresh() }
        }
        viewModelScope.launch {
            connectivity.isOnline.drop(1).filter { it }.collect { refresh() }
        }
        refreshUnread()
    }

    /** Jumlah notifikasi belum dibaca (tamu: 0). Dipanggil lagi setiap Beranda tampil — setelah masuk/keluar/membaca. */
    fun refreshUnread() {
        viewModelScope.launch { runCatching { users.notifications() }.onSuccess { list -> unread.value = list.count { !it.read } } }
    }

    fun refresh() {
        if (refresh.value.running) return
        viewModelScope.launch {
            refresh.value = refresh.value.copy(running = true)
            val center = location.current.value?.point ?: DEFAULT_CENTER
            val result = incidents.refresh(center)
            refresh.value = Refresh(running = false, failed = result.isFailure)
        }
    }

    fun locate() {
        viewModelScope.launch { location.refresh() }
    }

    fun setCorroborated(incidentId: String, corroborated: Boolean) {
        viewModelScope.launch {
            val r = incidents.setCorroborated(incidentId, corroborated, location.current.value?.point)
            _messages.tryEmit(
                when {
                    r.isFailure -> failureMessage(r.exceptionOrNull())
                    corroborated -> UiMessage(R.string.feed_confirmed_toast)
                    else -> UiMessage(R.string.feed_unconfirmed_toast)
                },
            )
        }
    }

    private val stillTarget = MutableStateFlow<String?>(null)

    /**
     * Kejadian untuk sheet "Masih terjadi?" yang tidak ada di daftar sekitar (pengingat pelapor: pelapor bisa sudah jauh
     * dari lokasi). Dibaca dari cache lalu diperbarui dari server.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val stillIncident: StateFlow<Incident?> = stillTarget
        .flatMapLatest { id -> if (id == null) flowOf(null) else incidents.observeIncident(id).map { it?.incident } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun loadStill(id: String) {
        stillTarget.value = id
        viewModelScope.launch { incidents.refreshDetail(id) }
    }

    /** "Masih terjadi?" — "Tidak tahu"/tutup tidak mengirim apa pun (still-happening.jsx `choose(null)`). */
    fun answerStillHappening(incidentId: String, answer: StillHappeningAnswer) {
        viewModelScope.launch { incidents.answerStillHappening(incidentId, answer) }
    }

    fun loadContacts() {
        viewModelScope.launch { runCatching { users.safetyContacts() }.onSuccess { _contacts.value = it } }
    }

    companion object {
        /** Pusat cadangan bila lokasi belum diketahui (izin belum diberikan): Monas, Jakarta Pusat. */
        val DEFAULT_CENTER = GeoPoint(-6.1754, 106.8272)
        private val TICK = 60_000.milliseconds
        private val STOP = 5_000.milliseconds
    }
}
