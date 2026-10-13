package id.sigapri.designsystem.component.forms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

/**
 * Input kode OTP (components/forms/OtpInput.jsx): 6 kotak 44×56, satu field tersembunyi dengan keyboard angka dan
 * isian otomatis kode SMS. Kotak aktif/error memakai border 2 dp. [onComplete] dipanggil saat semua digit terisi.
 */
@Composable
fun OtpInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    length: Int = 6,
    error: Boolean = false,
    enabled: Boolean = true,
    onComplete: ((String) -> Unit)? = null,
) {
    val c = SigapTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val description = stringResource(R.string.sigap_otp_description, length)
    BasicTextField(
        value = value,
        onValueChange = { raw ->
            val d = raw.filter { it.isDigit() }.take(length)
            onValueChange(d)
            if (d.length == length) onComplete?.invoke(d)
        },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        interactionSource = interaction,
        cursorBrush = SolidColor(androidx.compose.ui.graphics.Color.Transparent),
        textStyle = SigapTheme.typography.bodyL.copy(color = androidx.compose.ui.graphics.Color.Transparent),
        modifier = modifier.semantics {
            contentDescription = description
            contentType = ContentType.SmsOtpCode
        },
        decorationBox = { inner ->
            Box {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val cur = minOf(value.length, length - 1)
                    repeat(length) { i ->
                        val active = focused && i == cur
                        val digit = value.getOrNull(i)
                        val bd = when {
                            error -> c.error
                            active -> c.navy800
                            digit != null -> c.navy200
                            else -> c.lineStrong
                        }
                        Box(
                            Modifier
                                .size(width = 44.dp, height = 56.dp)
                                .background(if (enabled) c.white else c.paper2, SigapShapes.md)
                                .border(if (active || error) 2.dp else 1.dp, bd, SigapShapes.md),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                digit != null -> Text(
                                    digit.toString(),
                                    style = SigapTheme.typography.headlineL.copy(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold),
                                    color = c.ink1,
                                )
                                active -> Box(Modifier.width(2.dp).height(24.dp).background(c.navy800))
                            }
                        }
                    }
                }
                // Field asli tetap ada (tak terlihat) untuk fokus, IME, dan isian otomatis.
                Box(Modifier.padding(0.dp).size(1.dp)) { inner() }
            }
        },
    )
}

@SigapPreviews
@Composable
private fun OtpInputPreview() = SigapPreviewSurface {
    androidx.compose.foundation.layout.Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OtpInput("123", {})
        OtpInput("000000", {}, error = true)
    }
}
