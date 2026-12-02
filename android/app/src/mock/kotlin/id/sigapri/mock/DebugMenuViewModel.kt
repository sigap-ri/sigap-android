package id.sigapri.mock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.core.data.fake.FakeBackend
import id.sigapri.core.data.geo.Geo
import id.sigapri.core.data.repository.IncidentRepository
import id.sigapri.core.data.repository.ReportRepository
import id.sigapri.core.location.FixedLocationProvider
import id.sigapri.core.location.UserLocation
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.ModerationState
import id.sigapri.core.model.ReportModeration
import id.sigapri.core.platform.SigapClock
import id.sigapri.core.platform.NetworkCondition
import id.sigapri.core.platform.NetworkSimulator
import id.sigapri.core.settings.AppPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DebugMenuViewModel @Inject constructor(
    private val simulator: NetworkSimulator,
    private val fake: FakeBackend,
    private val location: FixedLocationProvider,
    private val incidents: IncidentRepository,
    private val prefs: AppPreferences,
    private val reports: ReportRepository,
    private val clock: SigapClock,
    private val store: NetworkConditionStore,
    private val auth: id.sigapri.core.data.remote.AuthBackend,
    private val push: id.sigapri.platform.PushNotifier,
) : ViewModel() {
    val condition = simulator.condition
    val currentLocation = location.current
    val role = kotlinx.coroutines.flow.MutableStateFlow(MockRole.entries.firstOrNull { it.officer == fake.officerRole } ?: MockRole.CITIZEN)

    /** Peran akun contoh: warga, petugas BPBD (banjir/longsor/lainnya), petugas Damkar Jakarta Timur (kebakaran). */
    fun setRole(r: MockRole) = viewModelScope.launch {
        fake.officerRole = r.officer
        role.value = r
        store.saveRole(r)
    }

    /** Tiga contoh notifikasi sistem (notifications.jsx `PushShade`) dari fixture — hanya fakta mekanis & kutipan resmi. */
    fun sendSamplePush() = viewModelScope.launch {
        val wanted = listOf(
            id.sigapri.core.model.NotificationType.AREA_NEW_INCIDENT,
            id.sigapri.core.model.NotificationType.OFFICIAL_UPDATE,
            id.sigapri.core.model.NotificationType.FOLLOWING_MERGED,
        )
        val items = runCatching { fake.notifications() }.getOrDefault(emptyList())
        wanted.mapNotNull { t -> items.firstOrNull { it.type == t } }.forEach { push.post(id.sigapri.core.notifications.PushContentBuilder.build(it)) }
    }

    /** Kembali ke pengalaman pertama: onboarding + masuk lagi. */
    fun resetOnboarding(then: () -> Unit) = viewModelScope.launch {
        auth.signOut()
        prefs.setOnboardingDone(false)
        then()
    }

    fun signOut() = viewModelScope.launch { auth.signOut() }

    fun set(condition: NetworkCondition) = simulator.set(condition)

    fun setLocation(preset: LocationPreset) {
        location.set(
            when (preset) {
                LocationPreset.FIXTURE -> UserLocation(fake.userLocation, fake.userArea, 15)
                LocationPreset.KEMANGGISAN -> UserLocation(Geo.offset(KEMANGGISAN, 90.0, 120.0), "Kemanggisan", 20)
                LocationPreset.BANDUNG -> UserLocation(BANDUNG, "Braga", 25)
                LocationPreset.UNKNOWN -> null
            },
        )
    }

    fun setCommentsOpen(open: Boolean) = viewModelScope.launch {
        fake.incidentIdBySlug(COMMENTS_SLUG)?.let { id ->
            fake.setCommentsOpen(id, open)
            incidents.refreshDetail(id)
        }
    }

    fun showTipAgain() = viewModelScope.launch { prefs.setDetailTipSeen(false) }

    /** Laporan Saya: laporan selesai pertama tanpa catatan moderasi → "Disembunyikan sementara" (tinjauan 2×24 jam kerja). */
    fun hideOneReport() = viewModelScope.launch {
        val target = reports.observeOwnReports().first().firstOrNull { it.syncState.isFinal && it.moderation == null } ?: return@launch
        val now = clock.now()
        reports.setModeration(target.id, ReportModeration(ModerationState.HIDDEN_PENDING, at = now, dueAt = now.plus(java.time.Duration.ofDays(2))))
    }

    /** Laporan Saya kosong (reports-empty). */
    fun clearReports() = viewModelScope.launch { reports.clearAll() }

    /** Isi ulang contoh Laporan Saya dari fixture. */
    fun reloadReports() = viewModelScope.launch {
        reports.clearAll()
        runCatching { reports.importServerReports() }
    }
    fun clearCache() = viewModelScope.launch { incidents.clearCache() }

    /** Kejadian Mereda di dekat lokasi contoh (Longsor tebing Kali Ciliwung). */
    val stillHappeningId: String? get() = fake.incidentIdBySlug(STILL_SLUG)

    private companion object {
        const val COMMENTS_SLUG = "flood-jatinegara"
        const val STILL_SLUG = "slide-ciliwung"
        val KEMANGGISAN = GeoPoint(-6.1912, 106.7879)
        val BANDUNG = GeoPoint(-6.9175, 107.6191)
    }
}
