package id.sigapri.feature.profile

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.BuildConfig
import id.sigapri.R
import id.sigapri.content.AppContent
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.IncidentBackend
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.model.AgencyApplication
import id.sigapri.core.model.AgencyApplicationStatus
import id.sigapri.core.model.Category
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.SensitiveMediaMode
import id.sigapri.core.platform.SigapClock
import id.sigapri.core.settings.AppPreferences
import id.sigapri.feature.home.HomeViewModel
import id.sigapri.feature.home.UiMessage
import id.sigapri.navigation.AgencyApplyRoute
import java.time.Duration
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
    prefs: AppPreferences,
) : ViewModel() {
    private val loaded = MutableStateFlow(ProfileUiState(version = BuildConfig.VERSION_NAME))
    val state: StateFlow<ProfileUiState> = combine(loaded, prefs.anonDefault, auth.session) { s, anon, session ->
        s.copy(anonDefault = anon, signedIn = session != null, profile = s.profile.takeIf { session != null })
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

@Composable
fun ProfileRoute(
    onTab: (String) -> Unit,
    onChangePhone: () -> Unit,
    onAgencyPending: () -> Unit,
    onStartApplication: () -> Unit,
    onAreas: () -> Unit,
    onNotifications: () -> Unit,
    onPrivacy: () -> Unit,
    onHistory: () -> Unit,
    onHelp: () -> Unit,
    onRules: () -> Unit,
    onPrivacyPolicy: () -> Unit,
    onSignedOut: () -> Unit,
    onSignIn: () -> Unit,
    extra: @Composable () -> Unit,
    vm: ProfileViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var seq by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { vm.refresh() }
    LaunchedEffect(vm) { vm.messages.collect { message = it.format(resources); seq++ } }
    LaunchedEffect(vm) { vm.signedOut.collect { onSignedOut() } }
    LaunchedEffect(seq) { if (message != null) { delay(TOAST); message = null } }
    ProfileScreen(
        state = state,
        actions = ProfileActions(
            onTab = onTab,
            onSaveName = { vm.saveName(it) },
            onChangePhone = onChangePhone,
            onAgency = onAgencyPending,
            onStartApplication = onStartApplication,
            onAreas = onAreas,
            onNotifications = onNotifications,
            onPrivacy = onPrivacy,
            onHistory = onHistory,
            onHelp = onHelp,
            onRules = onRules,
            onPrivacyPolicy = onPrivacyPolicy,
            onSignOut = { vm.signOut() },
            onSignIn = onSignIn,
        ),
        message = message,
        extra = extra,
    )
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

@Composable
fun HistoryRoute(onBack: () -> Unit, onOpen: (Incident) -> Unit, vm: HistoryViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    HistoryScreen(state, onBack, onOpen)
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

@Composable
fun PrivacySettingsRoute(onBack: () -> Unit, onRules: () -> Unit, vm: PrivacySettingsViewModel = hiltViewModel()) {
    val sensitive by vm.sensitive.collectAsStateWithLifecycle()
    val anon by vm.anon.collectAsStateWithLifecycle()
    val wifi by vm.wifi.collectAsStateWithLifecycle()
    PrivacySettingsScreen(
        sensitive, anon, wifi,
        PrivacySettingsActions(onBack = onBack, onSensitive = { vm.setSensitive(it) }, onAnon = { vm.setAnon(it) }, onWifi = { vm.setWifi(it) }, onRules = onRules),
    )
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
    private val _state = MutableStateFlow(AgencyFormState(step = savedState.toRoute<AgencyApplyRoute>().step, agency = agencies.first()))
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

@Composable
fun AgencyApplyRouteScreen(onClose: () -> Unit, onSubmitted: () -> Unit, vm: AgencyViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var seq by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(vm) { vm.messages.collect { message = it.format(resources); seq++ } }
    LaunchedEffect(vm) { vm.submitted.collect { onSubmitted() } }
    LaunchedEffect(seq) { if (message != null) { delay(TOAST); message = null } }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            var name = uri.lastPathSegment.orEmpty()
            var size = 0L
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        name = c.getString(0) ?: name
                        size = c.getLong(1)
                    }
                }
            }
            vm.setDocument(uri, AgencyDocument(name, size))
        }
    }
    androidx.activity.compose.BackHandler { if (!vm.back()) onClose() }
    AgencyApplyScreen(
        state = state,
        agencies = vm.agencies,
        scopes = vm.scopes,
        actions = AgencyActions(
            onBack = { if (!vm.back()) onClose() },
            onAgency = vm::setAgency,
            onScope = vm::toggleScope,
            onEmail = vm::setEmail,
            onEmployeeId = vm::setEmployeeId,
            onPickDocument = { if (state.document != null) vm.removeDocument() else picker.launch(arrayOf("application/pdf", "image/*")) },
            onAgree = vm::setAgree,
            onNext = { vm.next { u -> context.contentResolver.openInputStream(u)?.use { it.readBytes() } } },
        ),
        message = message,
    )
}

@HiltViewModel
class AgencyPendingViewModel @Inject constructor(users: UserBackend) : ViewModel() {
    private val _status = MutableStateFlow<AgencyApplicationStatus?>(null)
    val status: StateFlow<AgencyApplicationStatus?> = _status.asStateFlow()

    init { viewModelScope.launch { _status.value = runCatching { users.agencyApplication() }.getOrNull() } }
}

@Composable
fun AgencyPendingRoute(onClose: () -> Unit, onHelp: () -> Unit, vm: AgencyPendingViewModel = hiltViewModel()) {
    val status by vm.status.collectAsStateWithLifecycle()
    status?.let { AgencyPendingScreen(it, onClose, onHelp) }
}

private val TOAST = 3_200.milliseconds
