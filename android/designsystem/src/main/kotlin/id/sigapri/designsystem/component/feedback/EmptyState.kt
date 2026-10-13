package id.sigapri.designsystem.component.feedback

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.LocalReduceMotion
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

enum class EmptyStateVariant { Empty, Error }
enum class EmptyStateLayout { Center, Inline }

/**
 * Pesan kosong/error (components/feedback/EmptyState.jsx). Selalu sebutkan apa yang terjadi dan apa yang masih bisa
 * dilakukan pengguna. Kosong tidak pernah berarti "aman".
 */
@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    variant: EmptyStateVariant = EmptyStateVariant.Empty,
    layout: EmptyStateLayout = EmptyStateLayout.Center,
    icon: String? = null,
    body: String? = null,
    primaryLabel: String? = null,
    onPrimary: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    val err = variant == EmptyStateVariant.Error
    val glyph = icon ?: if (err) "cloud_alert" else "check_circle"
    val iconTint = if (err) c.error else c.ink2
    if (layout == EmptyStateLayout.Inline) {
        Row(
            modifier.fillMaxWidth().background(if (err) c.errorSoft else c.paper2, SigapShapes.md).padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(glyph, size = 20.dp, tint = iconTint)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = t.titleS, color = c.ink1)
                if (body != null) Text(body, style = t.bodyS, color = c.ink2)
            }
        }
        return
    }
    Column(
        modifier
            .fillMaxWidth()
            .then(if (err) Modifier.semantics { liveRegion = LiveRegionMode.Assertive } else Modifier)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.padding(bottom = 4.dp).size(64.dp).background(if (err) c.errorSoft else c.paper2, SigapShapes.full),
            contentAlignment = Alignment.Center,
        ) { Icon(glyph, size = 30.dp, tint = iconTint) }
        Text(title, Modifier.semantics { heading() }, style = t.titleL, color = c.ink1, textAlign = TextAlign.Center)
        if (body != null) Text(body, style = t.bodyM, color = c.ink2, textAlign = TextAlign.Center)
        if (primaryLabel != null || secondaryLabel != null) {
            Column(
                Modifier.padding(top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (primaryLabel != null) Button(primaryLabel, onClick = { onPrimary?.invoke() }, icon = if (err) "refresh" else null)
                if (secondaryLabel != null) Button(secondaryLabel, onClick = { onSecondary?.invoke() }, variant = ButtonVariant.Text)
            }
        }
    }
}

/**
 * Placeholder memuat (components/feedback/Skeleton.jsx): `paper-3`, denyut opasitas 1 → 0,45 → 1 selama 1400 ms.
 * Animasi dimatikan bila pengguna mengaktifkan pengurangan gerak (layanan aksesibilitas aktif). Dekoratif.
 */
@Composable
fun Skeleton(
    modifier: Modifier = Modifier,
    width: Dp? = null,
    height: Dp = 16.dp,
    radius: Dp = 8.dp,
    circle: Boolean = false,
) {
    val reduceMotion = LocalReduceMotion.current ?: rememberReduceMotion()
    val alpha = if (reduceMotion) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "skeleton")
        val a by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                keyframes {
                    durationMillis = 1400
                    1f at 0
                    0.45f at 700
                    1f at 1400
                },
                RepeatMode.Restart,
            ),
            label = "skeletonAlpha",
        )
        a
    }
    val shape = if (circle) SigapShapes.full else RoundedCornerShape(radius)
    Box(
        modifier
            .then(if (circle) Modifier.size(height) else if (width != null) Modifier.width(width).height(height) else Modifier.fillMaxWidth().height(height))
            .alpha(alpha)
            .background(SigapTheme.colors.paper3, shape)
            .clearAndSetSemantics { },
    )
}

/** Pengurangan gerak: mengikuti skala animator sistem (0 = animasi dimatikan pengguna). */
@Composable
private fun rememberReduceMotion(): Boolean {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scale = android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    return scale == 0f
}

@SigapPreviews
@Composable
private fun EmptyStatePreview() = SigapPreviewSurface {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        EmptyState(
            title = "Tidak ada kejadian di sekitarmu",
            body = "Dalam 2 km dari Kampung Melayu belum ada laporan aktif.",
            secondaryLabel = "Lihat Riwayat",
        )
        EmptyState(variant = EmptyStateVariant.Error, title = "Gagal memuat kejadian", primaryLabel = "Coba lagi")
        EmptyState(layout = EmptyStateLayout.Inline, icon = "account_balance", title = "Belum ada informasi resmi")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Skeleton(circle = true, height = 40.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Skeleton(height = 14.dp)
                Skeleton(width = 120.dp, height = 12.dp)
            }
        }
    }
}
