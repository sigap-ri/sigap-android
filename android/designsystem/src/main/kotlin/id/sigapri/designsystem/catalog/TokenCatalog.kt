package id.sigapri.designsystem.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapElevation
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.designsystem.theme.generated.SigapTokenTable
import id.sigapri.designsystem.theme.sigapShadow

private val LogoOnlyTokens = setOf(
    "--amber-on-dark", "--amber-on-light", "--logo-pin", "--logo-amber", "--logo-tile", "--logo-tile-ink",
)

/** Katalog token (Tahap 1): warna, tipografi, spacing, radius, elevasi, ikon. Dipakai di preview & screenshot test. */
@Composable
fun TokenCatalog(modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(SigapTheme.colors.surfaceApp)
            .verticalScroll(rememberScrollState())
            .padding(SigapDimens.screenMargin),
        verticalArrangement = Arrangement.spacedBy(SigapDimens.space6),
    ) {
        CatalogColors()
        CatalogTypography()
        CatalogSpacing()
        CatalogRadius()
        CatalogElevation()
        CatalogIcons()
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = SigapTheme.typography.titleM, color = SigapTheme.colors.textPrimary)
}

@Composable
fun CatalogColors(modifier: Modifier = Modifier) {
    val table = if (SigapTheme.isDark) SigapTokenTable.colorsDark else SigapTokenTable.colorsLight
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
        SectionTitle("Warna (${if (SigapTheme.isDark) "gelap" else "terang"})")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(SigapDimens.space2),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space2),
        ) {
            table.filterKeys { it !in LogoOnlyTokens }.forEach { (name, color) -> Swatch(name, color) }
        }
    }
}

@Composable
private fun Swatch(name: String, color: Color) {
    Column(Modifier.width(76.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .background(color, SigapShapes.sm)
                .border(1.dp, SigapTheme.colors.line, SigapShapes.sm),
        )
        Text(name.removePrefix("--"), style = SigapTheme.typography.labelM, color = SigapTheme.colors.textPrimary)
        Text(
            "#" + Integer.toHexString(color.toArgb()).uppercase().padStart(8, '0').let { if (it.startsWith("FF")) it.drop(2) else it },
            style = SigapTheme.typography.bodyS,
            color = SigapTheme.colors.textTertiary,
        )
    }
}

@Composable
fun CatalogTypography(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
        SectionTitle("Tipografi · Plus Jakarta Sans (sp)")
        val t = SigapTheme.typography
        listOf(
            "headline-l 800 22/28" to t.headlineL, "headline-m 800 20/26" to t.headlineM,
            "title-l 800 18/24" to t.titleL, "title-m 700 16/22" to t.titleM, "title-s 700 14/20" to t.titleS,
            "body-l 400 16/24" to t.bodyL, "body-m 400 14/20" to t.bodyM, "body-s 400 12/16" to t.bodyS,
            "label-l 600 14/20" to t.labelL, "label-m 600 12/16" to t.labelM,
        ).forEach { (label, style) ->
            Column {
                Text("Banjir di Jl. Jatinegara Barat", style = style, color = SigapTheme.colors.textPrimary)
                Text(label, style = t.bodyS, color = SigapTheme.colors.textTertiary)
            }
        }
    }
}

@Composable
fun CatalogSpacing(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SigapDimens.space1)) {
        SectionTitle("Spacing (dp)")
        listOf(
            "space-1" to SigapDimens.space1, "space-2" to SigapDimens.space2, "space-3" to SigapDimens.space3,
            "space-4" to SigapDimens.space4, "space-5" to SigapDimens.space5, "space-6" to SigapDimens.space6,
            "space-8" to SigapDimens.space8, "space-10" to SigapDimens.space10,
            "screen-margin" to SigapDimens.screenMargin, "touch-min" to SigapDimens.touchMin,
        ).forEach { (label, size) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.width(112.dp), style = SigapTheme.typography.bodyS, color = SigapTheme.colors.textSecondary)
                Box(Modifier.size(width = size, height = 12.dp).background(SigapTheme.colors.actionPrimary))
                Spacer(Modifier.width(SigapDimens.space2))
                Text("${size.value.toInt()}", style = SigapTheme.typography.bodyS, color = SigapTheme.colors.textTertiary)
            }
        }
    }
}

@Composable
fun CatalogRadius(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
        SectionTitle("Radius")
        Row(horizontalArrangement = Arrangement.spacedBy(SigapDimens.space3)) {
            listOf(
                "xs 4" to SigapShapes.xs, "sm 8" to SigapShapes.sm, "md 12" to SigapShapes.md,
                "lg 16" to SigapShapes.lg, "xl 28" to SigapShapes.xl, "full" to SigapShapes.full,
            ).forEach { (label, shape) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(44.dp).background(SigapTheme.colors.navy100, shape).border(1.dp, SigapTheme.colors.navy800, shape))
                    Text(label, style = SigapTheme.typography.bodyS, color = SigapTheme.colors.textSecondary)
                }
            }
        }
    }
}

@Composable
fun CatalogElevation(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
        SectionTitle("Elevasi (hanya di atas peta)")
        Row(
            Modifier.background(SigapTheme.colors.mapLand, SigapShapes.md).padding(SigapDimens.space4),
            horizontalArrangement = Arrangement.spacedBy(SigapDimens.space4),
        ) {
            SigapElevation.entries.forEach { e ->
                val shape = RoundedCornerShape(SigapShapes.radiusMd)
                Box(
                    Modifier.size(56.dp).sigapShadow(e, shape).background(SigapTheme.colors.surfaceCard, shape),
                    contentAlignment = Alignment.Center,
                ) { Text(e.name, style = SigapTheme.typography.labelM, color = SigapTheme.colors.textPrimary) }
            }
        }
    }
}

@Composable
fun CatalogIcons(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SigapDimens.space2)) {
        SectionTitle("Ikon · Material Symbols Rounded")
        val c = SigapTheme.colors
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(SigapDimens.space3),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space3),
        ) {
            Icon("local_fire_department", filled = true, tint = c.catFire)
            Icon("flood", filled = true, tint = c.catFlood)
            Icon("remove_road", filled = true, tint = c.catRoadInk)
            Icon("landslide", filled = true, tint = c.catSlide)
            Icon("report", filled = true, tint = c.catOther)
            Icon("map", tint = c.textSecondary)
            Icon("map", filled = true, tint = c.navy800)
            Icon("cloud_off", tint = c.textSecondary)
            Icon("account_balance", filled = true, tint = c.navy800)
            Icon("auto_awesome", tint = c.navy700)
        }
    }
}

@SigapPreviews
@Composable
private fun TokenCatalogPreview() {
    SigapPreviewSurface { TokenCatalog() }
}
