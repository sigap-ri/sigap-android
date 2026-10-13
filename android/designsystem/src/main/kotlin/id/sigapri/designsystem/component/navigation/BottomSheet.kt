package id.sigapri.designsystem.component.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapElevation
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.designsystem.theme.sigapShadow

/**
 * Bottom sheet (components/navigation/BottomSheet.jsx): sudut atas 28, bayangan `elev-sheet`, pegangan 32×4 dalam
 * zona 22 dp. Standar (daftar kejadian di atas peta) atau modal (mis. "Masih terjadi?").
 * Sheet modal digambar DI DALAM tata letak layar (scrim + sheet), bukan jendela terpisah, seperti prototipe;
 * tombol kembali dan ketukan scrim memanggil [onDismiss]. Letakkan [ModalBottomSheetHost] di atas konten layar.
 */
@Composable
fun BottomSheet(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .sigapShadow(SigapElevation.Sheet, SigapShapes.sheetTop)
            .clip(SigapShapes.sheetTop)
            .background(SigapTheme.colors.white),
    ) {
        Box(Modifier.fillMaxWidth().height(22.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(width = 32.dp, height = 4.dp).background(SigapTheme.colors.lineStrong, RoundedCornerShape(2.dp)))
        }
        content()
    }
}

/** Sheet modal: scrim `--scrim` (ketuk = tutup) + sheet di bawah. Harus berada di Box layar penuh. */
@Composable
fun BoxScope.ModalBottomSheetHost(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val close = stringResource(R.string.sigap_close)
    Box(
        Modifier
            .matchParentSize()
            .background(SigapTheme.colors.scrim)
            .semantics { contentDescription = close }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
    )
    BottomSheet(
        modifier
            .align(Alignment.BottomCenter)
            .semantics { paneTitle = title },
        content = content,
    )
}

@SigapPreviews
@Composable
private fun BottomSheetPreview() = SigapPreviewSurface {
    Box(Modifier.fillMaxSize().height(240.dp)) {
        ModalBottomSheetHost(title = "Masih terjadi?", onDismiss = {}) {
            Text(
                "Banjir di Jl. Bidara Raya masih terjadi?",
                Modifier.padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
                style = SigapTheme.typography.headlineL,
                color = SigapTheme.colors.ink1,
            )
        }
    }
}
