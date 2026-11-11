package dev.oneos.launcher.ui

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * How every control shows a press and keyboard focus (N-5). A pressed control fades, which shows
 * on any fill in any theme. A focused one gets a two-tone outline, so it shows on ground and on ink.
 */
data class PressAndFocus(private val ink: Color, private val ground: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = Node(interactionSource, ink, ground)

    private class Node(
        private val interactions: InteractionSource,
        private val ink: Color,
        private val ground: Color,
    ) : Modifier.Node(), DrawModifierNode {
        private var presses = 0
        private var focused = false

        override fun onAttach() {
            coroutineScope.launch {
                interactions.interactions.collect {
                    when (it) {
                        is PressInteraction.Press -> presses++
                        is PressInteraction.Release, is PressInteraction.Cancel -> presses--
                        is FocusInteraction.Focus -> focused = true
                        is FocusInteraction.Unfocus -> focused = false
                    }
                    invalidateDraw()
                }
            }
        }

        override fun ContentDrawScope.draw() {
            // Under the content, so the outline never covers a letter of a control with no padding.
            if (focused) {
                val width = 2.dp.toPx()
                drawRect(ink, Offset(width / 2, width / 2), Size(size.width - width, size.height - width), style = Stroke(width))
                drawRect(ground, Offset(width * 1.5f, width * 1.5f), Size(size.width - width * 3, size.height - width * 3), style = Stroke(width))
            }
            if (presses > 0) {
                drawIntoCanvas { canvas ->
                    canvas.saveLayer(Rect(Offset.Zero, size), Paint().apply { alpha = 0.55f })
                    drawContent()
                    canvas.restore()
                }
            } else {
                drawContent()
            }
        }
    }
}
