@file:OptIn(ExperimentalLayoutApi::class)

package id.sigapri.feature.officer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import id.sigapri.R
import id.sigapri.core.data.remote.OfficerRules
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.OfficerRole
import id.sigapri.core.model.PublicReport
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonRow
import id.sigapri.designsystem.component.core.ButtonSize
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.component.forms.RadioOption
import id.sigapri.designsystem.component.forms.Switch
import id.sigapri.designsystem.component.forms.TextArea
import id.sigapri.designsystem.component.forms.TextField
import id.sigapri.designsystem.component.incident.CategoryChip
import id.sigapri.designsystem.component.incident.CategoryGlyph
import id.sigapri.designsystem.component.incident.OfficialNotice
import id.sigapri.designsystem.component.incident.StatusChip
import id.sigapri.designsystem.component.navigation.ModalBottomSheetHost
import id.sigapri.designsystem.component.navigation.TopAppBar
import id.sigapri.designsystem.component.official.OfficerModeBar
import id.sigapri.designsystem.component.screen.CheckRow
import id.sigapri.designsystem.component.screen.InfoNote
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.ui.key
import java.time.Instant
import id.sigapri.designsystem.R as DsR

/** Opsi status untuk petugas (officer.jsx `OFFICER_STATUS`) — "Belum terkonfirmasi" hanya dari sistem. */
private val OFFICER_STATUSES = listOf(
    Triple(IncidentStatus.ACTIVE, R.string.officer_status_active_desc, listOf(R.string.officer_reason_active_1, R.string.officer_reason_active_2)),
    Triple(
        IncidentStatus.MONITORING,
        R.string.officer_status_monitoring_desc,
        listOf(R.string.officer_reason_monitoring_1, R.string.officer_reason_monitoring_2, R.string.officer_reason_monitoring_3),
    ),
    Triple(
        IncidentStatus.RESOLVED,
        R.string.officer_status_resolved_desc,
        listOf(R.string.officer_reason_resolved_1, R.string.officer_reason_resolved_2, R.string.officer_reason_resolved_3),
    ),
)

@Composable
private fun SheetColumn(content: @Composable () -> Unit) = Column(
    Modifier
        .navigationBarsPadding()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(start = SigapDimens.space5, end = SigapDimens.space5, top = SigapDimens.space1, bottom = SigapDimens.space4),
    verticalArrangement = Arrangement.spacedBy(SigapDimens.space3),
) { content() }

/**
 * "Ubah status kejadian" (officer.jsx `StatusSheet`): Berlangsung / Mereda / Selesai, alasan WAJIB (chip contoh atau
 * teks ≥ 5 karakter) yang ditampilkan ke warga dan masuk Riwayat perubahan.
 */
@Composable
fun BoxScope.StatusSheet(incident: Incident, onCancel: () -> Unit, onSave: (IncidentStatus, String) -> Unit) {
    val c = SigapTheme.colors
    val current = incident.status
    var selected by rememberSaveable { mutableStateOf(if (current == IncidentStatus.ACTIVE) IncidentStatus.MONITORING else current) }
    var reason by rememberSaveable { mutableStateOf("") }
    val title = stringResource(R.string.officer_status_title)
    ModalBottomSheetHost(title, onCancel) {
        SheetColumn {
            Column(verticalArrangement = Arrangement.spacedBy(SigapLayout.gap2)) {
                Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.titleL, color = c.ink1)
                Text(incident.title, style = SigapTheme.typography.bodyS, color = c.ink3)
            }
            OFFICER_STATUSES.forEach { (status, desc, _) ->
                val label = stringResource(status.key.labelRes) + if (status == current) stringResource(R.string.officer_status_current) else ""
                RadioOption(
                    label,
                    selected = selected == status,
                    onSelect = { selected = status; reason = "" },
                    description = stringResource(desc),
                    trailing = { CategoryGlyph(incident.canonicalCategory.key, status = status.key, size = SigapLayout.detailGlyph) },
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space1)) {
                Text(stringResource(R.string.officer_reason), style = SigapTheme.typography.titleS, color = c.ink1)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
                    OFFICER_STATUSES.firstOrNull { it.first == selected }?.third?.forEach { r ->
                        val text = stringResource(r)
                        CategoryChip(selected = reason == text, onClick = { reason = text }, label = text)
                    }
                }
                TextArea(
                    reason,
                    { reason = it },
                    placeholder = stringResource(R.string.officer_reason_placeholder),
                    maxLength = OfficerRules.REASON_MAX,
                    rows = 2,
                    helper = stringResource(R.string.officer_reason_helper),
                )
            }
            if (selected == IncidentStatus.RESOLVED) {
                InfoNote("info", stringResource(R.string.officer_resolved_note), textColor = c.ink1)
            }
            ButtonRow(
                secondary = { Button(stringResource(DsR.string.sigap_cancel), onClick = onCancel, variant = ButtonVariant.Secondary) },
                primary = {
                    Button(
                        stringResource(R.string.officer_status_save),
                        onClick = { onSave(selected, reason.trim()) },
                        fullWidth = true,
                        enabled = selected != current && reason.trim().length >= OfficerRules.REASON_MIN,
                    )
                },
            )
        }
    }
}

/** "Pisahkan laporan" (officer.jsx `SplitSheet`): laporan terpilih membentuk kejadian baru; alasan wajib. */
@Composable
fun BoxScope.SplitSheet(reports: List<PublicReport>, onCancel: () -> Unit, onConfirm: (List<String>, String) -> Unit) {
    val c = SigapTheme.colors
    var picked by rememberSaveable { mutableStateOf(setOf<String>()) }
    var reason by rememberSaveable { mutableStateOf("") }
    val title = stringResource(R.string.officer_split_title)
    ModalBottomSheetHost(title, onCancel) {
        SheetColumn {
            Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space1)) {
                Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.titleL, color = c.ink1)
                Text(stringResource(R.string.officer_split_body), style = SigapTheme.typography.bodyM, color = c.ink2)
            }
            Column(
                Modifier.fillMaxWidth().clip(SigapShapes.md).background(c.white).border(SigapLayout.hairline, c.line, SigapShapes.md),
            ) {
                reports.forEachIndexed { i, r ->
                    CheckRow(
                        title = r.displayName + stringResource(DsR.string.sigap_meta_separator) + SigapFormat.clock(r.reportedAt),
                        checked = r.id in picked,
                        onCheckedChange = { on -> picked = if (on) picked + r.id else picked - r.id },
                        body = r.text,
                        divider = i > 0,
                    )
                }
            }
            TextArea(
                reason,
                { reason = it },
                placeholder = stringResource(R.string.officer_split_reason),
                maxLength = OfficerRules.REASON_MAX,
                rows = 2,
                helper = stringResource(R.string.officer_split_helper),
            )
            ButtonRow(
                secondary = { Button(stringResource(DsR.string.sigap_cancel), onClick = onCancel, variant = ButtonVariant.Secondary) },
                primary = {
                    Button(
                        stringResource(R.string.officer_split_confirm),
                        onClick = { onConfirm(reports.filter { it.id in picked }.map { it.id }, reason.trim()) },
                        fullWidth = true,
                        enabled = picked.isNotEmpty() && reason.trim().length >= OfficerRules.REASON_MIN,
                    )
                },
            )
        }
    }
}

class OfficialUpdateActions(
    val onCancel: () -> Unit = {},
    val onBody: (String) -> Unit = {},
    val onSource: (String) -> Unit = {},
    val onNotify: (Boolean) -> Unit = {},
    val onPublish: () -> Unit = {},
)

data class OfficialUpdateDraft(val body: String = "", val source: String = "", val notify: Boolean = true)

/** "Tulis Update Resmi" (officer.jsx `OfficialUpdateForm`): pratinjau untuk warga sebelum terbit. */
@Composable
fun OfficialUpdateScreen(
    incident: Incident,
    officer: OfficerRole,
    draft: OfficialUpdateDraft,
    now: Instant,
    actions: OfficialUpdateActions,
    modifier: Modifier = Modifier,
    publishing: Boolean = false,
    message: String? = null,
) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    Box(modifier.fillMaxSize().background(c.paper)) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        TopAppBar(stringResource(R.string.officer_form_title), onBack = actions.onCancel, navIcon = "close", navLabel = stringResource(DsR.string.sigap_cancel))
        OfficerModeBar(officer.agency, officer = SigapFormat.shortName(officer.officerName))
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space4, bottom = SigapDimens.space6),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space5),
        ) {
            Row(
                Modifier.fillMaxWidth().background(c.white, SigapShapes.md).border(SigapLayout.hairline, c.line, SigapShapes.md).padding(SigapDimens.space3),
                horizontalArrangement = Arrangement.spacedBy(SigapDimens.space3),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryGlyph(incident.canonicalCategory.key, status = incident.status.key, size = SigapLayout.glyph36)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SigapDimens.space1)) {
                    Text(incident.title, style = t.titleS, color = c.ink1)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap6), verticalArrangement = Arrangement.spacedBy(SigapDimens.space1), itemVerticalAlignment = Alignment.CenterVertically) {
                        StatusChip(status = incident.status.key)
                        Text(stringResource(R.string.officer_form_reports, incident.reportCount), style = t.bodyS, color = c.ink3)
                    }
                }
            }
            TextArea(
                draft.body,
                actions.onBody,
                label = stringResource(R.string.officer_form_body),
                maxLength = OfficerRules.UPDATE_MAX,
                rows = 5,
                helper = stringResource(R.string.officer_form_body_helper),
            )
            TextField(
                draft.source,
                actions.onSource,
                label = stringResource(R.string.officer_form_source),
                placeholder = stringResource(R.string.officer_form_source_placeholder),
                leadingIcon = "link",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
            Box(Modifier.fillMaxWidth().background(c.white, SigapShapes.lg).border(SigapLayout.hairline, c.line, SigapShapes.lg).padding(horizontal = SigapDimens.space4)) {
                Switch(draft.notify, actions.onNotify, label = stringResource(R.string.officer_form_notify), description = stringResource(R.string.officer_form_notify_desc))
            }
            Column(verticalArrangement = Arrangement.spacedBy(SigapLayout.gap10)) {
                Text(stringResource(R.string.officer_form_preview), Modifier.semantics { heading() }, style = t.titleS, color = c.ink1)
                OfficialNotice(officer.agency, body = draft.body.ifBlank { "…" }, time = SigapFormat.clock(now))
            }
        }
        val line = c.line
        Column(
            Modifier
                .fillMaxWidth()
                .background(c.white)
                .drawBehind { drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), SigapLayout.hairline.toPx()) }
                .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space3, bottom = SigapDimens.space4),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space2),
        ) {
            Button(
                stringResource(R.string.officer_form_publish),
                onClick = actions.onPublish,
                size = ButtonSize.Lg,
                icon = "campaign",
                fullWidth = true,
                enabled = !publishing && draft.body.trim().length >= OfficerRules.UPDATE_MIN,
            )
            Text(
                stringResource(R.string.officer_form_footer, officer.agency, SigapFormat.shortName(officer.officerName)),
                Modifier.fillMaxWidth(),
                style = t.bodyS,
                color = c.ink3,
                textAlign = TextAlign.Center,
            )
        }
    }
    message?.let {
        id.sigapri.designsystem.component.feedback.Snackbar(
            it,
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                .padding(start = SigapDimens.space3, end = SigapDimens.space3, bottom = SigapLayout.fabBottomOverNav),
        )
    }
    }
}
