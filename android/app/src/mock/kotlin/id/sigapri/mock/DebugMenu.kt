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
import id.sigapri.navigation.DeepLinks
import id.sigapri.navigation.FlavorNavigation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Menu debug khusus varian mock: simulator jaringan, preset lokasi, dan skenario data untuk mencapai semua keadaan
 * layar FLOWS (offline, server tidak merespons, di luar radius, komentar ditutup, "Masih terjadi?", …). Bukan bagian
 * design — alat pengembang (docs/visual-diff.md V25); tidak ada di varian prod. Pintu: tab Profil dan deep link
 * `sigapri://debug`. Termasuk pengganti peran akun (warga / petugas BPBD / petugas Damkar) dan pengirim contoh
 * notifikasi sistem.
 */

object MockFlavorNavigation : FlavorNavigation {
    override fun profileExtra(container: android.view.ViewGroup) {
        val ctx = container.context
        container.addView(
            id.sigapri.designsystem.view.SigapButton.create(ctx, id.sigapri.designsystem.R.style.Widget_Sigap_Button_Secondary).apply {
                text = "Menu debug (mock)"
                setSymbol("tune")
                setOnClickListener { ctx.startActivity(DebugActivity.intent(ctx)) }
            },
            android.widget.FrameLayout.LayoutParams(android.widget.FrameLayout.LayoutParams.WRAP_CONTENT, android.widget.FrameLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = ctx.resources.getDimensionPixelSize(id.sigapri.designsystem.R.dimen.sigap_space_2)
            },
        )
    }

    override val otpHint: Int get() = id.sigapri.R.string.otp_mock_hint
}

/** Preset lokasi pengguna (mock). */
enum class LocationPreset(val label: String, val description: String) {
    FIXTURE("Kampung Melayu", "Lokasi contoh fixture · banjir 350 m (dalam radius konfirmasi)"),
    KEMANGGISAN("Kemanggisan", "Dekat kejadian tujuan gabungan (Jakarta Barat)"),
    BANDUNG("Di luar Jakarta", "Tidak ada kejadian dalam 2 km → Beranda kosong"),
    UNKNOWN("Lokasi tidak diketahui", "Izin lokasi ditolak → tombol berganti \"Ikuti\""),
}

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

internal val ConditionLabels = listOf(
    NetworkCondition.ONLINE to ("Online" to "Semua panggilan backend berhasil."),
    NetworkCondition.OFFLINE to ("Offline" to "Semua panggilan gagal; laporan tetap tersimpan di outbox."),
    NetworkCondition.FLAKY to ("Putus-sambung" to "Sebagian panggilan gagal, termasuk setelah server menyimpan."),
    NetworkCondition.SLOW to ("Lambat" to "Setiap panggilan tertunda 3–8 detik."),
    NetworkCondition.SERVER_DOWN to ("Server tidak merespons" to "Perangkat online, server gagal (Beranda — error bila cache kosong)."),
)

internal val RoleLabels = listOf(
    MockRole.CITIZEN to ("Warga" to "Tanpa mode petugas."),
    MockRole.BPBD to ("Petugas BPBD DKI Jakarta" to "Andi Pratama · banjir, longsor, lainnya di Jakarta Timur & Jakarta Pusat (Detail → mode petugas)."),
    MockRole.DAMKAR to ("Petugas Damkar Jakarta Timur" to "Rizal Hakim · kebakaran di Jakarta Timur."),
)
