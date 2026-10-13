package id.sigapri.designsystem.component.forms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import id.sigapri.designsystem.R
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

/** Label di atas field (TextField.jsx/TextArea.jsx/PhoneField.jsx): 14/20 bold ink-1. */
@Composable
private fun FieldLabel(text: String) = Text(text, style = SigapTheme.typography.titleS, color = SigapTheme.colors.ink1)

/** Baris error (ikon `error` filled 16 + 12/16 semibold) atau helper (12/16 ink-3) di bawah field. */
@Composable
private fun FieldSupport(error: String?, helper: String?) {
    val c = SigapTheme.colors
    if (error != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon("error", size = 16.dp, filled = true, tint = c.error)
            Text(error, style = SigapTheme.typography.labelM, color = c.error)
        }
    } else if (helper != null) {
        Text(helper, style = SigapTheme.typography.bodyS, color = c.ink3)
    }
}

/** Border field: 1 dp, tebal 2 dp (border + inset ring CSS) saat fokus/error. */
@Composable
private fun fieldBorder(focused: Boolean, error: Boolean): Pair<Dp, Color> {
    val c = SigapTheme.colors
    val color = when {
        error -> c.error
        focused -> c.navy800
        else -> c.lineStrong
    }
    return (if (focused || error) 2.dp else 1.dp) to color
}

/**
 * Field teks satu baris (components/forms/TextField.jsx): tinggi 56, radius 12, isi **16 sp** (wajib, mencegah
 * zoom saat fokus). Error mengganti helper dan mewarnai border.
 */
@Composable
fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    helper: String? = null,
    error: String? = null,
    leadingIcon: String? = null,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val c = SigapTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val (bw, bc) = fieldBorder(focused, error != null)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label != null) FieldLabel(label)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = SigapTheme.typography.bodyL.copy(color = c.ink1),
            cursorBrush = SolidColor(c.navy800),
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth().semantics { if (label != null) contentDescription = label },
            decorationBox = { inner ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .clip(SigapShapes.md)
                        .background(if (enabled) c.white else c.paper2)
                        .border(bw, bc, SigapShapes.md)
                        .padding(start = if (leadingIcon != null) 12.dp else 14.dp, end = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (leadingIcon != null) Icon(leadingIcon, size = 20.dp, tint = c.ink2)
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty() && placeholder != null) Text(placeholder, style = SigapTheme.typography.bodyL, color = c.ink3)
                        inner()
                    }
                }
            },
        )
        FieldSupport(error, helper)
    }
}

/**
 * Field teks banyak baris (components/forms/TextArea.jsx): padding 12/14, isi 16/24 sp, tanpa resize, penghitung
 * "n/maks" di kanan bawah. Input dipotong di [maxLength].
 */
@Composable
fun TextArea(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    maxLength: Int = 500,
    rows: Int = 4,
    helper: String? = null,
    enabled: Boolean = true,
) {
    val c = SigapTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val (bw, bc) = fieldBorder(focused, false)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label != null) FieldLabel(label)
        BasicTextField(
            value = value,
            onValueChange = { onValueChange(it.take(maxLength)) },
            enabled = enabled,
            minLines = rows,
            textStyle = SigapTheme.typography.bodyL.copy(color = c.ink1),
            cursorBrush = SolidColor(c.navy800),
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth().semantics { if (label != null) contentDescription = label },
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(SigapShapes.md)
                        .background(if (enabled) c.white else c.paper2)
                        .border(bw, bc, SigapShapes.md)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    if (value.isEmpty() && placeholder != null) Text(placeholder, style = SigapTheme.typography.bodyL, color = c.ink3)
                    inner()
                }
            },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(helper.orEmpty(), Modifier.weight(1f), style = SigapTheme.typography.bodyS, color = c.ink3)
            Text(stringResource(R.string.sigap_counter, value.length, maxLength), style = SigapTheme.typography.bodyS, color = c.ink3)
        }
    }
}

/** Format nomor HP (PhoneField.jsx `formatPhone`): hanya digit, buang 0 di depan, maks 12 digit. */
fun normalizePhoneDigits(input: String): String = input.filter { it.isDigit() }.trimStart('0').take(12)

/** Tampilan "812 3456 7890" (kelompok 3-4-sisa) tanpa mengubah nilai yang disimpan (digit saja). */
private object PhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val d = text.text
        val out = buildString {
            d.forEachIndexed { i, ch ->
                if (i == 3 || i == 7) append(' ')
                append(ch)
            }
        }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = offset + (if (offset > 3) 1 else 0) + (if (offset > 7) 1 else 0)
            override fun transformedToOriginal(offset: Int): Int =
                (offset - (if (offset > 4) 1 else 0) - (if (offset > 9) 1 else 0)).coerceIn(0, d.length)
        }
        return TransformedText(AnnotatedString(out), mapping)
    }
}

/**
 * Field nomor HP (components/forms/PhoneField.jsx): prefiks "+62" tetap dengan pemisah, keyboard angka, nilai
 * disimpan sebagai digit tanpa 0 di depan. Isi 16 sp, letter-spacing 0,02em.
 */
@Composable
fun PhoneField(
    digits: String,
    onDigitsChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.sigap_phone_label),
    prefix: String = stringResource(R.string.sigap_phone_prefix),
    placeholder: String = stringResource(R.string.sigap_phone_placeholder),
    helper: String? = null,
    error: String? = null,
) {
    val c = SigapTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val (bw, bc) = fieldBorder(focused, error != null)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(label)
        BasicTextField(
            value = digits,
            onValueChange = { onDigitsChange(normalizePhoneDigits(it)) },
            singleLine = true,
            textStyle = SigapTheme.typography.bodyL.copy(color = c.ink1, letterSpacing = 0.02.em),
            cursorBrush = SolidColor(c.navy800),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            visualTransformation = PhoneVisualTransformation,
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            decorationBox = { inner ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(androidx.compose.foundation.layout.IntrinsicSize.Min)
                        .defaultMinSize(minHeight = 56.dp)
                        .clip(SigapShapes.md)
                        .background(c.white)
                        .border(bw, bc, SigapShapes.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        prefix,
                        Modifier.padding(start = 16.dp, end = 12.dp),
                        style = SigapTheme.typography.bodyL.copy(fontWeight = FontWeight.Bold),
                        color = c.ink1,
                    )
                    Box(Modifier.width(1.dp).fillMaxHeight().background(c.line))
                    Box(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        if (digits.isEmpty()) Text(placeholder, style = SigapTheme.typography.bodyL, color = c.ink3)
                        inner()
                    }
                }
            },
        )
        FieldSupport(error, helper)
    }
}

@SigapPreviews
@Composable
private fun TextFieldsPreview() = SigapPreviewSurface {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextField("", {}, label = "Nama area", placeholder = "Contoh: Sekolah anak", leadingIcon = "home")
        TextField("andi@bpbd", {}, label = "Email dinas", error = "Gunakan email dinas resmi, misalnya nama@bpbd.jakarta.go.id")
        TextArea("", {}, placeholder = "Contoh: Air setinggi lutut di depan pasar, motor tidak bisa lewat.", helper = "Tulis yang kamu lihat langsung.")
        PhoneField("8123456789", {}, helper = "Kami kirim kode 6 digit lewat SMS.")
    }
}
