package id.sigapri.feature.profile

import android.content.Intent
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.sigapri.core.model.Incident
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

// ---------------------------------------------------------------- Profil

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
            onDeleteAccount = { vm.deleteAccount() },
            onSignIn = onSignIn,
        ),
        message = message,
        extra = extra,
    )
}

// ---------------------------------------------------------------- Riwayat

@Composable
fun HistoryRoute(onBack: () -> Unit, onOpen: (Incident) -> Unit, vm: HistoryViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    HistoryScreen(state, onBack, onOpen)
}

// ---------------------------------------------------------------- Privasi & konten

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

@Composable
fun AgencyPendingRoute(onClose: () -> Unit, onHelp: () -> Unit, vm: AgencyPendingViewModel = hiltViewModel()) {
    val status by vm.status.collectAsStateWithLifecycle()
    status?.let { AgencyPendingScreen(it, onClose, onHelp) }
}

private val TOAST = 3_200.milliseconds
