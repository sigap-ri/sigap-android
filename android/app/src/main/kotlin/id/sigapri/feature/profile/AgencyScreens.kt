@file:OptIn(ExperimentalLayoutApi::class)

package id.sigapri.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.zIndex
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.AgencyApplicationStatus
import id.sigapri.core.model.Category
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonSize
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.component.feedback.Snackbar
import id.sigapri.designsystem.component.forms.RadioOption
import id.sigapri.designsystem.component.forms.Switch
import id.sigapri.designsystem.component.forms.TextField
import id.sigapri.designsystem.component.incident.CategoryChip
import id.sigapri.designsystem.component.incident.OfficialBadge
import id.sigapri.designsystem.component.incident.OfficialBadgeSize
import id.sigapri.designsystem.component.navigation.TopAppBar
import id.sigapri.designsystem.component.official.AuditItem
import id.sigapri.designsystem.component.official.AuditKind
import id.sigapri.designsystem.component.screen.DocNote
import id.sigapri.designsystem.component.screen.DocPoint
import id.sigapri.designsystem.component.screen.IconBadge
import id.sigapri.designsystem.component.screen.SettingsDivider
import id.sigapri.designsystem.component.screen.StepHeader
import id.sigapri.designsystem.component.screen.UploadRow
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.ui.categoryLabel
import id.sigapri.ui.key
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Lampiran terpilih (nama + ukuran). */
data class AgencyDocument(val name: String, val bytes: Long)

data class AgencyFormState(
    val step: Int = 0,
    val agency: String,
    val scopes: Set<Category> = emptySet(),
    val email: String = "",
    val employeeId: String = "",
    val document: AgencyDocument? = null,
    val agree: Boolean = false,
    val sending: Boolean = false,
) {
    /** Email dinas wajib berdomain `.go.id` (Keputusan tambahan #9). */
    val emailOk: Boolean get() = email.contains('@') && email.trim().lowercase().endsWith(".go.id")
    val canNext: Boolean
        get() = when (step) {
            0 -> scopes.isNotEmpty()
            1 -> emailOk && employeeId.trim().length >= EMPLOYEE_ID_MIN && document != null
            else -> agree && !sending
        }

    companion object {
        const val STEPS = 3
        const val EMPLOYEE_ID_MIN = 8
    }
}

class AgencyActions(
    val onBack: () -> Unit = {},
    val onAgency: (String) -> Unit = {},
    val onScope: (Category) -> Unit = {},
    val onEmail: (String) -> Unit = {},
    val onEmployeeId: (String) -> Unit = {},
    val onPickDocument: () -> Unit = {},
    val onAgree: (Boolean) -> Unit = {},
    val onNext: () -> Unit = {},
)

/** Ukuran berkas "480 KB" / "1,2 MB". */
fun fileSize(bytes: Long): String =
    if (bytes < 1_048_576) "${(bytes / 1024.0).toInt().coerceAtLeast(1)} KB" else String.format(Locale.forLanguageTag("id-ID"), "%.1f MB", bytes / 1_048_576.0)

/** Pengajuan akun instansi tiga langkah (agency-apply.jsx `AgencyApplyScreen`). */
@Composable
fun AgencyApplyScreen(state: AgencyFormState, agencies: List<String>, scopes: List<Category>, actions: AgencyActions, modifier: Modifier = Modifier, message: String? = null) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    val stepLabel = stringResource(R.string.perm_step, state.step + 1, AgencyFormState.STEPS)
    // categoryLabel() memanggil stringResource (@Composable), jadi tidak bisa di lambda joinToString — map dulu.
    @Suppress("SimplifiableCallChain")
    val scopeLabels = scopes.filter { it in state.scopes }.map { categoryLabel(it) }.joinToString(", ")
    Box(modifier.fillMaxSize().background(c.paper)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            TopAppBar(
                stringResource(R.string.agency_title),
                onBack = actions.onBack,
                navIcon = if (state.step == 0) "close" else "arrow_back",
                navLabel = stringResource(if (state.step == 0) id.sigapri.designsystem.R.string.sigap_close else id.sigapri.designsystem.R.string.sigap_back),
            )
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space1, bottom = SigapDimens.space6),
                verticalArrangement = Arrangement.spacedBy(SigapDimens.space5),
            ) {
                when (state.step) {
                    0 -> {
                        StepHeader(0, AgencyFormState.STEPS, stepLabel, stringResource(R.string.agency_step1_title), body = stringResource(R.string.agency_step1_body))
                        Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
                            Text(stringResource(R.string.agency_agency), Modifier.semantics { heading() }, style = t.titleS, color = c.ink2)
                            agencies.forEach { a -> RadioOption(a, selected = state.agency == a, onSelect = { actions.onAgency(a) }) }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
                            Text(stringResource(R.string.agency_scope), Modifier.semantics { heading() }, style = t.titleS, color = c.ink2)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
                                scopes.forEach { k -> CategoryChip(selected = k in state.scopes, onClick = { actions.onScope(k) }, category = k.key) }
                            }
                            Text(
                                if (state.scopes.isNotEmpty()) stringResource(R.string.agency_scope_selected, scopeLabels) else stringResource(R.string.agency_scope_none),
                                style = t.bodyS,
                                color = c.ink3,
                            )
                        }
                    }
                    1 -> {
                        StepHeader(1, AgencyFormState.STEPS, stepLabel, stringResource(R.string.agency_step2_title), body = stringResource(R.string.agency_step2_body))
                        TextField(
                            state.email,
                            actions.onEmail,
                            label = stringResource(R.string.agency_email),
                            leadingIcon = "mail",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            error = if (state.email.isNotBlank() && !state.emailOk) stringResource(R.string.agency_email_error) else null,
                            helper = if (state.emailOk) stringResource(R.string.agency_email_helper) else null,
                        )
                        TextField(
                            state.employeeId,
                            actions.onEmployeeId,
                            label = stringResource(R.string.agency_nip),
                            leadingIcon = "badge",
                            helper = stringResource(R.string.agency_nip_helper),
                        )
                        UploadRow(
                            label = stringResource(R.string.agency_doc),
                            hint = state.document?.let { "${it.name}${stringResource(id.sigapri.designsystem.R.string.sigap_meta_separator)}${fileSize(it.bytes)}" }
                                ?: stringResource(R.string.agency_doc_hint),
                            done = state.document != null,
                            onPick = actions.onPickDocument,
                        )
                        DocNote(stringResource(R.string.agency_doc_note), icon = "lock")
                    }
                    else -> {
                        StepHeader(2, AgencyFormState.STEPS, stepLabel, stringResource(R.string.agency_step3_title))
                        Column(
                            Modifier.fillMaxWidth().background(c.white, SigapShapes.lg).border(SigapLayout.hairline, c.line, SigapShapes.lg)
                                .padding(horizontal = SigapLayout.notePadding, vertical = SigapDimens.space1),
                        ) {
                            listOf(
                                stringResource(R.string.agency_agency) to state.agency,
                                stringResource(R.string.agency_summary_scope) to scopeLabels,
                                stringResource(R.string.agency_email) to state.email,
                                stringResource(R.string.agency_summary_nip) to state.employeeId,
                                stringResource(R.string.agency_summary_doc) to (state.document?.name ?: stringResource(R.string.agency_summary_no_doc)),
                            ).forEachIndexed { i, (k, v) ->
                                if (i > 0) SettingsDivider()
                                id.sigapri.designsystem.component.screen.AdaptiveRow(
                                    content = { Text(k, style = t.bodyM, color = c.ink3) },
                                    trailing = { Text(v, style = t.labelL, color = c.ink1, textAlign = TextAlign.End) },
                                    modifier = Modifier.fillMaxWidth().padding(vertical = SigapLayout.notePadding),
                                    gap = SigapDimens.space3,
                                    alignment = id.sigapri.designsystem.component.screen.AdaptiveRowAlignment.Baseline,
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(SigapLayout.gap10)) {
                            Text(stringResource(R.string.agency_can_do), Modifier.semantics { heading() }, style = t.titleS, color = c.ink2)
                            DocPoint("edit_note", stringResource(R.string.agency_can_update), body = stringResource(R.string.agency_can_update_body, state.agency))
                            DocPoint("swap_vert", stringResource(R.string.agency_can_status), body = stringResource(R.string.agency_can_status_body))
                            DocPoint("call_split", stringResource(R.string.agency_can_split), body = stringResource(R.string.agency_can_split_body))
                        }
                        Box(Modifier.fillMaxWidth().background(c.white, SigapShapes.lg).border(SigapLayout.hairline, c.line, SigapShapes.lg).padding(horizontal = SigapLayout.notePadding)) {
                            Switch(state.agree, actions.onAgree, label = stringResource(R.string.agency_agree), description = stringResource(R.string.agency_agree_desc))
                        }
                        // Badge + keterangan; keterangan turun ke baris baru bila tidak muat (skala font besar).
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap10),
                            verticalArrangement = Arrangement.spacedBy(SigapLayout.gap6),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            OfficialBadge(state.agency, size = OfficialBadgeSize.Sm)
                            Text(stringResource(R.string.agency_badge_example), style = t.bodyS, color = c.ink3)
                        }
                    }
                }
            }
            val line = c.line
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(c.white)
                    .drawBehind { drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), SigapLayout.hairline.toPx()) }
                    .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space3, bottom = SigapDimens.space4),
                verticalArrangement = Arrangement.spacedBy(SigapLayout.gap6),
            ) {
                Button(
                    stringResource(if (state.step == 2) R.string.agency_submit else R.string.onboarding_next),
                    onClick = actions.onNext,
                    size = ButtonSize.Lg,
                    fullWidth = true,
                    icon = if (state.step == 2) "send" else null,
                    enabled = state.canNext,
                )
                Text(stringResource(R.string.agency_footer), Modifier.fillMaxWidth(), style = t.bodyS, color = c.ink3, textAlign = TextAlign.Center)
            }
        }
        message?.let {
            Snackbar(it, Modifier.align(Alignment.BottomCenter).zIndex(14f).navigationBarsPadding().padding(start = SigapDimens.space3, end = SigapDimens.space3, bottom = SigapLayout.fabBottomOverNav))
        }
    }
}

private val SUBMITTED = DateTimeFormatter.ofPattern("d MMM yyyy, HH.mm", Locale.forLanguageTag("id-ID")).withZone(SigapFormat.WIB)
private val ETA = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"))

/** "Pengajuan sedang diperiksa" (agency-apply.jsx `AgencyPendingScreen`). */
@Composable
fun AgencyPendingScreen(status: AgencyApplicationStatus, onClose: () -> Unit, onHelp: () -> Unit, modifier: Modifier = Modifier) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    Column(modifier.fillMaxSize().background(c.paper).statusBarsPadding().navigationBarsPadding()) {
        TopAppBar("", onBack = onClose, navIcon = "close", navLabel = stringResource(id.sigapri.designsystem.R.string.sigap_close))
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = SigapDimens.space4, end = SigapDimens.space4, bottom = SigapDimens.space6),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space5),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space3)) {
                IconBadge("hourglass_top", size = SigapLayout.badge64, iconSize = SigapLayout.badgeIcon32)
                Text(stringResource(R.string.agency_pending_title), Modifier.semantics { heading() }, style = t.headlineL, color = c.ink1)
                Text(stringResource(R.string.agency_pending_body), style = t.bodyM, color = c.ink2)
            }
            Column(
                Modifier.fillMaxWidth().background(c.white, SigapShapes.lg).border(SigapLayout.hairline, c.line, SigapShapes.lg).padding(SigapDimens.space4),
                verticalArrangement = Arrangement.spacedBy(SigapDimens.space3),
            ) {
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(SigapLayout.gap6),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    OfficialBadge(status.agency, size = OfficialBadgeSize.Sm)
                    Text(stringResource(R.string.agency_pending_waiting), style = t.bodyS, color = c.ink3)
                }
                SettingsDivider()
                AuditItem(stringResource(R.string.agency_pending_you, SUBMITTED.format(status.submittedAt)), stringResource(R.string.agency_pending_sent), kind = AuditKind.Update)
                val eta = runCatching { ETA.format(LocalDate.parse(status.etaDate)) }.getOrDefault(status.etaDate)
                AuditItem(stringResource(R.string.agency_pending_admin, eta), stringResource(R.string.agency_pending_review), kind = AuditKind.Status, last = true)
            }
            DocNote(stringResource(R.string.agency_pending_note))
            Button(stringResource(R.string.help_title), onClick = onHelp, variant = ButtonVariant.Secondary, icon = "menu_book")
        }
    }
}
