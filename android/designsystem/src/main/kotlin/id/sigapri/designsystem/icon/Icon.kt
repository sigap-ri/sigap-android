package id.sigapri.designsystem.icon

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R

/**
 * Ikon Material Symbols **Rounded** (design/readme.md » Iconography; components/core/Icon.jsx).
 * Default 24 dp, weight 400, outline; [filled] hanya untuk state aktif dan ikon kategori.
 * - Ukuran glyph tetap [size] dp — tidak ikut skala font pengguna (ikon bukan teks).
 * - Sumbu opsz = size di-clamp 20–48 seperti sumber; GRAD 0.
 * - Nama ligatur tidak pernah dibacakan TalkBack: tanpa [contentDescription] ikon dianggap dekoratif.
 */
@Composable
fun Icon(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    filled: Boolean = false,
    weight: Int = 400,
    tint: Color = LocalContentColor.current,
    contentDescription: String? = null,
) {
    val opsz = size.value.coerceIn(20f, 48f)
    val family = remember(filled, weight, opsz) { symbolsFamily(filled, weight, opsz) }
    val fontSize = with(LocalDensity.current) { size.toSp() }
    val semantics = if (contentDescription != null) {
        Modifier.clearAndSetSemantics {
            this.contentDescription = contentDescription
            role = Role.Image
        }
    } else {
        Modifier.clearAndSetSemantics { }
    }
    Box(modifier.size(size).then(semantics), contentAlignment = Alignment.Center) {
        Text(
            text = name,
            modifier = Modifier.semantics { iconGlyph = true },
            color = tint,
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontFamily = family,
                fontSize = fontSize,
                lineHeight = fontSize,
                textAlign = TextAlign.Center,
                fontFeatureSettings = "liga",
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}

/**
 * Penanda node teks glyph berukuran tetap dalam dp: ligatur di dalam [Icon] dan wordmark/tagline Logo. Glyph (bukan teks yang dibaca) sehingga
 * dikecualikan dari audit ukuran teks/overflow; TalkBack tidak membacanya karena induknya membersihkan semantics.
 */
val IconGlyph = SemanticsPropertyKey<Boolean>("SigapIconGlyph")
var SemanticsPropertyReceiver.iconGlyph by IconGlyph

private fun symbolsFamily(filled: Boolean, weight: Int, opsz: Float): FontFamily = FontFamily(
    Font(
        resId = R.font.material_symbols_rounded,
        weight = FontWeight(weight),
        variationSettings = FontVariation.Settings(
            FontVariation.Setting("FILL", if (filled) 1f else 0f),
            FontVariation.weight(weight),
            FontVariation.Setting("opsz", opsz),
        ),
    ),
)
