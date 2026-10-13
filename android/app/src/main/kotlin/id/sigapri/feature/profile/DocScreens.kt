package id.sigapri.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import id.sigapri.R
import id.sigapri.content.HelpContent
import id.sigapri.content.PrivacyContent
import id.sigapri.content.RulesContent
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.component.incident.AILabel
import id.sigapri.designsystem.component.incident.GuidanceBar
import id.sigapri.designsystem.component.incident.MapPin
import id.sigapri.designsystem.component.incident.OfficialBadge
import id.sigapri.designsystem.component.incident.StatusChip
import id.sigapri.designsystem.component.navigation.TopAppBar
import id.sigapri.designsystem.component.screen.Accordion
import id.sigapri.designsystem.component.screen.DocNote
import id.sigapri.designsystem.component.screen.DocPoint
import id.sigapri.designsystem.component.screen.DocSection
import id.sigapri.designsystem.component.screen.FaqItem
import id.sigapri.designsystem.component.screen.SettingsDivider
import id.sigapri.designsystem.component.screen.SourceCard
import id.sigapri.designsystem.component.screen.SourceKind
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.ui.key

/**
 * Kerangka dokumen (docs.jsx `DocScreen`): app bar dengan garis saat digulir, isi padding 4/16/28 berjarak 24.
 */
@Composable
fun DocScreen(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val scroll = rememberScrollState()
    val scrolled by remember { androidx.compose.runtime.derivedStateOf { scroll.value > 0 } }
    Column(modifier.fillMaxSize().background(SigapTheme.colors.paper).statusBarsPadding().navigationBarsPadding()) {
        TopAppBar(title, onBack = onBack, divider = scrolled)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space1, bottom = SigapLayout.gap28),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space6),
            content = content,
        )
    }
}

@Composable
private fun DocIntro(title: String, body: String?, eyebrow: String? = null) {
    val c = SigapTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(if (eyebrow != null) SigapLayout.gap10 else SigapDimens.space3)) {
        if (eyebrow != null) Text(eyebrow, style = SigapTheme.typography.labelM, color = c.ink3)
        Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.headlineM, color = c.ink1)
        if (body != null) Text(body, style = SigapTheme.typography.bodyM, color = c.ink2)
    }
}

/** Kartu putih berisi baris dengan pemisah (docs.jsx / rules.jsx `padding: '4px 14px'`). */
@Composable
private fun RowsCard(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier
        .fillMaxWidth()
        .background(SigapTheme.colors.white, SigapShapes.lg)
        .border(SigapLayout.hairline, SigapTheme.colors.line, SigapShapes.lg)
        .padding(horizontal = SigapLayout.notePadding, vertical = SigapDimens.space1),
    content = content,
)

/** "Cara SIGAP RI bekerja" (docs.jsx `HelpScreen`). */
@Composable
fun HelpScreen(content: HelpContent, onBack: () -> Unit, onRules: () -> Unit, modifier: Modifier = Modifier) {
    val c = SigapTheme.colors
    DocScreen(stringResource(R.string.help_title), onBack, modifier) {
        DocIntro(stringResource(R.string.help_heading), content.intro)
        DocSection(stringResource(R.string.help_flow)) {
            Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space4)) {
                content.flow.forEach { DocPoint(it.icon, it.title, body = it.body) }
            }
        }
        DocSection(stringResource(R.string.help_statuses), sub = stringResource(R.string.help_statuses_sub)) {
            RowsCard {
                content.statuses.forEachIndexed { i, s ->
                    if (i > 0) SettingsDivider()
                    Row(Modifier.fillMaxWidth().padding(vertical = SigapLayout.notePadding), horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap14)) {
                        Box(Modifier.width(SigapDimens.touchMin), contentAlignment = Alignment.Center) {
                            MapPin(CategoryKey.Flood, status = s.key.key, count = if (s.key == id.sigapri.core.model.IncidentStatus.ACTIVE) HELP_PIN_COUNT else null, label = null)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SigapDimens.space1)) {
                            StatusChip(status = s.key.key)
                            Text(s.body, style = SigapTheme.typography.bodyM, color = c.ink2)
                        }
                    }
                }
            }
        }
        DocSection(stringResource(R.string.help_sources), sub = stringResource(R.string.help_sources_sub)) {
            Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space3)) {
                content.sources.forEach { s ->
                    when (s.kind) {
                        "official" -> SourceCard(SourceKind.Official, s.title, s.body) { OfficialBadge(stringResource(R.string.onboarding_v2_agency)) }
                        "ai" -> SourceCard(SourceKind.Ai, s.title, s.body) { AILabel() }
                        else -> SourceCard(SourceKind.Citizen, s.title, s.body) {
                            Row(horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap6), verticalAlignment = Alignment.CenterVertically) {
                                Icon("groups", size = SigapLayout.icon18, tint = c.navy800)
                                Text(stringResource(R.string.onboarding_v2_confirm), style = SigapTheme.typography.labelM, color = c.ink1)
                            }
                        }
                    }
                }
            }
        }
        DocSection(stringResource(R.string.help_guidance), sub = stringResource(R.string.help_guidance_sub)) {
            GuidanceBar(stringResource(R.string.help_guidance_example), source = stringResource(R.string.help_guidance_source))
        }
        DocSection(stringResource(R.string.help_faq)) { Accordion(content.faq.map { FaqItem(it.q, it.a) }) }
        DocNote(stringResource(R.string.help_112), icon = "call")
        Button(stringResource(R.string.help_read_rules), onClick = onRules, variant = ButtonVariant.Secondary, icon = "gavel")
    }
}

private const val HELP_PIN_COUNT = 23

/** "Aturan komunitas" (rules.jsx `RulesScreen`). */
@Composable
fun RulesScreen(content: RulesContent, onBack: () -> Unit, onPrivacy: () -> Unit, modifier: Modifier = Modifier) {
    val c = SigapTheme.colors
    DocScreen(stringResource(R.string.rules_title), onBack, modifier) {
        DocIntro(stringResource(R.string.rules_heading), content.intro)
        DocSection(stringResource(R.string.rules_useful)) {
            Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space4)) { content.dos.forEach { DocPoint(it.icon, it.title, body = it.body) } }
        }
        DocSection(stringResource(R.string.rules_forbidden), sub = stringResource(R.string.rules_forbidden_sub)) {
            RowsCard {
                content.donts.forEachIndexed { i, d ->
                    if (i > 0) SettingsDivider()
                    Row(Modifier.fillMaxWidth().padding(vertical = SigapLayout.notePadding), horizontalArrangement = Arrangement.spacedBy(SigapDimens.space3)) {
                        Icon("do_not_disturb_on", size = SigapLayout.icon20, tint = c.error)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SigapLayout.gap2)) {
                            Text(d.title, style = SigapTheme.typography.titleS, color = c.ink1)
                            Text(d.body, style = SigapTheme.typography.bodyM, color = c.ink2)
                        }
                    }
                }
            }
        }
        DocSection(stringResource(R.string.rules_enforcement)) {
            Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space4)) { content.enforcement.forEach { DocPoint(it.icon, it.title, body = it.body) } }
        }
        DocNote(stringResource(R.string.rules_honest), icon = "balance")
        Button(stringResource(R.string.rules_read_privacy), onClick = onPrivacy, variant = ButtonVariant.Secondary, icon = "policy")
    }
}

/** "Kebijakan privasi" (rules.jsx `PrivacyScreen`). Hak pengguna dikirim lewat email ke alamat di naskah. */
@Composable
fun PrivacyPolicyScreen(content: PrivacyContent, onBack: () -> Unit, onHelp: () -> Unit, onRight: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = SigapTheme.colors
    DocScreen(stringResource(R.string.privacy_policy_title), onBack, modifier) {
        DocIntro(stringResource(R.string.privacy_policy_heading), null, eyebrow = content.updated)
        Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space4)) { content.summary.forEach { DocPoint(it.icon, it.title, body = it.body) } }
        DocSection(stringResource(R.string.privacy_collected), sub = stringResource(R.string.privacy_collected_sub)) {
            RowsCard {
                content.collected.forEachIndexed { i, item ->
                    if (i > 0) SettingsDivider()
                    Column(Modifier.fillMaxWidth().padding(vertical = SigapLayout.notePadding), verticalArrangement = Arrangement.spacedBy(SigapDimens.space1)) {
                        Text(item.title, style = SigapTheme.typography.titleS, color = c.ink1)
                        Text(item.why, style = SigapTheme.typography.bodyM, color = c.ink2)
                        Row(horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap6)) {
                            Icon("visibility", size = SigapLayout.icon16, tint = c.ink3)
                            Text(item.shown, Modifier.weight(1f), style = SigapTheme.typography.bodyS, color = c.ink3)
                        }
                    }
                }
            }
        }
        DocSection(stringResource(R.string.privacy_retention)) {
            RowsCard {
                content.retention.forEachIndexed { i, r ->
                    if (i > 0) SettingsDivider()
                    Row(Modifier.fillMaxWidth().padding(vertical = SigapLayout.notePadding), horizontalArrangement = Arrangement.spacedBy(SigapDimens.space3)) {
                        Text(r.label, Modifier.weight(1f), style = SigapTheme.typography.bodyM, color = c.ink1)
                        Text(r.value, Modifier.widthIn(max = SigapLayout.privacyValueMax), style = SigapTheme.typography.labelL, color = c.ink2, textAlign = TextAlign.End)
                    }
                }
            }
        }
        DocSection(stringResource(R.string.privacy_rights)) {
            RowsCard {
                content.rights.forEachIndexed { i, r ->
                    if (i > 0) SettingsDivider()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = SigapLayout.searchRecentRow)
                            .clickable(role = Role.Button) { onRight(r.label) }
                            .padding(vertical = SigapLayout.gap10),
                        horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap14),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(r.icon, size = SigapLayout.icon20, tint = c.navy800)
                        Text(r.label, Modifier.weight(1f), style = SigapTheme.typography.bodyL, color = c.ink1)
                        Icon("chevron_right", size = SigapLayout.icon20, tint = c.ink3)
                    }
                }
            }
        }
        DocNote(content.note, icon = "gavel")
        Button(stringResource(R.string.help_title), onClick = onHelp, variant = ButtonVariant.Secondary, icon = "menu_book")
    }
}
