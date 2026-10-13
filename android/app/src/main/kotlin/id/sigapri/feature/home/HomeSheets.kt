package id.sigapri.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.ContactChannel
import id.sigapri.core.model.Incident
import id.sigapri.core.model.SafetyContact
import id.sigapri.core.model.StillHappeningAnswer
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonSize
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.component.forms.Switch
import id.sigapri.designsystem.component.forms.TextArea
import id.sigapri.designsystem.component.incident.CategoryGlyph
import id.sigapri.designsystem.component.incident.StatusChip
import id.sigapri.designsystem.component.navigation.ModalBottomSheetHost
import id.sigapri.designsystem.component.report.EmergencyCallout
import id.sigapri.designsystem.component.screen.InfoNote
import id.sigapri.designsystem.component.screen.InfoNoteTone
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.ui.incidentCategoryLabel
import id.sigapri.ui.key
import java.time.Instant
import id.sigapri.designsystem.R as DsR

/**
 * Sheet "Masih terjadi?" (still-happening.jsx) untuk kejadian berstatus Mereda di dekat pengguna, atau — [asReporter] —
 * pengingat 3 jam untuk pelapor (Keputusan tambahan #22). Jawaban dikirim tanpa nama; "Tidak tahu" dan tutup tidak
 * mengirim apa pun.
 */
@Composable
fun BoxScope.StillHappeningSheet(
    incident: Incident,
    distanceM: Double?,
    now: Instant,
    asReporter: Boolean = false,
    onAnswer: (StillHappeningAnswer?) -> Unit,
) {
    val title = stringResource(R.string.still_title)
    val sep = stringResource(DsR.string.sigap_meta_separator)
    ModalBottomSheetHost(title = title, onDismiss = { onAnswer(null) }) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = SigapDimens.space6, end = SigapDimens.space6, top = SigapLayout.gap6, bottom = SigapDimens.space5),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space4),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SigapDimens.space3)) {
                CategoryGlyph(incident.canonicalCategory.key, status = incident.status.key, size = SigapLayout.stillGlyph)
                Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space1 / 2)) {
                    Text(incidentCategoryLabel(incident) + sep + incident.street, style = SigapTheme.typography.titleS, color = SigapTheme.colors.ink1)
                    val sub = listOfNotNull(incident.areaLong?.substringBefore(", Jakarta") ?: incident.areaShort, distanceM?.let { stringResource(R.string.from_you, SigapFormat.distance(it)) })
                    Text(sub.joinToString(sep), style = SigapTheme.typography.bodyS, color = SigapTheme.colors.ink3)
                }
            }
            StatusChip(status = incident.status.key, meta = stringResource(R.string.still_updated, SigapFormat.ageShort(incident.statusChangedAt, now)))
            Column(verticalArrangement = Arrangement.spacedBy(SigapLayout.gap6)) {
                Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.headlineL, color = SigapTheme.colors.ink1)
                Text(stringResource(if (asReporter) R.string.still_body_reporter else R.string.still_body), style = SigapTheme.typography.bodyM, color = SigapTheme.colors.ink2)
            }
            Column(verticalArrangement = Arrangement.spacedBy(SigapLayout.gap10)) {
                Button(stringResource(R.string.still_yes), onClick = { onAnswer(StillHappeningAnswer.YES) }, size = ButtonSize.Lg, fullWidth = true)
                Button(stringResource(R.string.still_no), onClick = { onAnswer(StillHappeningAnswer.NO) }, size = ButtonSize.Lg, variant = ButtonVariant.Secondary, fullWidth = true)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Button(stringResource(R.string.still_unknown), onClick = { onAnswer(null) }, variant = ButtonVariant.Text)
                }
            }
            Text(
                stringResource(if (asReporter) R.string.still_footer_reporter else R.string.still_footer),
                Modifier.fillMaxWidth(),
                style = SigapTheme.typography.bodyS,
                color = SigapTheme.colors.ink3,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Sheet "Kabari orang terdekat" (safety.jsx): "Saya aman" dikirim lewat aplikasi pesan milik pengguna (share intent),
 * bukan lewat server SIGAP (CLAUDE.md » Aturan produk). [onSend] menerima jumlah kontak terpilih dan isi pesan.
 */
@Composable
fun BoxScope.SafetySheet(
    incident: Incident?,
    distanceM: Double?,
    contacts: List<SafetyContact>,
    onDismiss: () -> Unit,
    onSend: (count: Int, message: String) -> Unit,
    onCall: () -> Unit,
) {
    val title = stringResource(R.string.safety_title)
    var picked by rememberSaveable(contacts) { mutableStateOf(contacts.filter { it.selected }.map { it.name }.toSet()) }
    val defaultMessage = stringResource(R.string.safety_message_default)
    var message by rememberSaveable { mutableStateOf(defaultMessage) }
    ModalBottomSheetHost(title = title, onDismiss = onDismiss) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = SigapDimens.space5, end = SigapDimens.space5, top = SigapDimens.space1, bottom = SigapDimens.space3),
            verticalArrangement = Arrangement.spacedBy(SigapLayout.notePadding),
        ) {
            if (incident != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SigapDimens.space3)) {
                    CategoryGlyph(incident.canonicalCategory.key, status = incident.status.key, size = SigapDimens.space10)
                    Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space1 / 2)) {
                        val dist = distanceM?.let(SigapFormat::distance)
                        Text(
                            if (dist != null) stringResource(R.string.safety_incident, incidentCategoryLabel(incident), incident.street, dist)
                            else incidentCategoryLabel(incident) + stringResource(DsR.string.sigap_meta_separator) + incident.street,
                            style = SigapTheme.typography.titleS,
                            color = SigapTheme.colors.ink1,
                        )
                        Text(stringResource(R.string.safety_incident_sub), style = SigapTheme.typography.bodyS, color = SigapTheme.colors.ink3)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space1)) {
                Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.headlineL, color = SigapTheme.colors.ink1)
                Text(stringResource(R.string.safety_body), style = SigapTheme.typography.bodyM, color = SigapTheme.colors.ink2)
            }
            if (contacts.isNotEmpty()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(SigapShapes.lg)
                        .background(SigapTheme.colors.white)
                        .border(SigapLayout.hairline, SigapTheme.colors.line, SigapShapes.lg)
                        .padding(horizontal = SigapDimens.space4),
                ) {
                    contacts.forEachIndexed { i, c ->
                        if (i > 0) Box(Modifier.fillMaxWidth().height(SigapLayout.hairline).background(SigapTheme.colors.line))
                        val channel = stringResource(if (c.channel == ContactChannel.WHATSAPP) R.string.safety_channel_whatsapp else R.string.safety_channel_sms)
                        Switch(
                            checked = c.name in picked,
                            onCheckedChange = { on -> picked = if (on) picked + c.name else picked - c.name },
                            label = c.name,
                            description = if (c.emergency) stringResource(R.string.safety_contact_emergency, channel) else channel,
                        )
                    }
                }
            }
            TextArea(
                value = message,
                onValueChange = { message = it },
                label = stringResource(R.string.safety_message_label),
                rows = 3,
                maxLength = 200,
                helper = stringResource(R.string.safety_message_helper),
            )
            Button(
                if (picked.isNotEmpty()) stringResource(R.string.safety_send, picked.size) else stringResource(R.string.safety_pick_first),
                onClick = { onSend(picked.size, message) },
                size = ButtonSize.Lg,
                fullWidth = true,
                icon = "check_circle",
                enabled = picked.isNotEmpty(),
                // Copy design terlalu panjang untuk 2 baris pada skala font 200% (docs/visual-diff.md V40).
                maxLines = 3,
            )
            InfoNote("info", stringResource(R.string.safety_not_officers), tone = InfoNoteTone.Paper2, textColor = SigapTheme.colors.ink1)
            EmergencyCallout(onCall = onCall)
        }
    }
}
