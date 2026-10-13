package id.sigapri.designsystem.component.incident

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

/** Label "Ringkasan SIGAP AI" (components/incident/AILabel.jsx). Ringkasan AI selalu berlabel, tidak pernah imbauan. */
@Composable
fun AILabel(modifier: Modifier = Modifier, label: String = stringResource(R.string.sigap_ai_label)) {
    val c = SigapTheme.colors
    Row(
        modifier
            .defaultMinSize(minHeight = 26.dp)
            .background(c.paper, SigapShapes.full)
            .border(1.dp, c.lineStrong, SigapShapes.full)
            .padding(start = 8.dp, end = 10.dp, top = 2.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon("auto_awesome", size = 16.dp, tint = c.navy700)
        Text(label, style = SigapTheme.typography.labelM.copy(fontWeight = FontWeight.Bold), color = c.ink1)
    }
}

@SigapPreviews
@Composable
private fun AILabelPreview() = SigapPreviewSurface { AILabel(Modifier.padding(16.dp)) }
