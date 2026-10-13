package id.sigapri.feature.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.repository.ReportRepository
import id.sigapri.core.model.OwnReport
import id.sigapri.core.platform.ConnectivityStatus
import id.sigapri.core.platform.SigapClock
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonRow
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.component.feedback.EmptyState
import id.sigapri.designsystem.component.feedback.Snackbar
import id.sigapri.designsystem.component.forms.TextArea
import id.sigapri.designsystem.component.navigation.BottomNav
import id.sigapri.designsystem.component.navigation.ModalBottomSheetHost
import id.sigapri.designsystem.component.navigation.TopAppBar
import id.sigapri.designsystem.component.screen.AdaptiveRow
import id.sigapri.designsystem.component.screen.AdaptiveRowAlignment
import id.sigapri.designsystem.component.screen.InfoNote
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.feature.home.UiMessage
import id.sigapri.navigation.Destinations
import java.time.Instant
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MyReportsUiState(
    val now: Instant,
    val reports: List<OwnReport> = emptyList(),
    /** False sampai outbox terbaca pertama kali (mencegah keadaan kosong berkedip). */
    val loaded: Boolean = false,
    val online: Boolean = true,
) {
    val processing: List<OwnReport> get() = reports.filterNot { it.syncState.isFinal }
    val done: List<OwnReport> get() = reports.filter { it.syncState.isFinal }
}

@HiltViewModel
class MyReportsViewModel @Inject constructor(
    private val reports: ReportRepository,
    connectivity: ConnectivityStatus,
    private val clock: SigapClock,
) : ViewModel() {
    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<UiMessage> = _messages

    val state: StateFlow<MyReportsUiState> = combine(reports.observeOwnReports(), connectivity.isOnline) { list, online ->
        MyReportsUiState(clock.now(), list, loaded = true, online = online)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MyReportsUiState(clock.now()))

    init {
        // Sekali saat layar dibuka (bukan polling): hasil moderasi/penyesuaian yang datang setelah laporan selesai.
        viewModelScope.launch { reports.refreshStatuses() }
    }

    /** Banding sekali; true bila diterima server. */
    suspend fun appeal(reportId: String, body: String): Boolean {
        val ok = reports.appeal(reportId, body).isSuccess
        _messages.tryEmit(UiMessage(if (ok) R.string.appeal_sent else R.string.action_failed))
        return ok
    }

    companion object {
        /** Alasan banding minimal 10 karakter, maks 400 (my-reports.jsx). */
        const val APPEAL_MIN = 10
        const val APPEAL_MAX = 400
    }
}

/** Aksi layar Laporan Saya. */
class MyReportsActions(
    val onTab: (String) -> Unit = {},
    val onReport: () -> Unit = {},
    val card: OwnReportActions = OwnReportActions(),
    val onAppeal: suspend (reportId: String, body: String) -> Boolean = { _, _ -> true },
)

/**
 * "Laporan Saya" (ui_kits/android/my-reports.jsx): status teks dan foto per laporan, dipisah "Sedang diproses" /
 * "Selesai diproses"; banding sekali untuk laporan yang dihapus. Kosong → `MyReportsEmpty` (empty-states.jsx).
 */
@Composable
fun MyReportsScreen(
    state: MyReportsUiState,
    actions: MyReportsActions,
    modifier: Modifier = Modifier,
    initialAppeal: String? = null,
    message: String? = null,
    messageSeq: Int = 0,
) {
    val c = SigapTheme.colors
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(message, messageSeq) { if (message != null) toast = message }
    LaunchedEffect(toast) { if (toast != null) { delay(TOAST); toast = null } }
    var appealFor by rememberSaveable { mutableStateOf(initialAppeal) }
    Box(modifier.fillMaxSize().background(c.paper)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.statusBarsPadding()) { TopAppBar(stringResource(R.string.reports_title)) }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    !state.loaded -> Unit
                    state.reports.isEmpty() -> MyReportsEmpty(onReport = actions.onReport)
                    else -> ReportList(state, actions.card, onAppeal = { appealFor = it })
                }
            }
            Box(Modifier.fillMaxWidth().background(c.white).navigationBarsPadding()) {
                BottomNav(active = Destinations.REPORTS, onChange = actions.onTab)
            }
        }
        toast?.let {
            Snackbar(
                it,
                Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(14f)
                    .navigationBarsPadding()
                    .padding(start = SigapDimens.space3, end = SigapDimens.space3, bottom = SigapLayout.snackbarAboveNav),
            )
        }
        appealFor?.let { id ->
            AppealSheet(onDismiss = { appealFor = null }, onSubmit = { text -> if (actions.onAppeal(id, text)) appealFor = null })
        }
    }
}

@Composable
private fun ReportList(state: MyReportsUiState, card: OwnReportActions, onAppeal: (String) -> Unit) {
    val actions = OwnReportActions(card.onOpenIncident, card.onDisputeCategory, card.onModerationInfo, onAppeal)
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = SigapDimens.space4, end = SigapDimens.space4, bottom = SigapDimens.space6),
        verticalArrangement = Arrangement.spacedBy(SigapDimens.space3),
    ) {
        InfoNote(
            "info",
            stringResource(R.string.reports_note),
            contentPadding = PaddingValues(horizontal = SigapDimens.space3, vertical = SigapLayout.gap10),
        )
        if (state.processing.isNotEmpty()) {
            GroupHead(stringResource(R.string.reports_processing), state.processing.size)
            state.processing.forEach { OwnReportCard(it, state.now, actions) }
        }
        if (state.done.isNotEmpty()) {
            GroupHead(stringResource(R.string.reports_done), state.done.size)
            state.done.forEach { OwnReportCard(it, state.now, actions) }
        }
    }
}

/** Kepala kelompok: `title-s` + "N laporan" `body-s` ink-3, rata baseline (my-reports.jsx `head`). */
@Composable
private fun GroupHead(title: String, count: Int) {
    val c = SigapTheme.colors
    AdaptiveRow(
        content = { Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.titleS, color = c.ink1) },
        trailing = { Text(stringResource(R.string.reports_count, count), style = SigapTheme.typography.bodyS, color = c.ink3) },
        modifier = Modifier.fillMaxWidth().padding(top = SigapDimens.space1),
        alignment = AdaptiveRowAlignment.Baseline,
    )
}

/** Keadaan kosong (empty-states.jsx `MyReportsEmpty`). */
@Composable
private fun MyReportsEmpty(onReport: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = SigapDimens.space4, end = SigapDimens.space4, bottom = SigapDimens.space10),
        verticalArrangement = Arrangement.spacedBy(SigapDimens.space5, Alignment.CenterVertically),
    ) {
        EmptyState(
            title = stringResource(R.string.reports_empty_title),
            icon = "assignment",
            body = stringResource(R.string.reports_empty_body),
            primaryLabel = stringResource(R.string.reports_empty_action),
            onPrimary = onReport,
        )
        InfoNote("schedule_send", stringResource(R.string.reports_empty_note), contentPadding = PaddingValues(horizontal = SigapLayout.notePadding, vertical = SigapDimens.space3))
    }
}

/** Sheet "Ajukan banding" (my-reports.jsx): alasan 10–400 karakter, sekali per laporan. */
@Composable
private fun BoxScope.AppealSheet(onDismiss: () -> Unit, onSubmit: suspend (String) -> Unit) {
    val c = SigapTheme.colors
    val scope = rememberCoroutineScope()
    var text by rememberSaveable { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val title = stringResource(R.string.appeal_title)
    ModalBottomSheetHost(title = title, onDismiss = onDismiss) {
        Column(
            Modifier
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = SigapDimens.space5, end = SigapDimens.space5, top = SigapDimens.space1, bottom = SigapDimens.space4),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space3),
        ) {
            Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.titleL, color = c.ink1)
            Text(stringResource(R.string.appeal_body), style = SigapTheme.typography.bodyM, color = c.ink2)
            TextArea(
                value = text,
                onValueChange = { text = it },
                label = stringResource(R.string.appeal_label),
                rows = 3,
                maxLength = MyReportsViewModel.APPEAL_MAX,
                helper = stringResource(R.string.appeal_helper),
            )
            ButtonRow(
                secondary = { Button(stringResource(id.sigapri.designsystem.R.string.sigap_cancel), onClick = onDismiss, variant = ButtonVariant.Secondary) },
                primary = {
                    Button(
                        stringResource(R.string.appeal_submit),
                        onClick = {
                            sending = true
                            scope.launch { onSubmit(text.trim()); sending = false }
                        },
                        fullWidth = true,
                        enabled = !sending && text.trim().length >= MyReportsViewModel.APPEAL_MIN,
                    )
                },
            )
        }
    }
}

private val TOAST = 3_200.milliseconds

/** Laporan Saya tersambung ke [MyReportsViewModel]. */
@Composable
fun MyReportsRoute(
    onTab: (String) -> Unit,
    onReport: () -> Unit,
    onOpenIncident: (String) -> Unit,
    onDisputeCategory: (String) -> Unit,
    onModerationInfo: () -> Unit,
    vm: MyReportsViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var seq by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(vm) { vm.messages.collect { m -> message = resources.getString(m.res); seq++ } }
    MyReportsScreen(
        state = state,
        actions = MyReportsActions(
            onTab = onTab,
            onReport = onReport,
            card = OwnReportActions(onOpenIncident = onOpenIncident, onDisputeCategory = onDisputeCategory, onModerationInfo = onModerationInfo),
            onAppeal = vm::appeal,
        ),
        message = message,
        messageSeq = seq,
    )
}

