package glass.yasan.kepko.foundation.indication

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material.ripple.createRippleModifierNode
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.unit.Dp
import glass.yasan.kepko.foundation.color.LocalContentColor

/**
 * The indication Kepko components show for presses, hovers, focus and drags: a bounded ripple and state layer in the
 * current [LocalContentColor].
 */
internal object Ripple : IndicationNodeFactory {

    override fun create(interactionSource: InteractionSource): DelegatableNode = RippleNode(interactionSource)

    override fun hashCode(): Int = 0

    override fun equals(other: Any?): Boolean = other === this
}

private class RippleNode(
    private val interactionSource: InteractionSource,
) : DelegatingNode(), CompositionLocalConsumerModifierNode {

    override fun onAttach() {
        delegate(
            createRippleModifierNode(
                interactionSource = interactionSource,
                bounded = true,
                radius = Dp.Unspecified,
                color = ColorProducer { currentValueOf(LocalContentColor) },
                rippleAlpha = { StateLayerAlpha },
            )
        )
    }
}

private val StateLayerAlpha = RippleAlpha(
    draggedAlpha = 0.16f,
    focusedAlpha = 0.1f,
    hoveredAlpha = 0.08f,
    pressedAlpha = 0.1f,
)
