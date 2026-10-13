package id.sigapri.designsystem.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.currentValueOf
import kotlinx.coroutines.launch

/**
 * State layer SIGAP RI (pola Material 3, design/readme.md » State): overlay `currentColor` 12% saat ditekan,
 * 8% saat hover, fade 150 ms easing standard. Tanpa ripple, tanpa efek skala/bounce.
 * Warna diambil dari [LocalContentColor] di titik pemakaian — komponen menyediakan warna isinya lebih dulu.
 * Overlay mengikuti clip komponen (pasang `clip(shape)` sebelum `clickable`).
 */
object SigapIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = SigapIndicationNode(interactionSource)

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = 0x5167A9
}

private class SigapIndicationNode(
    private val interactionSource: InteractionSource,
) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {

    private val alpha = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            val presses = mutableListOf<PressInteraction.Press>()
            val hovers = mutableListOf<HoverInteraction.Enter>()
            interactionSource.interactions.collect { interaction: Interaction ->
                when (interaction) {
                    is PressInteraction.Press -> presses += interaction
                    is PressInteraction.Release -> presses -= interaction.press
                    is PressInteraction.Cancel -> presses -= interaction.press
                    is HoverInteraction.Enter -> hovers += interaction
                    is HoverInteraction.Exit -> hovers -= interaction.enter
                }
                val target = when {
                    presses.isNotEmpty() -> SigapMotion.statePressed
                    hovers.isNotEmpty() -> SigapMotion.stateHover
                    else -> 0f
                }
                launch { alpha.animateTo(target, SigapMotion.standard(SigapMotion.durShort)) }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val a = alpha.value
        if (a > 0f) drawRect(currentValueOf(LocalContentColor).copy(alpha = a))
    }
}
