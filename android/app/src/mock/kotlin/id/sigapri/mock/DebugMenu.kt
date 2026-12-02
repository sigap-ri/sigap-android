package id.sigapri.mock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import id.sigapri.core.platform.NetworkCondition
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.component.forms.RadioOption
import id.sigapri.designsystem.component.forms.Switch
import id.sigapri.designsystem.component.navigation.TopAppBar
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.navigation.DeepLinks
import id.sigapri.navigation.FlavorNavigation
import id.sigapri.navigation.HomeRoute
import kotlinx.serialization.Serializable

/**
 * Menu debug khusus varian mock: simulator jaringan, preset lokasi, dan skenario data untuk mencapai semua keadaan
 * layar FLOWS (offline, server tidak merespons, di luar radius, komentar ditutup, "Masih terjadi?", …). Bukan bagian
 * design — alat pengembang (docs/visual-diff.md V25); tidak ada di varian prod. Pintu: tab Profil dan deep link
 * `sigapri://debug`. Termasuk pengganti peran akun (warga / petugas BPBD / petugas Damkar) dan pengirim contoh
 * notifikasi sistem.
 */
@Serializable
data object DebugRoute

object MockFlavorNavigation : FlavorNavigation {
    override fun NavGraphBuilder.register(nav: NavController) {
        composable<DebugRoute>(deepLinks = listOf(navDeepLink { uriPattern = "${DeepLinks.SCHEME}://debug" })) {
            DebugMenuScreen(hiltViewModel(), onBack = { nav.popBackStack() }, onHome = { route -> nav.navigate(route) })
        }
    }

    @Composable
    override fun ProfileExtra(nav: NavController) {
        Box(Modifier.padding(top = SigapDimens.space2)) {
            Button("Menu debug (mock)", onClick = { nav.navigate(DebugRoute) }, variant = ButtonVariant.Secondary, icon = "tune")
        }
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

private val ConditionLabels = listOf(
    NetworkCondition.ONLINE to ("Online" to "Semua panggilan backend berhasil."),
    NetworkCondition.OFFLINE to ("Offline" to "Semua panggilan gagal; laporan tetap tersimpan di outbox."),
    NetworkCondition.FLAKY to ("Putus-sambung" to "Sebagian panggilan gagal, termasuk setelah server menyimpan."),
    NetworkCondition.SLOW to ("Lambat" to "Setiap panggilan tertunda 3–8 detik."),
    NetworkCondition.SERVER_DOWN to ("Server tidak merespons" to "Perangkat online, server gagal (Beranda — error bila cache kosong)."),
)

private val RoleLabels = listOf(
    MockRole.CITIZEN to ("Warga" to "Tanpa mode petugas."),
    MockRole.BPBD to ("Petugas BPBD DKI Jakarta" to "Andi Pratama · banjir, longsor, lainnya di Jakarta Timur & Jakarta Pusat (Detail → mode petugas)."),
    MockRole.DAMKAR to ("Petugas Damkar Jakarta Timur" to "Rizal Hakim · kebakaran di Jakarta Timur."),
)

@Composable
fun DebugMenuScreen(viewModel: DebugMenuViewModel, onBack: () -> Unit, onHome: (HomeRoute) -> Unit) {
    val condition by viewModel.condition.collectAsStateWithLifecycle()
    val location by viewModel.currentLocation.collectAsStateWithLifecycle()
    var preset by remember { mutableStateOf(if (location == null) LocationPreset.UNKNOWN else LocationPreset.FIXTURE) }
    var commentsOpen by remember { mutableStateOf(true) }
    val role by viewModel.role.collectAsStateWithLifecycle()
    val activity = androidx.activity.compose.LocalActivity.current
    val askPush = id.sigapri.platform.rememberNotificationPermission { granted -> if (granted) viewModel.sendSamplePush() }
    DebugMenuContent(
        condition = condition,
        onSelect = viewModel::set,
        preset = preset,
        onPreset = { preset = it; viewModel.setLocation(it) },
        commentsOpen = commentsOpen,
        onCommentsOpen = { commentsOpen = it; viewModel.setCommentsOpen(it) },
        onStillHappening = { viewModel.stillHappeningId?.let { onHome(HomeRoute(stillHappening = it)) } },
        onReporterReminder = { viewModel.stillHappeningId?.let { onHome(HomeRoute(stillHappening = it, stillReporter = true)) } },
        onTipAgain = viewModel::showTipAgain,
        onClearCache = viewModel::clearCache,
        onHideReport = viewModel::hideOneReport,
        onClearReports = viewModel::clearReports,
        onReloadReports = viewModel::reloadReports,
        role = role,
        onRole = viewModel::setRole,
        onPush = { askPush() },
        onResetOnboarding = { viewModel.resetOnboarding { activity?.recreate() } },
        onSignOut = viewModel::signOut,
        onBack = onBack,
    )
}

@Composable
fun DebugMenuContent(
    condition: NetworkCondition,
    onSelect: (NetworkCondition) -> Unit,
    onBack: () -> Unit,
    preset: LocationPreset = LocationPreset.FIXTURE,
    onPreset: (LocationPreset) -> Unit = {},
    commentsOpen: Boolean = true,
    onCommentsOpen: (Boolean) -> Unit = {},
    onStillHappening: () -> Unit = {},
    onReporterReminder: () -> Unit = {},
    onTipAgain: () -> Unit = {},
    onClearCache: () -> Unit = {},
    onHideReport: () -> Unit = {},
    onClearReports: () -> Unit = {},
    onReloadReports: () -> Unit = {},
    role: MockRole = MockRole.CITIZEN,
    onRole: (MockRole) -> Unit = {},
    onPush: () -> Unit = {},
    onResetOnboarding: () -> Unit = {},
    onSignOut: () -> Unit = {},
) {
    Column(Modifier.fillMaxSize().background(SigapTheme.colors.surfaceApp).statusBarsPadding().navigationBarsPadding()) {
        TopAppBar("Menu debug (mock)", onBack = onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(SigapDimens.screenMargin),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space2),
        ) {
            Heading("Simulator jaringan")
            ConditionLabels.forEach { (value, text) ->
                RadioOption(text.first, selected = condition == value, onSelect = { onSelect(value) }, description = text.second)
            }
            Heading("Lokasi pengguna")
            LocationPreset.entries.forEach { p -> RadioOption(p.label, selected = preset == p, onSelect = { onPreset(p) }, description = p.description) }
            Heading("Skenario")
            Switch(commentsOpen, onCommentsOpen, label = "Komentar Banjir Jl. Jatinegara Barat dibuka", description = "Matikan = ditutup sementara oleh moderator")
            Button("Tampilkan \"Masih terjadi?\"", onClick = onStillHappening, variant = ButtonVariant.Secondary, fullWidth = true)
            Button("Tampilkan pengingat pelapor (tiap 3 jam)", onClick = onReporterReminder, variant = ButtonVariant.Secondary, fullWidth = true)
            Button("Tampilkan lagi petunjuk Detail", onClick = onTipAgain, variant = ButtonVariant.Secondary, fullWidth = true)
            Button("Hapus cache kejadian", onClick = onClearCache, variant = ButtonVariant.Secondary, fullWidth = true)
            Heading("Laporan Saya")
            Button("Sembunyikan sementara satu laporan", onClick = onHideReport, variant = ButtonVariant.Secondary, fullWidth = true)
            Button("Kosongkan Laporan Saya", onClick = onClearReports, variant = ButtonVariant.Secondary, fullWidth = true)
            Button("Isi ulang contoh Laporan Saya", onClick = onReloadReports, variant = ButtonVariant.Secondary, fullWidth = true)
            Heading("Peran akun")
            RoleLabels.forEach { (r, text) -> RadioOption(text.first, selected = role == r, onSelect = { onRole(r) }, description = text.second) }
            Heading("Notifikasi & akun")
            Button("Kirim contoh notifikasi sistem", onClick = onPush, variant = ButtonVariant.Secondary, fullWidth = true)
            Button("Tampilkan lagi onboarding & masuk", onClick = onResetOnboarding, variant = ButtonVariant.Secondary, fullWidth = true)
            Button("Keluar akun", onClick = onSignOut, variant = ButtonVariant.Secondary, fullWidth = true)
        }
    }
}

@Composable
private fun Heading(text: String) =
    Text(text, Modifier.padding(top = SigapDimens.space2), style = SigapTheme.typography.titleM, color = SigapTheme.colors.textPrimary)
