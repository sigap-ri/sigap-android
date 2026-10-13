package id.sigapri.designsystem.preview

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import id.sigapri.designsystem.theme.SigapTheme

/** Multipreview wajib setiap komponen (CLAUDE.md » Cara kerja): terang, gelap, dan skala font 1.3. Frame 360 dp. */
@Preview(name = "Terang", widthDp = 360, showBackground = true)
@Preview(
    name = "Gelap",
    widthDp = 360,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Preview(name = "Font 1,3", widthDp = 360, showBackground = true, fontScale = 1.3f)
annotation class SigapPreviews

/** Pembungkus preview: tema SIGAP mengikuti mode malam preview + latar `surface-app`. */
@Composable
fun SigapPreviewSurface(content: @Composable () -> Unit) {
    SigapTheme {
        Box(Modifier.background(SigapTheme.colors.surfaceApp)) { content() }
    }
}
