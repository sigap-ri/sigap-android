package id.sigapri.feature.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.CommentRules
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.data.remote.OfficerBackend
import id.sigapri.core.data.geo.Geo
import id.sigapri.core.data.remote.UserBackend
import id.sigapri.core.data.repository.IncidentRepository
import id.sigapri.core.data.repository.ReportRepository
import id.sigapri.core.location.LocationProvider
import id.sigapri.core.model.AbuseReason
import id.sigapri.core.model.Category
import id.sigapri.core.model.CategoryAdjustment
import id.sigapri.core.model.ContentTarget
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentDetail
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.MergeFeedbackReason
import id.sigapri.core.model.OfficerRole
import id.sigapri.core.platform.ConnectivityStatus
import id.sigapri.core.platform.SigapClock
import id.sigapri.core.settings.AppPreferences
import id.sigapri.core.settings.FeatureFlags
import id.sigapri.feature.home.UiMessage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/** Keadaan sementara aksi yang sedang dikirim (tombol berubah seketika, dikoreksi data server setelahnya). */
data class PendingActions(val corroborated: Boolean? = null, val following: Boolean? = null, val helpful: Map<String, Boolean> = emptyMap())

data class DetailUiState(
    val now: Instant,
    val incident: Incident? = null,
    val detail: IncidentDetail? = null,
    val loading: Boolean = true,
    val failed: Boolean = false,
    val online: Boolean = true,
    val lastSync: Instant? = null,
    /** Jarak pengguna ke titik pusat (m); null = lokasi belum diketahui. */
    val distanceM: Double? = null,
    val tipVisible: Boolean = false,
    /** Catatan "Kategori disesuaikan" untuk laporan MILIK pengguna di kejadian ini (data-7.js `adjustment`). */
    val adjustment: CategoryAdjustment? = null,
    val commentsEnabled: Boolean = true,
    val myName: String? = null,
    val anonDefault: Boolean = true,
    val myRecentComments: Int = 0,
    val pending: PendingActions = PendingActions(),
    /** Akun instansi → mode petugas (officer.jsx). Null = warga. */
    val officer: OfficerRole? = null,
    /** Belum masuk → "Saya melihat ini" & komentar membuka layar masuk (onboarding.jsx: masuk untuk melapor & mengonfirmasi). */
    val signedIn: Boolean = true,
) {
    val phase: DetailPhase
        get() = when {
            detail != null && incident != null -> DetailPhase.Ready
            failed && !loading -> DetailPhase.Error
            else -> DetailPhase.Loading
        }
    val corroborated: Boolean get() = pending.corroborated ?: detail?.viewer?.corroborated ?: false
    val following: Boolean get() = pending.following ?: detail?.viewer?.following ?: false
    fun helpful(commentId: String): Boolean = pending.helpful[commentId] ?: (detail?.viewer?.helpfulComments?.contains(commentId) == true)
    /** "Saya melihat ini" hanya dalam radius 500 m; di luar radius (atau lokasi tidak diketahui) berganti "Ikuti". */
    val inside: Boolean get() = distanceM != null && distanceM <= CONFIRM_RADIUS_M

    /** Ubah status hanya di dalam kategori & wilayah kewenangan; update resmi tetap boleh. */
    val canChangeStatus: Boolean get() = officer != null && incident != null && officer.canChangeStatus(incident)

    companion object {
        const val CONFIRM_RADIUS_M = 500.0
    }
}

enum class DetailPhase { Loading, Error, Ready }

@HiltViewModel
class DetailViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val incidents: IncidentRepository,
    reports: ReportRepository,
    private val users: UserBackend,
    private val officerBackend: OfficerBackend,
    auth: AuthBackend,
    private val location: LocationProvider,
    connectivity: ConnectivityStatus,
    private val prefs: AppPreferences,
    flags: FeatureFlags,
    private val clock: SigapClock,
) : ViewModel() {
    // Activity: extra Intent "id" (S3); NavHost lama: route type-safe.
    val incidentId: String = requireNotNull(savedState.get<String>(ARG_ID))

    private data class Load(val loading: Boolean = true, val failed: Boolean = false)
    private data class Me(val name: String? = null, val anonDefault: Boolean = true, val officer: OfficerRole? = null)

    private val load = MutableStateFlow(Load())
    private val pending = MutableStateFlow(PendingActions())
    private val me = MutableStateFlow(Me())
    private val commentTimes = MutableStateFlow<List<Instant>>(emptyList())
    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<UiMessage> = _messages

    private val adjustment = reports.observeOwnReports().map { list ->
        list.firstOrNull { it.incidentId == incidentId && it.adjustment != null }?.adjustment
    }

    val state: StateFlow<DetailUiState> = combine(
        combine(incidents.observeIncident(incidentId), location.current, load) { row, user, l -> Triple(row, user, l) },
        combine(connectivity.isOnline, incidents.observeLastSync(), prefs.detailTipSeen) { online, sync, seen -> Triple(online, sync, seen) },
        combine(adjustment, me, commentTimes, pending, auth.session) { adj, m, times, p, s -> listOf(adj, m, times, p, s != null) },
    ) { (row, user, l), (online, sync, seen), extra ->
        val now = clock.now()
        @Suppress("UNCHECKED_CAST")
        DetailUiState(
            now = now,
            incident = row?.incident,
            detail = row?.detail,
            loading = l.loading,
            failed = l.failed,
            online = online,
            lastSync = sync,
            distanceM = if (row != null && user != null) Geo.distanceM(user.point, row.incident.center) else null,
            tipVisible = !seen,
            adjustment = extra[0] as CategoryAdjustment?,
            commentsEnabled = flags.citizenComments,
            myName = (extra[1] as Me).name,
            anonDefault = (extra[1] as Me).anonDefault,
            myRecentComments = (extra[2] as List<Instant>).count { Duration.between(it, now) < CommentRules.RATE_WINDOW },
            pending = extra[3] as PendingActions,
            officer = (extra[1] as Me).officer,
            signedIn = extra[4] as Boolean,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState(now = clock.now()))

    init {
        retry()
        viewModelScope.launch {
            runCatching { users.profile() }.onSuccess { me.value = Me(id.sigapri.core.format.SigapFormat.shortName(it.displayName), it.anonDefault, it.officer) }
        }
    }

    fun retry() {
        viewModelScope.launch {
            load.value = Load(loading = true, failed = load.value.failed)
            val r = incidents.refreshDetail(incidentId)
            load.value = Load(loading = false, failed = r.isFailure)
        }
    }

    fun dismissTip() = viewModelScope.launch { prefs.setDetailTipSeen(true) }

    private fun report(result: Result<*>, @androidx.annotation.StringRes success: Int?) {
        if (result.isFailure) _messages.tryEmit(UiMessage(R.string.action_failed)) else success?.let { _messages.tryEmit(UiMessage(it)) }
    }

    fun setCorroborated(on: Boolean) = viewModelScope.launch {
        pending.value = pending.value.copy(corroborated = on)
        val r = incidents.setCorroborated(incidentId, on, location.current.value?.point)
        pending.value = pending.value.copy(corroborated = null)
        report(r, null)
    }

    fun setFollowing(on: Boolean) = viewModelScope.launch {
        pending.value = pending.value.copy(following = on)
        val r = incidents.setFollowing(incidentId, on)
        pending.value = pending.value.copy(following = null)
        report(r, null)
    }

    fun setHelpful(commentId: String, on: Boolean) = viewModelScope.launch {
        pending.value = pending.value.copy(helpful = pending.value.helpful + (commentId to on))
        val r = incidents.setHelpful(incidentId, commentId, on)
        pending.value = pending.value.copy(helpful = pending.value.helpful - commentId)
        report(r, null)
    }

    /** Kirim komentar; mengembalikan true bila terkirim (kolom dikosongkan). */
    suspend fun postComment(body: String, anonymous: Boolean): Boolean {
        val r = incidents.postComment(incidentId, body, anonymous, location.current.value?.point)
        if (r.isSuccess) commentTimes.value += clock.now()
        report(r, R.string.detail_comment_sent)
        return r.isSuccess
    }

    fun flag(target: ContentTarget, targetId: String, reason: AbuseReason, note: String?) = viewModelScope.launch {
        report(incidents.flagContent(incidentId, target, targetId, reason, note), R.string.sheet_abuse_done)
    }

    fun sendMergeFeedback(reason: MergeFeedbackReason, note: String?) = viewModelScope.launch {
        report(incidents.sendMergeFeedback(incidentId, reason, note), R.string.sheet_merge_done)
    }

    fun disputeCategory(suggested: Category, note: String?) = viewModelScope.launch {
        report(incidents.disputeCategory(incidentId, suggested, note), R.string.sheet_category_done)
    }

    // ---- Mode petugas (officer.jsx). Setiap aksi wajib alasan & tercatat di Riwayat perubahan (server). ----

    fun changeStatus(status: IncidentStatus, reason: String) = viewModelScope.launch {
        val r = runCatching { officerBackend.changeIncidentStatus(incidentId, status, reason) }
        if (r.isSuccess) {
            incidents.refreshDetail(incidentId)
            _messages.tryEmit(UiMessage(R.string.officer_toast_status, statusLabel(status)))
        } else {
            _messages.tryEmit(UiMessage(R.string.action_failed))
        }
    }

    fun split(reportIds: List<String>, reason: String) = viewModelScope.launch {
        val r = runCatching { officerBackend.splitReports(incidentId, reportIds, reason) }
        if (r.isSuccess) {
            incidents.refreshDetail(incidentId)
            _messages.tryEmit(UiMessage(R.string.officer_toast_split, reportIds.size))
        } else {
            _messages.tryEmit(UiMessage(R.string.action_failed))
        }
    }

    /** Muat ulang setelah update resmi terbit dari layar form. */
    fun reloadAfterOfficerAction() = retry()

    private fun statusLabel(s: IncidentStatus): String = id.sigapri.core.data.fake.FakeBackend.STATUS_LABEL.getValue(s)

    companion object {
        /** Extra Intent id kejadian (Screens.incident). */
        const val ARG_ID = "id"
    }
}
