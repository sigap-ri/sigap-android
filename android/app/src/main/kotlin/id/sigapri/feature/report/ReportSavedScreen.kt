package id.sigapri.feature.report

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import id.sigapri.R
import id.sigapri.core.data.repository.ReportRepository
import id.sigapri.core.model.OwnReport
import id.sigapri.core.platform.SigapClock
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonSize
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.component.navigation.TopAppBar
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.feature.reports.OwnReportActions
import id.sigapri.feature.reports.OwnReportCard
import id.sigapri.navigation.SavedRoute
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import javax.inject.Inject

data class ReportSavedUiState(val now: Instant, val report: OwnReport? = null)

/** Laporan yang baru tersimpan, diikuti langsung dari outbox (status teks & foto berubah saat worker berjalan). */
@HiltViewModel
class ReportSavedViewModel @Inject constructor(
    savedState: SavedStateHandle,
    reports: ReportRepository,
    clock: SigapClock,
) : ViewModel() {
    private val reportId = savedState.toRoute<SavedRoute>().reportId
    val state: StateFlow<ReportSavedUiState> = reports.observeOwnReport(reportId)
        .map { ReportSavedUiState(clock.now(), it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportSavedUiState(clock.now()))
}

/**
 * "Laporan tersimpan" (ui_kits/android/report-saved.jsx): tombol kirim tidak pernah gagal karena jaringan — laporan
 * sudah di HP. Kartu menampilkan status pengiriman sebenarnya dari outbox.
 */
@Composable
fun ReportSavedScreen(
    state: ReportSavedUiState,
    onMyReports: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    Column(modifier.fillMaxSize().background(c.paper).statusBarsPadding().navigationBarsPadding()) {
        TopAppBar(
            title = "",
            onBack = onClose,
            navIcon = "close",
            navLabel = stringResource(id.sigapri.designsystem.R.string.sigap_close),
        )
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space2, bottom = SigapDimens.space6),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space6),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(start = SigapDimens.space2, end = SigapDimens.space2, top = SigapDimens.space2),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(SigapDimens.space3),
            ) {
                Box(Modifier.size(SigapLayout.savedBadge).background(c.navy100, SigapShapes.full), contentAlignment = Alignment.Center) {
                    Icon("download_done", size = SigapLayout.savedIcon, weight = 500, tint = c.navy800)
                }
                Text(stringResource(R.string.saved_title), Modifier.semantics { heading() }, style = t.headlineL, color = c.ink1, textAlign = TextAlign.Center)
                Text(stringResource(R.string.saved_body), style = t.bodyL, color = c.ink1, textAlign = TextAlign.Center)
                Text(stringResource(R.string.saved_note), style = t.bodyM, color = c.ink2, textAlign = TextAlign.Center)
            }
            state.report?.let { OwnReportCard(it, state.now, OwnReportActions(), highlight = false) }
        }
        val line = c.line
        Column(
            Modifier
                .fillMaxWidth()
                .background(c.white)
                .drawBehind { drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), SigapLayout.hairline.toPx()) }
                .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space3, bottom = SigapDimens.space4),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space1),
        ) {
            Button(stringResource(R.string.saved_my_reports), onClick = onMyReports, size = ButtonSize.Lg, fullWidth = true)
            Button(stringResource(R.string.saved_back_to_map), onClick = onClose, variant = ButtonVariant.Text, fullWidth = true)
        }
    }
}

@Composable
fun ReportSavedRoute(onMyReports: () -> Unit, onClose: () -> Unit, vm: ReportSavedViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    ReportSavedScreen(state, onMyReports, onClose)
}
