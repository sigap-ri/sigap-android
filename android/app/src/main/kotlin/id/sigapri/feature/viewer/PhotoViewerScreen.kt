package id.sigapri.feature.viewer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.AbuseReason
import id.sigapri.core.model.Incident
import id.sigapri.core.model.MediaItem
import id.sigapri.designsystem.R as DsR
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.IconButton
import id.sigapri.designsystem.component.feedback.Snackbar
import id.sigapri.designsystem.component.incident.LocalRevealSensitiveMedia
import id.sigapri.designsystem.component.incident.stripes
import id.sigapri.designsystem.component.screen.ReasonSheet
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.theme.SigapComponentColors
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.platform.remotePhoto
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

data class ViewerUiState(val incident: Incident? = null, val media: List<MediaItem> = emptyList())

@Composable
fun PhotoViewerRoute(onClose: () -> Unit, vm: PhotoViewerViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    var message by remember { mutableStateOf<String?>(null) }
    PhotoViewerScreen(
        state = state,
        startIndex = vm.startIndex,
        onClose = onClose,
        onFlag = { id, reason, note ->
            vm.flag(id, reason, note) { ok -> message = resources.getString(if (ok) R.string.sheet_abuse_done else R.string.action_failed) }
        },
        message = message,
    )
}

/**
 * Penampil foto (capture.jsx `PhotoViewer`): konten sensitif tetap tertutup sampai pengguna memilih menampilkannya.
 * Prod menampilkan foto dari server (V44, [remotePhoto]); mock memakai placeholder bergaris prototipe. "Simpan ke
 * galeri" tetap nonaktif (api-gaps G30).
 */
@Composable
fun PhotoViewerScreen(
    state: ViewerUiState,
    startIndex: Int,
    onClose: () -> Unit,
    onFlag: (photoId: String, AbuseReason, String?) -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
) {
    val fg = SigapComponentColors.CameraForeground
    var index by rememberSaveable { mutableIntStateOf(startIndex) }
    var revealed by rememberSaveable { mutableStateOf(setOf<Int>()) }
    var flagOpen by rememberSaveable { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(message) { if (message != null) { toast = message; delay(TOAST); toast = null } }
    val items = state.media
    val sep = stringResource(DsR.string.sigap_meta_separator)
    Box(modifier.fillMaxSize().background(SigapComponentColors.CameraBackground)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.padding(horizontal = SigapDimens.space1, vertical = SigapDimens.space2), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SigapDimens.space1)) {
                IconButton("arrow_back", stringResource(DsR.string.sigap_back), onClose, color = fg)
                Text(
                    if (items.isEmpty()) "" else stringResource(R.string.viewer_position, index + 1, items.size),
                    Modifier.weight(1f),
                    style = SigapTheme.typography.titleS,
                    color = fg,
                )
                IconButton("flag", stringResource(R.string.viewer_flag), { flagOpen = true }, color = fg, enabled = items.isNotEmpty())
                IconButton("download", stringResource(R.string.viewer_save), {}, color = fg, enabled = false)
            }
            val item = items.getOrNull(index)
            val hidden = item?.sensitive == true && index !in revealed && !LocalRevealSensitiveMedia.current
            val photo = item?.let { remotePhoto(it.id, ContentScale.Fit) }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Canvas(Modifier.matchParentSize()) {
                    if (hidden) stripes(SigapComponentColors.SensitiveStripeA, SigapComponentColors.SensitiveStripeB, SigapLayout.viewerStripeSensitive)
                    else if (photo == null) stripes(SigapComponentColors.ViewerStripeA, SigapComponentColors.ViewerStripeB, SigapLayout.viewerStripe)
                }
                if (hidden) {
                    Column(
                        Modifier.padding(SigapDimens.space8),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(SigapDimens.space3),
                    ) {
                        Icon("visibility_off", size = SigapLayout.viewerSensitiveIcon, tint = fg)
                        Text(stringResource(R.string.viewer_sensitive_title), style = SigapTheme.typography.titleM, color = fg)
                        Text(stringResource(R.string.viewer_sensitive_body), style = SigapTheme.typography.bodyM, color = fg.copy(alpha = 0.78f), textAlign = TextAlign.Center)
                        Button(stringResource(R.string.viewer_reveal), onClick = { revealed = revealed + index })
                    }
                } else if (photo != null) {
                    photo()
                } else if (item != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
                        Icon("image", size = SigapLayout.viewerPlaceholderIcon, tint = SigapComponentColors.CameraMuted)
                        Text(stringResource(R.string.viewer_photo), style = SigapTheme.typography.bodyS, color = SigapComponentColors.CameraMuted)
                    }
                }
                if (index > 0) {
                    IconButton("chevron_left", stringResource(R.string.viewer_prev), { index-- }, color = fg, modifier = Modifier.align(Alignment.CenterStart).padding(start = SigapDimens.space1))
                }
                if (index < items.lastIndex) {
                    IconButton("chevron_right", stringResource(R.string.viewer_next), { index++ }, color = fg, modifier = Modifier.align(Alignment.CenterEnd).padding(end = SigapDimens.space1))
                }
            }
            Column(
                Modifier.padding(start = SigapDimens.space4, end = SigapDimens.space4, top = SigapLayout.notePadding, bottom = SigapDimens.space4),
                verticalArrangement = Arrangement.spacedBy(SigapLayout.gap10),
            ) {
                item?.let { m ->
                    val time = m.capturedAt?.let(SigapFormat::clock)
                    val name = m.reporterName
                    val caption = if (name != null && time != null) stringResource(R.string.viewer_caption, name, time) else listOfNotNull(name, time).joinToString(sep)
                    if (caption.isNotEmpty()) Text(caption, style = SigapTheme.typography.bodyM, color = fg)
                }
                state.incident?.let { i -> Text(i.title + sep + i.areaShort, style = SigapTheme.typography.bodyS, color = fg.copy(alpha = 0.66f)) }
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = SigapDimens.space1 / 2), horizontalArrangement = Arrangement.spacedBy(SigapLayout.gap6)) {
                    items.forEachIndexed { n, m ->
                        val label = stringResource(R.string.viewer_item, n + 1)
                        Box(
                            Modifier
                                .size(SigapLayout.viewerThumb)
                                .clip(SigapShapes.sm)
                                .border(SigapLayout.viewerThumbBorder, if (n == index) fg else Color.Transparent, SigapShapes.sm)
                                .clickable(role = Role.Button) { index = n }
                                .semantics { contentDescription = label },
                            contentAlignment = Alignment.Center,
                        ) {
                            // Gambar kecil foto sensitif tetap tertutup pola garis (tidak pernah dipratinjau).
                            val thumb = if (m.sensitive) null else remotePhoto(m.id)
                            Canvas(Modifier.matchParentSize()) {
                                if (m.sensitive) stripes(SigapComponentColors.SensitiveStripeA, SigapComponentColors.SensitiveStripeB, SigapLayout.viewerThumbStripeSensitive)
                                else stripes(SigapComponentColors.ViewerStripeA, SigapComponentColors.ViewerStripeB, SigapLayout.viewerThumbStripe)
                            }
                            if (thumb != null) thumb() else Icon(if (m.sensitive) "visibility_off" else "image", size = SigapLayout.icon18, tint = fg.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
        toast?.let {
            Snackbar(it, Modifier.align(Alignment.BottomCenter).zIndex(12f).navigationBarsPadding().padding(start = SigapDimens.space3, end = SigapDimens.space3, bottom = SigapLayout.snackbarAboveNav))
        }
        if (flagOpen) {
            val target = items.getOrNull(index)
            ReasonSheet(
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
                onCancel = { flagOpen = false },
                onConfirm = { i, note ->
                    flagOpen = false
                    target?.let { onFlag(it.id, listOf(AbuseReason.MISLEADING, AbuseReason.SPAM, AbuseReason.VICTIM_FACE_OR_CHILD, AbuseReason.ABUSIVE)[i], note.ifBlank { null }) }
                },
            )
        }
    }
}

private val TOAST = 3_500.milliseconds
