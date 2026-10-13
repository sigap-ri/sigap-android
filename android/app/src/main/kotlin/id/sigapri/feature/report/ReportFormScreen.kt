@file:OptIn(ExperimentalLayoutApi::class)

package id.sigapri.feature.report

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import coil3.compose.AsyncImage
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.Category
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.OtherSubtype
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonSize
import id.sigapri.designsystem.component.feedback.OfflineBanner
import id.sigapri.designsystem.component.forms.Switch
import id.sigapri.designsystem.component.forms.TextArea
import id.sigapri.designsystem.component.incident.CategoryChip
import id.sigapri.designsystem.component.incident.MediaTile
import id.sigapri.designsystem.component.navigation.TopAppBar
import id.sigapri.designsystem.component.report.EmergencyCallout
import id.sigapri.designsystem.component.report.MediaAddTile
import id.sigapri.designsystem.component.screen.InfoNote
import id.sigapri.designsystem.component.screen.LocationPicker
import id.sigapri.designsystem.component.screen.LocationPickerMode
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.ui.key
import java.io.File
import java.util.Locale

/** Aksi form Lapor. */
class ReportFormActions(
    val onClose: () -> Unit = {},
    val onCategory: (Category) -> Unit = {},
    val onSubtype: (OtherSubtype) -> Unit = {},
    val onText: (String) -> Unit = {},
    val onRecenter: () -> Unit = {},
    val onAddPhoto: () -> Unit = {},
    val onAnonymous: (Boolean) -> Unit = {},
    val onWifiOnly: (Boolean) -> Unit = {},
    val onSubmit: () -> Unit = {},
    val onCall: () -> Unit = {},
)

/** Urutan chip kategori (report-form.jsx). */
private val FORM_CATEGORIES = listOf(Category.FLOOD, Category.FIRE, Category.ROAD, Category.LANDSLIDE, Category.OTHER)

/**
 * Form Lapor (ui_kits/android/report-form.jsx). [picker] menggambar peta pemilih lokasi beserta pin — aplikasi memakai
 * MapLibre, screenshot test memakai peta statis. Tombol "Kirim Laporan" dan "Darurat jiwa? Hubungi 112" selalu terlihat.
 */
@Composable
fun ReportFormScreen(
    state: ReportFormUiState,
    actions: ReportFormActions,
    modifier: Modifier = Modifier,
    picker: @Composable (ReportFormUiState) -> Unit = { DefaultPicker(it, actions) },
) {
    val c = SigapTheme.colors
    Box(modifier.fillMaxSize().background(c.paper)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            TopAppBar(
                stringResource(R.string.form_title),
                onBack = actions.onClose,
                navIcon = "close",
                navLabel = stringResource(id.sigapri.designsystem.R.string.sigap_close),
            )
            if (!state.online) {
                OfflineBanner(
                    lastSync = state.lastSync?.let(SigapFormat::clock) ?: "–",
                    detail = stringResource(R.string.form_offline_detail),
                )
            }
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space2, bottom = SigapDimens.space6),
                verticalArrangement = Arrangement.spacedBy(SigapDimens.space6),
            ) {
                CategorySection(state, actions)
                FormSection(stringResource(R.string.form_section_location)) {
                    picker(state)
                    LocationText(state)
                }
                FormSection(stringResource(R.string.form_section_story)) {
                    TextArea(
                        value = state.draft.text,
                        onValueChange = actions.onText,
                        placeholder = stringResource(R.string.form_story_placeholder),
                        helper = stringResource(R.string.form_story_helper),
                        maxLength = ReportFormViewModel.MAX_TEXT,
                        rows = 4,
                    )
                }
                PhotoSection(state, actions)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(c.white, SigapShapes.lg)
                        .border(SigapLayout.hairline, c.line, SigapShapes.lg)
                        .padding(horizontal = SigapDimens.space4),
                ) {
                    Switch(
                        checked = state.anonymous,
                        onCheckedChange = actions.onAnonymous,
                        label = stringResource(R.string.form_anon_label),
                        description = stringResource(R.string.form_anon_desc),
                    )
                }
            }
            val line = c.line
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(c.white)
                    .drawBehind { drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), SigapLayout.hairline.toPx()) }
                    .padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapDimens.space3, bottom = SigapDimens.space1),
                verticalArrangement = Arrangement.spacedBy(SigapLayout.gap2),
            ) {
                Button(
                    stringResource(R.string.form_submit),
                    onClick = actions.onSubmit,
                    size = ButtonSize.Lg,
                    icon = "send",
                    fullWidth = true,
                    enabled = state.canSubmit,
                )
                EmergencyCallout(onCall = actions.onCall)
            }
        }
    }
}

/** Judul bagian form (`title-s`) + petunjuk kanan (`body-s` ink-3), jarak 10 (report-form.jsx `FormSection`). */
@Composable
private fun FormSection(title: String, hint: String? = null, content: @Composable () -> Unit) {
    val c = SigapTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(SigapLayout.gap10)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2), verticalAlignment = Alignment.Bottom) {
            Text(title, Modifier.weight(1f).semantics { heading() }, style = SigapTheme.typography.titleS, color = c.ink1)
            if (hint != null) Text(hint, style = SigapTheme.typography.bodyS, color = c.ink3)
        }
        content()
    }
}

@Composable
private fun CategorySection(state: ReportFormUiState, actions: ReportFormActions) {
    FormSection(stringResource(R.string.form_section_category)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
            FORM_CATEGORIES.forEach { cat ->
                CategoryChip(selected = state.draft.category == cat, onClick = { actions.onCategory(cat) }, category = cat.key)
            }
        }
        if (state.draft.category == Category.OTHER) {
            Column(verticalArrangement = Arrangement.spacedBy(SigapLayout.gap2)) {
                Text(stringResource(R.string.form_subtype_prompt), style = SigapTheme.typography.labelM, color = SigapTheme.colors.ink2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
                    OtherSubtype.entries.forEach { s ->
                        CategoryChip(
                            selected = state.draft.subtype == s,
                            onClick = { actions.onSubtype(s) },
                            label = stringResource(s.key.labelRes),
                            icon = "label",
                        )
                    }
                }
            }
        }
    }
}

/** Pemilih lokasi default (peta statis) — aplikasi mengganti dengan peta MapLibre di [ReportFormRoute]. */
@Composable
private fun DefaultPicker(state: ReportFormUiState, actions: ReportFormActions) {
    LocationPicker(
        category = state.draft.category.key,
        mode = state.mode,
        pinOffset = DpOffset.Zero,
        onPinMoved = {},
        onRecenter = actions.onRecenter,
        accuracyM = state.user?.accuracyM,
    )
}

/** "-6,1912, 106,7879" (data-2.js `coords`): 4 desimal, desimal koma. */
fun coordsText(p: GeoPoint): String = String.format(Locale.forLanguageTag("id-ID"), "%.4f, %.4f", p.lat, p.lng)

@Composable
private fun LocationText(state: ReportFormUiState) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    Row(horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
        Icon("location_on", size = SigapLayout.icon20, tint = c.navy800)
        Column(verticalArrangement = Arrangement.spacedBy(SigapLayout.gap2)) {
            when (state.mode) {
                LocationPickerMode.Offline -> {
                    Text(stringResource(R.string.form_gps_coords, coordsText(state.reportPoint)), style = t.labelL, color = c.ink1)
                    Text(stringResource(R.string.form_offline_location_note), style = t.bodyS, color = c.ink3)
                }
                LocationPickerMode.Gps -> {
                    Text(state.place?.street ?: coordsText(state.reportPoint), style = t.labelL, color = c.ink1)
                    state.place?.area?.let { Text(it, style = t.bodyS, color = c.ink3) }
                    Text(
                        if (state.pinShiftM > 0) stringResource(R.string.form_pin_moved, state.pinShiftM) else stringResource(R.string.form_pin_hint),
                        style = t.bodyS,
                        color = c.ink3,
                    )
                }
                LocationPickerMode.Manual -> {
                    Text(state.place?.street ?: coordsText(state.reportPoint), style = t.labelL, color = c.ink1)
                    state.place?.area?.let { Text(it, style = t.bodyS, color = c.ink3) }
                    Text(stringResource(R.string.form_manual_note), style = t.bodyS, color = c.ink3)
                }
            }
        }
    }
}

@Composable
private fun PhotoSection(state: ReportFormUiState, actions: ReportFormActions) {
    val c = SigapTheme.colors
    val photos = state.draft.photos
    FormSection(stringResource(R.string.form_section_photo), hint = stringResource(R.string.form_photo_hint, photos.size)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
            if (state.canAddPhoto) MediaAddTile(onClick = actions.onAddPhoto, size = SigapLayout.formMediaTile)
            photos.forEach { p ->
                val exists = remember(p.path) { File(p.path).exists() }
                MediaTile(
                    caption = SigapFormat.clock(p.capturedAt),
                    width = SigapLayout.formMediaTile,
                    height = SigapLayout.formMediaTile,
                    image = if (exists) {
                        { AsyncImage(model = File(p.path), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                    } else {
                        null
                    },
                )
            }
        }
        InfoNote(
            "privacy_tip",
            stringResource(R.string.form_photo_privacy),
            contentPadding = PaddingValues(horizontal = SigapDimens.space3, vertical = SigapLayout.gap10),
            textColor = c.ink1,
        )
        if (photos.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(SigapLayout.gap6)) {
                Row(horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2), verticalAlignment = Alignment.CenterVertically) {
                    Icon("sd_card", size = SigapLayout.icon16, tint = c.ink3)
                    Text(stringResource(R.string.form_photo_estimate, megabytes(state.photoBytes)), style = SigapTheme.typography.bodyS, color = c.ink3)
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(c.white, SigapShapes.md)
                        .border(SigapLayout.hairline, c.line, SigapShapes.md)
                        .padding(horizontal = SigapLayout.notePadding),
                ) {
                    Switch(
                        checked = state.wifiOnly,
                        onCheckedChange = actions.onWifiOnly,
                        label = stringResource(R.string.form_wifi_label),
                        description = stringResource(if (state.wifiOnly) R.string.form_wifi_on else R.string.form_wifi_off),
                    )
                }
            }
        }
    }
}

/** "1,1" — MB satu desimal, desimal koma (report-form.jsx `toFixed(1).replace('.', ',')`). */
private fun megabytes(bytes: Long): String =
    String.format(Locale.forLanguageTag("id-ID"), "%.1f", (bytes / 1_048_576.0).coerceAtLeast(0.1))
