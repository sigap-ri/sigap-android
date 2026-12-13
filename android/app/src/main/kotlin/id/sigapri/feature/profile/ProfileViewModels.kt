package id.sigapri.feature.profile

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.BuildConfig
import id.sigapri.R
import id.sigapri.content.AppContent
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.IncidentBackend
import id.sigapri.core.data.remote.ProfileRules
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.model.AgencyApplication
import id.sigapri.core.model.AgencyApplicationStatus
import id.sigapri.core.model.Category
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.SensitiveMediaMode
import id.sigapri.core.model.ThemeMode
import id.sigapri.core.model.UserProfile
import id.sigapri.core.platform.SigapClock
import id.sigapri.core.settings.AppPreferences
import id.sigapri.designsystem.R as DsR
import id.sigapri.designsystem.model.AuditKind
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.feature.home.HomeViewModel
import id.sigapri.feature.home.UiMessage
import id.sigapri.ui.key
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------- Profil

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val users: UserBackend,
    private val auth: AuthBackend,
    private val prefs: AppPreferences,
) : ViewModel() {
    private val loaded = MutableStateFlow(ProfileUiState(version = BuildConfig.VERSION_NAME))
    val state: StateFlow<ProfileUiState> = combine(loaded, prefs.anonDefault, auth.session, prefs.themeMode) { s, anon, session, theme ->
        s.copy(anonDefault = anon, signedIn = session != null, profile = s.profile.takeIf { session != null }, themeMode = theme)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), loaded.value.copy(signedIn = auth.session.value != null))

    init {
        // Masuk dari Profil tamu → muat data akun.
        viewModelScope.launch { auth.session.collect { if (it != null) refresh() } }
    }
    private val _messages = Channel<UiMessage>(Channel.BUFFERED)
    val messages: Flow<UiMessage> = _messages.receiveAsFlow()
    private val _signedOut = Channel<Unit>(Channel.BUFFERED)
    val signedOut: Flow<Unit> = _signedOut.receiveAsFlow()

    fun refresh() = viewModelScope.launch {
        val profile = runCatching { users.profile() }.getOrNull()
        val areas = runCatching { users.watchAreas() }.getOrNull()
        val application = runCatching { users.agencyApplication() }.getOrNull()
        loaded.update {
            it.copy(
                profile = profile ?: it.profile,
                areaCount = areas?.size ?: it.areaCount,
                areasNotifying = areas?.any { a -> a.enabled } ?: it.areasNotifying,
                hasApplication = application != null,
            )
        }
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefs.setThemeMode(mode) }

    fun saveName(name: String) = viewModelScope.launch {
        runCatching { users.saveDisplayName(name) }
            .onSuccess { loaded.update { s -> s.copy(profile = s.profile?.copy(displayName = name)) } }
            .onFailure { _messages.send(UiMessage(R.string.action_failed)) }
    }

    /** Laporan yang belum terkirim tetap di outbox dan dikirim setelah masuk lagi (profile.jsx sheet `logout`). */
    fun signOut() = viewModelScope.launch {
        runCatching { auth.signOut() }
        _signedOut.send(Unit)
    }
}

// ---------------------------------------------------------------- Riwayat

/** Riwayat menyimpan kejadian selesai 90 hari (history.jsx). */
private val HISTORY_WINDOW: Duration = Duration.ofDays(90)
private const val HISTORY_RADIUS_M = 20_000

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val incidents: IncidentBackend,
    private val location: LocationProvider,
    private val clock: SigapClock,
) : ViewModel() {
    private val _state = MutableStateFlow(HistoryUiState(clock.now()))
    val state: StateFlow<HistoryUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val center = location.current.value?.point ?: HomeViewModel.DEFAULT_CENTER
            val now = clock.now()
            val list = runCatching { incidents.nearbyIncidents(center, HISTORY_RADIUS_M, includeResolved = true) }.getOrDefault(emptyList())
                .filter { it.status == IncidentStatus.RESOLVED && Duration.between(it.resolvedAt ?: it.lastActivityAt, now) <= HISTORY_WINDOW }
                .sortedByDescending { it.resolvedAt ?: it.lastActivityAt }
            _state.value = HistoryUiState(now, list, loading = false)
        }
    }
}

// ---------------------------------------------------------------- Privasi & konten

@HiltViewModel
class PrivacySettingsViewModel @Inject constructor(private val prefs: AppPreferences) : ViewModel() {
    val sensitive = prefs.sensitiveMedia.stateIn(viewModelScope, SharingStarted.Eagerly, SensitiveMediaMode.HIDE)
    val anon = prefs.anonDefault.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val wifi = prefs.wifiOnlyMedia.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    fun setSensitive(m: SensitiveMediaMode) = viewModelScope.launch { prefs.setSensitiveMedia(m) }
    fun setAnon(on: Boolean) = viewModelScope.launch { prefs.setAnonDefault(on) }
    fun setWifi(on: Boolean) = viewModelScope.launch { prefs.setWifiOnlyMedia(on) }
}

/** Hak privasi lewat email ke alamat yang tertulis di kebijakan (rules.jsx "Hubungi: privasi@sigap.id"). */
fun sendPrivacyRequest(context: android.content.Context, subject: String) {
    val intent = Intent(Intent.ACTION_SENDTO, "mailto:$PRIVACY_EMAIL".toUri()).putExtra(Intent.EXTRA_SUBJECT, subject)
    runCatching { context.startActivity(Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** Alamat dari naskah kebijakan (data-6.js `privacy.rights`). */
const val PRIVACY_EMAIL = "privasi@sigap.id"

// ---------------------------------------------------------------- Pengajuan akun instansi

@HiltViewModel
class AgencyViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val users: UserBackend,
    content: AppContent,
) : ViewModel() {
    val agencies: List<String> = content.agencyForm.agencies
    val scopes: List<Category> = content.agencyForm.scopes
    private val _state = MutableStateFlow(AgencyFormState(step = savedState.get<Int>("step") ?: 0, agency = agencies.first()))
    val state: StateFlow<AgencyFormState> = _state.asStateFlow()
    private var documentUri: Uri? = null
    private val _messages = Channel<UiMessage>(Channel.BUFFERED)
    val messages: Flow<UiMessage> = _messages.receiveAsFlow()
    private val _submitted = Channel<AgencyApplicationStatus>(Channel.BUFFERED)
    val submitted: Flow<AgencyApplicationStatus> = _submitted.receiveAsFlow()

    fun setAgency(a: String) = _state.update { it.copy(agency = a) }
    fun toggleScope(k: Category) = _state.update { it.copy(scopes = if (k in it.scopes) it.scopes - k else it.scopes + k) }
    fun setEmail(v: String) = _state.update { it.copy(email = v.trim()) }
    fun setEmployeeId(v: String) = _state.update { it.copy(employeeId = v) }
    fun setAgree(on: Boolean) = _state.update { it.copy(agree = on) }

    /** Ketuk baris lampiran: terpilih → hapus ("Lampiran dihapus."); kosong → pilih berkas. */
    fun removeDocument() {
        documentUri = null
        _state.update { it.copy(document = null) }
        _messages.trySend(UiMessage(R.string.agency_doc_removed))
    }

    fun setDocument(uri: Uri, doc: AgencyDocument) {
        if (doc.bytes > MAX_DOC_BYTES) {
            _messages.trySend(UiMessage(R.string.agency_doc_hint))
            return
        }
        documentUri = uri
        _state.update { it.copy(document = doc) }
        _messages.trySend(UiMessage(R.string.agency_doc_added))
    }

    /** Lanjut / Kembali antar-langkah; langkah terakhir = kirim. Mengembalikan false bila harus menutup layar. */
    fun back(): Boolean {
        val s = _state.value
        if (s.step == 0) return false
        _state.update { it.copy(step = it.step - 1) }
        return true
    }

    fun next(readBytes: (Uri) -> ByteArray?) {
        val s = _state.value
        if (!s.canNext) return
        if (s.step < 2) {
            _state.update { it.copy(step = it.step + 1) }
            return
        }
        _state.update { it.copy(sending = true) }
        viewModelScope.launch {
            val bytes = documentUri?.let { u -> withContext(Dispatchers.IO) { runCatching { readBytes(u) }.getOrNull() } }
            runCatching {
                users.submitAgencyApplication(
                    AgencyApplication(s.agency, scopes.filter { it in s.scopes }, s.email, s.employeeId.trim(), s.document?.name.orEmpty()),
                    bytes,
                )
            }.onSuccess { _submitted.send(it) }.onFailure { _messages.send(UiMessage(R.string.action_failed)) }
            _state.update { it.copy(sending = false) }
        }
    }

    private companion object { const val MAX_DOC_BYTES = 5L * 1_048_576 }
}

@HiltViewModel
class AgencyPendingViewModel @Inject constructor(users: UserBackend) : ViewModel() {
    private val _status = MutableStateFlow<AgencyApplicationStatus?>(null)
    val status: StateFlow<AgencyApplicationStatus?> = _status.asStateFlow()

    init { viewModelScope.launch { _status.value = runCatching { users.agencyApplication() }.getOrNull() } }
}

data class ProfileUiState(
    val profile: UserProfile? = null,
    val anonDefault: Boolean = true,
    val areaCount: Int = 0,
    val areasNotifying: Boolean = true,
    val hasApplication: Boolean = false,
    val version: String = "",
    /** Tamu ("Lihat peta tanpa masuk"): tanpa data akun, Area Pantau, notifikasi, dan tombol keluar. */
    val signedIn: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

/** Lembar terbuka di Profil. */
enum class ProfileSheet { Name, Agency, Logout, Theme }

/** "RS" dari "Rina Saraswati". */
fun initials(name: String): String = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.let { p ->
    (p.firstOrNull()?.take(1).orEmpty() + if (p.size > 1) p.last().take(1) else "").uppercase()
}

/** "+62 812 3456 7890" (profile.jsx) dari "+6281234567890". */
fun formatPhoneSpaced(phone: String): String {
    val d = phone.removePrefix("+62").filter { it.isDigit() }
    val parts = listOf(d.take(3), d.drop(3).take(4), d.drop(7)).filter { it.isNotEmpty() }
    return "+62 " + parts.joinToString(" ")
}

/** Lampiran terpilih (nama + ukuran). */
data class AgencyDocument(val name: String, val bytes: Long)

data class AgencyFormState(
    val step: Int = 0,
    val agency: String,
    val scopes: Set<Category> = emptySet(),
    val email: String = "",
    val employeeId: String = "",
    val document: AgencyDocument? = null,
    val agree: Boolean = false,
    val sending: Boolean = false,
) {
    /** Email dinas wajib berdomain `.go.id` (Keputusan tambahan #9). */
    val emailOk: Boolean get() = email.contains('@') && email.trim().lowercase().endsWith(".go.id")
    val canNext: Boolean
        get() = when (step) {
            0 -> scopes.isNotEmpty()
            1 -> emailOk && employeeId.trim().length >= EMPLOYEE_ID_MIN && document != null
            else -> agree && !sending
        }

    companion object {
        const val STEPS = 3
        const val EMPLOYEE_ID_MIN = 8
    }
}

/** Ukuran berkas "480 KB" / "1,2 MB". */
fun fileSize(bytes: Long): String =
    if (bytes < 1_048_576) "${(bytes / 1024.0).toInt().coerceAtLeast(1)} KB" else String.format(Locale.forLanguageTag("id-ID"), "%.1f MB", bytes / 1_048_576.0)


/** Rentang tanggal filter (inklusif, zona WIB). */
data class DateRange(val from: LocalDate, val to: LocalDate)

data class HistoryUiState(
    val now: Instant,
    val incidents: List<Incident> = emptyList(),
    val loading: Boolean = true,
)

/** "Kemarin, 19.20 – 22.05" / "20 Sep, 16.00 – 21 Sep, 08.30" (history.jsx `period`). */
fun historyPeriod(start: Instant, end: Instant, now: Instant): String {
    val sameDay = start.atZone(SigapFormat.WIB).toLocalDate() == end.atZone(SigapFormat.WIB).toLocalDate()
    return SigapFormat.dayClock(start, now) + " – " + if (sameDay) SigapFormat.clock(end) else SigapFormat.dayClock(end, now)
}

/** "2 jam 45 menit" / "45 menit". */
fun durationText(d: Duration): String {
    val h = d.toHours()
    val m = d.toMinutes() % 60
    return listOfNotNull(h.takeIf { it > 0 }?.let { "$it jam" }, m.takeIf { it > 0 || h == 0L }?.let { "$it menit" }).joinToString(" ")
}
