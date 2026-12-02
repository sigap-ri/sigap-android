@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package id.sigapri.feature.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.AbuseReason
import id.sigapri.core.model.Category
import id.sigapri.core.model.ContentTarget
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentDetail
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.MergeFeedbackReason
import id.sigapri.designsystem.R as DsR
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.component.feedback.EmptyState
import id.sigapri.designsystem.component.feedback.EmptyStateLayout
import id.sigapri.designsystem.component.feedback.EmptyStateVariant
import id.sigapri.designsystem.component.feedback.OfflineBanner
import id.sigapri.designsystem.component.feedback.Skeleton
import id.sigapri.designsystem.component.feedback.Snackbar
import id.sigapri.designsystem.component.feedback.SystemNote
import id.sigapri.designsystem.component.feedback.SystemNoteKind
import id.sigapri.designsystem.component.incident.AISummaryCard
import id.sigapri.designsystem.component.incident.CategoryGlyph
import id.sigapri.designsystem.component.incident.GuidanceBar
import id.sigapri.designsystem.component.incident.IncidentCard
import id.sigapri.designsystem.component.incident.IncidentCardVariant
import id.sigapri.designsystem.component.incident.MediaTile
import id.sigapri.designsystem.component.incident.OfficialNotice
import id.sigapri.designsystem.component.incident.ReportItem
import id.sigapri.designsystem.component.incident.StatusChip
import id.sigapri.designsystem.component.navigation.TopAppBar
import id.sigapri.designsystem.component.navigation.TopAppBarAction
import id.sigapri.designsystem.component.official.OfficerModeBar
import id.sigapri.designsystem.component.screen.InfoNote
import id.sigapri.designsystem.component.screen.InfoNoteTone
import id.sigapri.designsystem.component.screen.ReasonSheet
import id.sigapri.designsystem.component.screen.SectionHead
import id.sigapri.designsystem.component.screen.SignalRow
import id.sigapri.designsystem.component.screen.boldLead
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.model.colors
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.feature.officer.SplitSheet
import id.sigapri.feature.officer.StatusSheet
import id.sigapri.platform.remotePhoto
import id.sigapri.ui.categoryLabel
import id.sigapri.ui.incidentCategoryLabel
import id.sigapri.ui.key
import java.time.Duration
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/** Sheet yang terbuka di atas Detail (detail-screen.jsx `sheet`). */
sealed interface DetailSheet {
    data object Merge : DetailSheet
    data object Category : DetailSheet
    data class Abuse(val target: ContentTarget, val targetId: String) : DetailSheet

    /** Mode petugas: ubah status (officer.jsx `StatusSheet`) dan pisahkan laporan (`SplitSheet`). */
    data object Status : DetailSheet
    data object Split : DetailSheet
}

/** Aksi Detail yang diteruskan ke ViewModel / navigasi. */
class DetailActions(
    val onBack: () -> Unit = {},
    val onShare: () -> Unit = {},
    /** "Lihat sumber" pada Informasi Resmi (OfficialNotice) — membuka `source_url` instansi. */
    val onOpenUrl: (String) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onOpenMedia: (Int) -> Unit = {},
    val onDismissTip: () -> Unit = {},
    val onSetCorroborated: (Boolean) -> Unit = {},
    val onSetFollowing: (Boolean) -> Unit = {},
    val onSetHelpful: (String, Boolean) -> Unit = { _, _ -> },
    val onPostComment: suspend (String, Boolean) -> Boolean = { _, _ -> false },
    val onFlag: (ContentTarget, String, AbuseReason, String?) -> Unit = { _, _, _, _ -> },
    val onMergeFeedback: (MergeFeedbackReason, String?) -> Unit = { _, _ -> },
    val onDisputeCategory: (Category, String?) -> Unit = { _, _ -> },
    val onWriteUpdate: () -> Unit = {},
    val onChangeStatus: (IncidentStatus, String) -> Unit = { _, _ -> },
    val onSplit: (List<String>, String) -> Unit = { _, _ -> },
)

/** Detail kejadian (detail-screen.jsx + states.jsx DetailStateScreen). */
@Composable
fun DetailScreen(
    state: DetailUiState,
    actions: DetailActions,
    modifier: Modifier = Modifier,
    focusComments: Boolean = false,
    initialSheet: DetailSheet? = null,
    message: String? = null,
    messageSeq: Int = 0,
) {
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(message, messageSeq) { if (message != null) toast = message }
    LaunchedEffect(toast) { if (toast != null) { delay(TOAST); toast = null } }
    var sheet by remember { mutableStateOf(initialSheet) }
    val scroll = rememberScrollState()
    val scrolled by remember { derivedStateOf { scroll.value > SCROLLED_PX } }
    Box(modifier.fillMaxSize().background(SigapTheme.colors.paper)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            val shareAction = TopAppBarAction("share", stringResource(R.string.detail_share), actions.onShare)
            TopAppBar(
                stringResource(R.string.detail_title),
                onBack = actions.onBack,
                divider = scrolled,
                actions = if (state.phase == DetailPhase.Ready) listOf(shareAction) else emptyList(),
            )
            state.officer?.let { OfficerModeBar(it.agency, officer = SigapFormat.shortName(it.officerName)) }
            if (!state.online && state.phase == DetailPhase.Ready) {
                OfflineBanner(lastSync = state.lastSync?.let(SigapFormat::clock) ?: "–")
            }
            when (state.phase) {
                DetailPhase.Loading -> DetailLoading()
                DetailPhase.Error -> DetailError(state, actions)
                DetailPhase.Ready -> {
                    // Ready selalu membawa kejadian + detail; null di sini = keadaan yang tidak mungkin, tidak ada yang digambar.
                    val incident = state.incident
                    val detail = state.detail
                    if (incident != null && detail != null) {
                        DetailContent(state, incident, detail, actions, scroll, focusComments, onSheet = { sheet = it }, Modifier.weight(1f))
                        DetailActionBar(state, actions) { sheet = it }
                    }
                }
            }
        }
        // Pisahkan laporan hanya dalam kewenangan (di luar kewenangan: "Kamu masih bisa menulis update resmi" — update
        // saja). Digambar di atas isi tetapi di bawah sheet & scrim yang dideklarasikan sesudahnya.
        if (state.canChangeStatus && state.phase == DetailPhase.Ready && state.detail?.reports?.isNotEmpty() == true) {
            Button(
                stringResource(R.string.officer_split_button),
                onClick = { sheet = DetailSheet.Split },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = SigapDimens.space4, bottom = SigapLayout.splitButtonBottom),
                variant = ButtonVariant.Tonal,
                icon = "call_split",
            )
        }
        toast?.let {
            Snackbar(
                it,
                Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(14f)
                    .navigationBarsPadding()
                    .padding(start = SigapDimens.space3, end = SigapDimens.space3, bottom = SigapLayout.detailSnackbarBottom),
            )
        }
        when (val s = sheet) {
            DetailSheet.Merge -> ReasonSheet(
                title = stringResource(R.string.sheet_merge_title),
                body = stringResource(R.string.sheet_merge_body),
                options = listOf(
                    stringResource(R.string.sheet_merge_opt_different),
                    stringResource(R.string.sheet_merge_opt_far),
                    stringResource(R.string.sheet_merge_opt_category),
                    stringResource(R.string.sheet_merge_opt_irrelevant),
                ),
                placeholder = stringResource(R.string.sheet_merge_placeholder),
                confirmLabel = stringResource(R.string.sheet_feedback_confirm),
                onCancel = { sheet = null },
                onConfirm = { i, note -> sheet = null; actions.onMergeFeedback(MergeFeedbackReason.entries[i], note.ifBlank { null }) },
            )
            DetailSheet.Status -> state.incident?.let { inc ->
                StatusSheet(inc, onCancel = { sheet = null }, onSave = { s, r -> sheet = null; actions.onChangeStatus(s, r) })
            }
            DetailSheet.Split -> SplitSheet(state.detail?.reports.orEmpty(), onCancel = { sheet = null }, onConfirm = { ids, r -> sheet = null; actions.onSplit(ids, r) })
            DetailSheet.Category -> ReasonSheet(
                title = stringResource(R.string.sheet_category_title),
                body = stringResource(R.string.sheet_category_body),
                options = CATEGORY_ORDER.map { categoryLabel(it) },
                placeholder = stringResource(R.string.sheet_category_placeholder),
                confirmLabel = stringResource(R.string.sheet_feedback_confirm),
                onCancel = { sheet = null },
                onConfirm = { i, note -> sheet = null; actions.onDisputeCategory(CATEGORY_ORDER[i], note.ifBlank { null }) },
            )
            is DetailSheet.Abuse -> ReasonSheet(
                title = stringResource(R.string.sheet_abuse_title),
                body = stringResource(R.string.sheet_abuse_body),
                options = listOf(
                    stringResource(R.string.sheet_abuse_opt_misleading),
                    stringResource(R.string.sheet_abuse_opt_spam),
                    stringResource(R.string.sheet_abuse_opt_victim),
                    stringResource(R.string.sheet_abuse_opt_abusive),
                ),
                placeholder = stringResource(R.string.sheet_abuse_placeholder),
                confirmLabel = stringResource(R.string.sheet_abuse_confirm),
                onCancel = { sheet = null },
                onConfirm = { i, note -> sheet = null; actions.onFlag(s.target, s.targetId, ABUSE_ORDER[i], note.ifBlank { null }) },
            )
            null -> Unit
        }
    }
}

private val TOAST = 3_500.milliseconds
private const val SCROLLED_PX = 4

/** Urutan pilihan sheet kategori (detail-screen.jsx): Banjir, Kebakaran, Jalan tertutup, Longsor, Lainnya. */
private val CATEGORY_ORDER = listOf(Category.FLOOD, Category.FIRE, Category.ROAD, Category.LANDSLIDE, Category.OTHER)
private val ABUSE_ORDER = listOf(AbuseReason.MISLEADING, AbuseReason.SPAM, AbuseReason.VICTIM_FACE_OR_CHILD, AbuseReason.ABUSIVE)

/** Laporan dianggap "terlambat terkirim" bila diterima server ≥ 5 menit setelah dilaporkan → tampil dua waktu. */
private val LATE_SEND: Duration = Duration.ofMinutes(5)

@Composable
private fun DetailContent(
    state: DetailUiState,
    incident: Incident,
    detail: IncidentDetail,
    actions: DetailActions,
    scroll: androidx.compose.foundation.ScrollState,
    focusComments: Boolean,
    onSheet: (DetailSheet) -> Unit,
    modifier: Modifier,
) {
    val c = SigapTheme.colors
    val now = state.now
    val sep = stringResource(DsR.string.sigap_meta_separator)
    // Dibuka dari tombol Komentar (Feed): gulir ke bagian Komentar, 12 dp di bawah tepi atas (detail-screen.jsx).
    var commentsY by remember { mutableStateOf<Int?>(null) }
    var focused by rememberSaveable { mutableStateOf(false) }
    val focusGap = with(LocalDensity.current) { SigapDimens.space3.roundToPx() }
    LaunchedEffect(focusComments, commentsY) {
        val y = commentsY
        if (focusComments && !focused && y != null) {
            scroll.scrollTo((y - focusGap).coerceAtLeast(0))
            focused = true
        }
    }
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(scroll)
            .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space1, bottom = SigapDimens.space6),
        verticalArrangement = Arrangement.spacedBy(SigapDimens.space6),
    ) {
        detail.mergedFrom?.let { from ->
            InfoNote(
                icon = "call_merge",
                text = boldLead(stringResource(R.string.detail_merged_into, from.title), stringResource(R.string.detail_merged_rest)),
                tone = InfoNoteTone.Navy,
                iconSize = SigapLayout.icon20,
                contentPadding = PaddingValues(start = SigapLayout.notePadding, end = SigapLayout.notePadding, top = SigapDimens.space3, bottom = SigapDimens.space1),
                below = {
                    Button(stringResource(R.string.detail_not_same), onClick = { onSheet(DetailSheet.Merge) }, variant = ButtonVariant.Text)
                },
            )
        }
        state.adjustment?.let { a ->
            SystemNote(
                title = a.title,
                kind = SystemNoteKind.Adjustment,
                body = a.body,
                time = a.at?.let(SigapFormat::clock),
                actionLabel = stringResource(R.string.adjust_dispute),
                onAction = { onSheet(DetailSheet.Category) },
            )
        }
        // Kepala: kategori + status, judul, lokasi, waktu.
        Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
            // Membungkus pada skala font besar (chip status turun ke baris berikut, kata tidak patah).
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2),
                verticalArrangement = Arrangement.spacedBy(SigapDimens.space1),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryGlyph(incident.canonicalCategory.key, status = incident.status.key, size = SigapLayout.detailGlyph)
                Text(incidentCategoryLabel(incident), style = SigapTheme.typography.labelL, color = incident.canonicalCategory.key.colors.ink)
                StatusChip(status = incident.status.key)
            }
            Text(
                incident.title,
                Modifier.padding(top = SigapDimens.space1).semantics { heading() },
                style = SigapTheme.typography.headlineM,
                color = c.ink1,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap6)) {
                Icon("location_on", size = SigapLayout.icon18, tint = c.ink2)
                Text(incident.areaLong ?: incident.areaShort, style = SigapTheme.typography.bodyM, color = c.ink2)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap6)) {
                Icon("schedule", size = SigapLayout.icon16, tint = c.ink3)
                Text(SigapFormat.incidentTime(incident.startedAt, incident.lastReportAt, incident.reportCount, now), style = SigapTheme.typography.bodyS, color = c.ink3)
            }
        }
        detail.guidance?.let { g ->
            GuidanceBar(g.text, source = "Imbauan ${g.agency}$sep${SigapFormat.clock(g.issuedAt)}")
        }
        // Sinyal warga: jumlah laporan & konfirmasi (sinyal, bukan bukti).
        Card(PaddingValues(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space1, bottom = SigapDimens.space3)) {
            SignalRow("description", stringResource(R.string.detail_reports_strong, incident.reportCount), stringResource(R.string.detail_reports_rest))
            Hairline()
            if (incident.corroborationCount > 0) {
                SignalRow("groups", stringResource(R.string.detail_confirm_strong, incident.corroborationCount), stringResource(R.string.detail_confirm_rest))
            } else {
                SignalRow("groups", stringResource(R.string.detail_confirm_none_strong), stringResource(R.string.detail_confirm_none_rest))
            }
            Text(stringResource(R.string.detail_confirm_note), Modifier.padding(start = SigapLayout.signalNoteInset), style = SigapTheme.typography.bodyS, color = c.ink3)
        }
        incident.inconsistency?.let { inc ->
            SystemNote(
                title = inc.title,
                kind = SystemNoteKind.Inconsistency,
                body = inc.body,
                time = SigapFormat.clock(inc.detectedAt),
                // Petugas meninjau laporan yang belum sejalan lewat "Pisahkan laporan" (detail-screen.jsx "Tinjau laporan").
                actionLabel = if (state.officer != null) stringResource(R.string.officer_review) else null,
                onAction = if (state.officer != null) ({ onSheet(DetailSheet.Split) }) else null,
            )
        }
        if (state.tipVisible) {
            InfoNote(
                icon = "lightbulb",
                text = boldLead(stringResource(R.string.detail_tip_strong), stringResource(R.string.detail_tip_rest)),
                tone = InfoNoteTone.Navy,
                iconSize = SigapLayout.icon20,
                contentPadding = PaddingValues(start = SigapLayout.notePadding, end = SigapDimens.space1, top = SigapDimens.space3, bottom = SigapDimens.space3),
                trailing = {
                    id.sigapri.designsystem.component.core.IconButton("close", stringResource(R.string.detail_tip_close), actions.onDismissTip, color = c.ink2)
                },
            )
        }
        // Informasi Resmi — selalu bagian terpisah dengan badge "Resmi · [Instansi]".
        Section {
            SectionHead(stringResource(R.string.detail_official), aside = stringResource(R.string.detail_official_aside))
            if (detail.officialUpdates.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.detail_official_empty_title),
                    layout = EmptyStateLayout.Inline,
                    icon = "account_balance",
                    body = stringResource(R.string.detail_official_empty_body),
                )
            } else {
                detail.officialUpdates.forEach { o ->
                    OfficialNotice(
                        agency = o.agency,
                        body = o.body,
                        time = SigapFormat.clock(o.publishedAt),
                        title = o.title,
                        onSource = o.sourceUrl?.let { url -> { actions.onOpenUrl(url) } },
                    )
                }
            }
        }
        val ai = detail.aiSummary ?: incident.aiSummary
        if (ai != null) {
            AISummaryCard(ai.summary, updatedText = SigapFormat.ageLong(ai.generatedAt, now), basis = stringResource(R.string.detail_ai_basis, ai.basisReportCount))
        } else {
            EmptyState(
                title = stringResource(R.string.detail_ai_empty_title),
                layout = EmptyStateLayout.Inline,
                icon = "auto_awesome",
                body = stringResource(R.string.detail_ai_empty_body),
            )
        }
        Section {
            SectionHead(stringResource(R.string.detail_media), aside = incident.mediaCount.takeIf { it > 0 }?.let { stringResource(R.string.detail_media_aside, it) })
            if (detail.media.isEmpty()) {
                EmptyState(title = stringResource(R.string.detail_media_empty), layout = EmptyStateLayout.Inline, icon = "image")
            } else {
                Row(
                    Modifier
                        .offset(x = -SigapDimens.screenMargin)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = SigapDimens.screenMargin),
                    horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2),
                ) {
                    detail.media.forEachIndexed { i, m ->
                        MediaTile(
                            kind = m.kind.key,
                            sensitive = m.sensitive,
                            caption = m.capturedAt?.let(SigapFormat::clock),
                            image = remotePhoto(m.id),
                            onOpen = { actions.onOpenMedia(i) },
                        )
                    }
                }
            }
        }
        // Laporan warga.
        Column {
            SectionHead(stringResource(R.string.detail_reports), aside = stringResource(R.string.detail_reports_aside, incident.reportCount))
            detail.reports.forEachIndexed { i, r ->
                if (i > 0) Hairline(SigapLayout.reportDividerInset)
                val late = Duration.between(r.reportedAt, r.receivedAt) >= LATE_SEND
                ReportItem(
                    name = r.displayName,
                    text = r.text,
                    reportedAt = SigapFormat.clock(r.reportedAt),
                    distance = r.distanceM?.let { stringResource(R.string.detail_distance_from, SigapFormat.distance(it.toDouble())) },
                    sentAt = if (late) SigapFormat.clock(r.receivedAt) else null,
                    media = r.photoCount.takeIf { it > 0 }?.let { stringResource(R.string.detail_photos_count, it) },
                    onReport = { onSheet(DetailSheet.Abuse(ContentTarget.REPORT, r.id)) },
                )
            }
        }
        if (state.commentsEnabled) {
            Box(Modifier.onPlaced { commentsY = it.positionInParent().y.roundToInt() }) {
                CommentsSection(state, incident, detail, actions, onSheet)
            }
        }
        if (detail.changes.isNotEmpty()) ChangesSection(detail)
        if (detail.mergedFrom == null && state.officer == null) {
            Box(Modifier.offset(x = -SigapDimens.space3)) {
                Button(stringResource(R.string.detail_mismatch), onClick = { onSheet(DetailSheet.Merge) }, variant = ButtonVariant.Text, icon = "call_split")
            }
        }
    }
}

@Composable
private fun ColumnScope.DetailLoading() {
    val label = stringResource(R.string.detail_loading)
    Column(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .semantics { contentDescription = label; liveRegion = LiveRegionMode.Polite }
            .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space1, bottom = SigapDimens.space6),
        verticalArrangement = Arrangement.spacedBy(SigapDimens.space6),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(SigapLayout.gap10)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
                Skeleton(height = SigapLayout.detailGlyph, circle = true)
                Skeleton(width = SigapLayout.skeletonCatW, height = SigapLayout.skeletonLine)
                Skeleton(width = SigapLayout.skeletonStatusW, height = SigapLayout.skeletonTitle, radius = SigapLayout.skeletonTitle)
            }
            Box(Modifier.fillMaxWidth(0.92f)) { Skeleton(height = SigapLayout.skeletonTitle, radius = SigapLayout.skeletonTitleRadius) }
            Box(Modifier.fillMaxWidth(0.56f)) { Skeleton(height = SigapLayout.skeletonTitle, radius = SigapLayout.skeletonTitleRadius) }
            Box(Modifier.fillMaxWidth(0.80f)) { Skeleton(height = SigapLayout.skeletonLine) }
            Box(Modifier.fillMaxWidth(0.48f)) { Skeleton(height = SigapLayout.skeletonLineXs) }
        }
        Card(PaddingValues(SigapDimens.space4)) {
            Column(verticalArrangement = Arrangement.spacedBy(SigapLayout.skeletonHeadH)) {
                listOf(0.60f, 0.70f).forEach { w ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SigapDimens.space3)) {
                        Skeleton(height = SigapLayout.signalIcon, circle = true)
                        Box(Modifier.fillMaxWidth(w)) { Skeleton(height = SigapLayout.skeletonLine) }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(SigapLayout.gap10)) {
            Skeleton(width = SigapLayout.skeletonHeadW, height = SigapLayout.skeletonHeadH)
            Skeleton(height = SigapLayout.skeletonCardTall, radius = SigapShapes.radiusLg)
        }
        Skeleton(height = SigapLayout.skeletonCardAi, radius = SigapShapes.radiusLg)
        Row(horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
            repeat(3) { Skeleton(width = SigapLayout.skeletonMedia, height = SigapLayout.skeletonMedia, radius = SigapShapes.radiusMd) }
        }
    }
    Column(
        Modifier.fillMaxWidth().background(SigapTheme.colors.white).drawTopHairline()
            .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space3, bottom = SigapDimens.space4),
        verticalArrangement = Arrangement.spacedBy(SigapDimens.space3),
    ) {
        Box(Modifier.fillMaxWidth(0.58f)) { Skeleton(height = SigapLayout.skeletonLineXs) }
        Row(horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
            Skeleton(width = SigapLayout.skeletonButtonW, height = SigapDimens.touchMin, radius = SigapDimens.touchMin)
            Box(Modifier.weight(1f)) { Skeleton(height = SigapDimens.touchMin, radius = SigapDimens.touchMin) }
        }
    }
}

/** Detail — error (states.jsx): pesan + ringkasan terakhir yang tersimpan di HP. */
@Composable
private fun ColumnScope.DetailError(state: DetailUiState, actions: DetailActions) {
    var retrying by remember { mutableStateOf(false) }
    LaunchedEffect(state.loading) { if (!state.loading) retrying = false }
    val sep = stringResource(DsR.string.sigap_meta_separator)
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = SigapDimens.space4, vertical = SigapDimens.space6),
        verticalArrangement = Arrangement.spacedBy(SigapDimens.space5),
    ) {
        EmptyState(
            title = stringResource(R.string.detail_error_title),
            variant = EmptyStateVariant.Error,
            body = stringResource(R.string.detail_error_body),
            primaryLabel = stringResource(if (retrying) R.string.retry_running else DsR.string.sigap_retry),
            onPrimary = { retrying = true; actions.onRetry() },
            secondaryLabel = stringResource(R.string.detail_error_back),
            onSecondary = actions.onBack,
        )
        state.incident?.let { i ->
            Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
                Text(
                    stringResource(R.string.detail_error_saved, state.lastSync?.let(SigapFormat::clock) ?: "–"),
                    style = SigapTheme.typography.labelM,
                    color = SigapTheme.colors.ink3,
                )
                IncidentCard(
                    category = i.canonicalCategory.key,
                    title = categoryLabel(i.canonicalCategory) + sep + i.street,
                    status = i.status.key,
                    subtitle = listOfNotNull(i.areaShort, state.distanceM?.let(SigapFormat::distance)).joinToString(sep),
                    confirmations = i.corroborationCount,
                    reports = i.reportCount,
                    official = i.primaryAgency,
                    variant = IncidentCardVariant.Card,
                )
            }
        }
    }
}
