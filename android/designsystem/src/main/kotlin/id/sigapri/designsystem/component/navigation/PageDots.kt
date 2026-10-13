package id.sigapri.designsystem.component.navigation

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapMotion
import id.sigapri.designsystem.theme.SigapTheme

/** Indikator halaman onboarding (components/navigation/PageDots.jsx): titik 8 dp, aktif memanjang 24 dp. */
@Composable
fun PageDots(modifier: Modifier = Modifier, count: Int = 3, index: Int = 0) {
    val description = stringResource(R.string.sigap_page_dots, index + 1, count)
    Row(
        modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { i ->
            val width by animateDpAsState(if (i == index) 24.dp else 8.dp, SigapMotion.standard(SigapMotion.durMedium), label = "dot")
            Box(
                Modifier
                    .width(width)
                    .height(8.dp)
                    .background(if (i == index) SigapTheme.colors.navy800 else SigapTheme.colors.lineStrong, RoundedCornerShape(4.dp)),
            )
        }
    }
}

@SigapPreviews
@Composable
private fun PageDotsPreview() = SigapPreviewSurface { PageDots(Modifier.padding(16.dp), index = 1) }
