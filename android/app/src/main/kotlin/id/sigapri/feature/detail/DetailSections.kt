@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package id.sigapri.feature.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import id.sigapri.R
import id.sigapri.core.data.CommentRules
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.AuthorType
import id.sigapri.core.model.Comment
import id.sigapri.core.model.ContentTarget
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentDetail
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonRow
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.component.feedback.SystemNote
import id.sigapri.designsystem.component.feedback.SystemNoteKind
import id.sigapri.designsystem.component.forms.TextArea
import id.sigapri.designsystem.component.incident.CommentItem
import id.sigapri.designsystem.component.official.AuditItem
import id.sigapri.designsystem.component.screen.SectionHead
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.ui.incidentCategoryLabel
import id.sigapri.ui.key
import kotlinx.coroutines.launch

// Bagian halaman Detail (ui_kits/android/detail-screen.jsx): komentar, riwayat perubahan, dan bilah aksi warga/petugas.
// Dipisah dari DetailScreen.kt agar tiap berkas tetap mudah dibaca.

@Composable
internal fun Section(content: @Composable ColumnScope.() -> Unit) =
    Column(verticalArrangement = Arrangement.spacedBy(SigapLayout.gap10), content = content)

@Composable
internal fun Card(padding: PaddingValues, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier
        .fillMaxWidth()
        .clip(SigapShapes.lg)
        .background(SigapTheme.colors.white)
        .border(SigapLayout.hairline, SigapTheme.colors.line, SigapShapes.lg)
        .padding(padding),
    content = content,
)

@Composable
internal fun Hairline(start: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp(0f)) =
    Box(Modifier.padding(start = start).fillMaxWidth().height(SigapLayout.hairline).background(SigapTheme.colors.line))

/** Tab urutan komentar (detail-screen.jsx): teks `label-l`, aktif `navy-800`, lainnya `ink-3`. */
@Composable
private fun SortTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .heightIn(min = SigapDimens.touchMin)
            .clip(SigapShapes.full)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = SigapDimens.space3),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = SigapTheme.typography.labelL, color = if (selected) SigapTheme.colors.navy800 else SigapTheme.colors.ink3)
    }
}

@Composable
internal fun CommentsSection(state: DetailUiState, incident: Incident, detail: IncidentDetail, actions: DetailActions, onSheet: (DetailSheet) -> Unit) {
    val c = SigapTheme.colors
    var byHelpful by rememberSaveable { mutableStateOf(true) }
    var draft by rememberSaveable { mutableStateOf("") }
    var anonymous by rememberSaveable { mutableStateOf(state.anonDefault) }
    val scope = rememberCoroutineScope()
    val helpfulOf = { cm: Comment -> cm.helpfulCount + (if (state.pending.helpful[cm.id] == true && cm.id !in (detail.viewer.helpfulComments)) 1 else 0) }
    val ordered = if (byHelpful) detail.comments.sortedByDescending(helpfulOf) else detail.comments.sortedByDescending { it.createdAt }
    // Komentar instansi selalu di atas.
    val sorted = ordered.filter { it.authorType == AuthorType.AGENCY } + ordered.filter { it.authorType != AuthorType.AGENCY }
    val issue = CommentRules.issueOf(draft)
    val rateLimited = state.myRecentComments >= CommentRules.MAX_PER_HOUR
    Column {
        SectionHead(stringResource(R.string.detail_comments), aside = stringResource(R.string.detail_comments_aside, detail.comments.size))
        Row(Modifier.padding(top = SigapDimens.space1 / 2), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap6)) {
            Icon("chat_bubble", size = SigapLayout.icon16, tint = c.ink3)
            Text(stringResource(R.string.detail_comments_note), Modifier.weight(1f), style = SigapTheme.typography.bodyS, color = c.ink3)
        }
        FlowRow(Modifier.padding(top = SigapDimens.space1).offset(x = -SigapDimens.space2), horizontalArrangement = Arrangement.spacedBy(SigapDimens.space1)) {
            SortTab(stringResource(R.string.detail_comments_helpful), byHelpful) { byHelpful = true }
            SortTab(stringResource(R.string.detail_comments_newest), !byHelpful) { byHelpful = false }
        }
        sorted.forEachIndexed { i, cm ->
            if (i > 0) Hairline(SigapLayout.commentDividerInset)
            val helpful = state.helpful(cm.id)
            CommentItem(
                text = cm.text,
                time = SigapFormat.clock(cm.createdAt),
                name = cm.displayName,
                agency = cm.agency,
                distance = cm.authorDistanceM?.let { stringResource(R.string.detail_distance_from, SigapFormat.distance(it.toDouble())) },
                helpfulCount = helpfulOf(cm),
                helpful = helpful,
                onHelpful = if (state.online) ({ actions.onSetHelpful(cm.id, !helpful) }) else null,
                onReport = { onSheet(DetailSheet.Abuse(ContentTarget.COMMENT, cm.id)) },
            )
        }
        if (!incident.commentsOpen) {
            SystemNote(
                title = stringResource(R.string.detail_comments_closed_title),
                kind = SystemNoteKind.Moderation,
                body = stringResource(R.string.detail_comments_closed_body),
                modifier = Modifier.padding(top = SigapDimens.space3),
            )
        } else {
            Column(
                Modifier
                    .padding(top = SigapDimens.space3)
                    .fillMaxWidth()
                    .clip(SigapShapes.lg)
                    .background(c.white)
                    .border(SigapLayout.hairline, c.line, SigapShapes.lg)
                    .padding(SigapDimens.space3),
                verticalArrangement = Arrangement.spacedBy(SigapLayout.gap10),
            ) {
                TextArea(
                    value = draft,
                    onValueChange = { draft = it },
                    rows = 2,
                    maxLength = CommentRules.MAX_LENGTH,
                    placeholder = stringResource(R.string.detail_comment_placeholder),
                    helper = stringResource(R.string.detail_comment_helper),
                    enabled = state.online,
                )
                val problem = when {
                    issue == CommentRules.Issue.LINK -> stringResource(R.string.detail_comment_link)
                    issue == CommentRules.Issue.PHONE -> stringResource(R.string.detail_comment_phone)
                    rateLimited -> stringResource(R.string.detail_comment_rate)
                    else -> null
                }
                if (problem != null) {
                    Row(
                        Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                        horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap6),
                    ) {
                        Icon("error", size = SigapLayout.icon16, tint = c.error)
                        Text(problem, style = SigapTheme.typography.bodyS, color = c.error)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
                    val asLabel = if (anonymous || state.myName == null) stringResource(R.string.detail_comment_as_anon) else stringResource(R.string.detail_comment_as, state.myName)
                    Row(
                        Modifier
                            .weight(1f)
                            .heightIn(min = SigapDimens.touchMin)
                            .clickable(enabled = state.myName != null, role = Role.Switch) { anonymous = !anonymous }
                            .semantics { toggleableState = if (anonymous) ToggleableState.On else ToggleableState.Off },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2),
                    ) {
                        Icon(if (anonymous) "visibility_off" else "person", size = SigapLayout.icon18, tint = c.navy800)
                        Text(asLabel, style = SigapTheme.typography.bodyS, color = c.ink2)
                    }
                    Button(
                        stringResource(R.string.detail_comment_send),
                        onClick = { scope.launch { if (actions.onPostComment(draft.trim(), anonymous)) draft = "" } },
                        icon = "send",
                        enabled = state.online && CommentRules.canPost(draft, state.myRecentComments),
                    )
                }
                Row(
                    Modifier.fillMaxWidth().drawTopHairline().padding(top = SigapLayout.gap10),
                    horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap6),
                ) {
                    Icon("gavel", size = SigapLayout.icon16, tint = c.ink3)
                    Text(stringResource(R.string.detail_comment_rules), style = SigapTheme.typography.bodyS, color = c.ink3)
                }
            }
        }
    }
}

/** Garis atas 1 dp `--line` (`borderTop: 1px solid var(--line)`). */
@Composable
internal fun Modifier.drawTopHairline(): Modifier {
    val line = SigapTheme.colors.line
    return drawWithContent {
        drawContent()
        drawLine(line, Offset.Zero, Offset(size.width, 0f), strokeWidth = SigapLayout.hairline.toPx())
    }
}

@Composable
internal fun ChangesSection(detail: IncidentDetail) {
    var all by rememberSaveable { mutableStateOf(false) }
    val list = if (all) detail.changes else detail.changes.take(2)
    Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space3)) {
        SectionHead(stringResource(R.string.detail_changes), aside = stringResource(R.string.detail_changes_aside, detail.changes.size))
        Card(PaddingValues(SigapDimens.space4)) {
            list.forEachIndexed { i, ch ->
                AuditItem(
                    actor = ch.actorDisplay,
                    action = ch.action,
                    kind = ch.kind.key,
                    official = ch.official,
                    reason = ch.reason,
                    time = SigapFormat.clock(ch.occurredAt),
                    last = i == list.lastIndex,
                )
            }
        }
        if (detail.changes.size > 2) {
            Box(Modifier.offset(x = -SigapDimens.space3)) {
                Button(
                    if (all) stringResource(R.string.detail_changes_hide) else stringResource(R.string.detail_changes_all, detail.changes.size),
                    onClick = { all = !all },
                    variant = ButtonVariant.Text,
                    trailingIcon = if (all) "expand_less" else "expand_more",
                )
            }
        }
    }
}

/** Bilah aksi bawah: "Saya melihat ini" hanya dalam radius 500 m; di luar radius berganti "Ikuti". */
@Composable
internal fun DetailActionBar(state: DetailUiState, actions: DetailActions, onSheet: (DetailSheet) -> Unit) {
    val c = SigapTheme.colors
    val dist = state.distanceM?.let(SigapFormat::distance)
    state.officer?.let { officer ->
        OfficerActionBar(state, officer, actions, onStatus = { onSheet(DetailSheet.Status) })
        return
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(c.white)
            .drawTopHairline()
            .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapLayout.actionBarTop, bottom = SigapDimens.space4),
        verticalArrangement = Arrangement.spacedBy(SigapLayout.gap10),
    ) {
        if (dist != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap6)) {
                Icon("near_me", size = SigapLayout.icon16, tint = c.ink3)
                Text(
                    stringResource(if (state.inside) R.string.detail_distance_inside else R.string.detail_distance_outside, dist),
                    style = SigapTheme.typography.bodyS,
                    color = c.ink3,
                )
            }
        }
        val following = state.following
        if (!state.inside) {
            Button(
                stringResource(if (following) R.string.detail_following_outside else R.string.detail_follow),
                onClick = { actions.onSetFollowing(!following) },
                variant = if (following) ButtonVariant.Tonal else ButtonVariant.Primary,
                icon = if (following) "notifications_active" else "notifications",
                fullWidth = true,
                enabled = state.online,
            )
        } else {
            val confirmed = state.corroborated
            ButtonRow(
                secondary = {
                    Button(
                        stringResource(if (following) R.string.detail_following else R.string.detail_follow),
                        onClick = { actions.onSetFollowing(!following) },
                        variant = if (following) ButtonVariant.Tonal else ButtonVariant.Secondary,
                        icon = if (following) "notifications_active" else "notifications",
                        enabled = state.online,
                    )
                },
                primary = {
                    Button(
                        stringResource(if (confirmed) R.string.detail_confirmed else R.string.detail_confirm),
                        onClick = { actions.onSetCorroborated(!confirmed) },
                        variant = if (confirmed) ButtonVariant.Tonal else ButtonVariant.Primary,
                        icon = if (confirmed) "check" else "visibility",
                        fullWidth = true,
                        enabled = state.online,
                    )
                },
            )
        }
    }
}

/**
 * Bilah aksi mode petugas (detail-screen.jsx): catatan atas nama instansi atau penjelasan di luar kewenangan, lalu
 * "Ubah status" (nonaktif di luar kategori/wilayah kewenangan) + "Update Resmi".
 */
@Composable
private fun OfficerActionBar(state: DetailUiState, officer: id.sigapri.core.model.OfficerRole, actions: DetailActions, onStatus: () -> Unit) {
    val c = SigapTheme.colors
    val incident = state.incident ?: return
    val note = when {
        state.canChangeStatus -> stringResource(R.string.officer_note_scope, officer.agency)
        !officer.inScope(incident) -> stringResource(R.string.officer_note_out, incidentCategoryLabel(incident), officer.agency)
        // Wilayah = bagian terakhir area_long ("Kemanggisan, Palmerah, Jakarta Barat" → "Jakarta Barat").
        else -> stringResource(R.string.officer_note_out_region, incident.areaLong?.substringAfterLast(',')?.trim() ?: incident.areaShort, officer.agency)
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(c.white)
            .drawTopHairline()
            .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapLayout.actionBarTop, bottom = SigapDimens.space4),
        verticalArrangement = Arrangement.spacedBy(SigapLayout.gap10),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap6)) {
            Icon("shield_person", size = SigapLayout.icon16, tint = c.ink3)
            Text(note, style = SigapTheme.typography.bodyS, color = c.ink3)
        }
        ButtonRow(
            secondary = {
                Button(
                    stringResource(R.string.officer_change_status),
                    onClick = onStatus,
                    variant = ButtonVariant.Secondary,
                    enabled = state.online && state.canChangeStatus,
                )
            },
            primary = {
                Button(stringResource(R.string.officer_write_update), onClick = actions.onWriteUpdate, icon = "edit_note", fullWidth = true, enabled = state.online)
            },
        )
    }
}

/** Skeleton Detail (states.jsx `DetailStateScreen` loading) mengikuti tata letak asli. */
