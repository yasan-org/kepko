package glass.yasan.kepko.foundation.indication

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material.ripple.createRippleModifierNode
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ObserverModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.observeReads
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
) : DelegatingNode(), CompositionLocalConsumerModifierNode, ObserverModifierNode {

    private var rippleNode: DelegatableNode? = null

    override fun onAttach() {
        updateConfiguration()
    }

    override fun onObservedReadsChanged() {
        updateConfiguration()
    }

    private fun updateConfiguration() {
        observeReads {
            val configuration = currentValueOf(LocalRippleConfiguration)
            if (configuration == null) {
                removeRipple()
            } else if (rippleNode == null) {
                attachRipple()
            }
        }
    }

    private fun attachRipple() {
        rippleNode = delegate(
            createRippleModifierNode(
                interactionSource = interactionSource,
                bounded = true,
                radius = Dp.Unspecified,
                color = ColorProducer { rippleColor() },
                rippleAlpha = { rippleAlpha() },
            )
        )
    }

    private fun removeRipple() {
        rippleNode?.let { undelegate(it) }
        rippleNode = null
    }

    private fun rippleColor(): Color {
        val configuration = currentValueOf(LocalRippleConfiguration)
        return if (configuration?.color?.isSpecified == true) {
            configuration.color
        } else {
            currentValueOf(LocalContentColor)
        }
    }

    private fun rippleAlpha(): RippleAlpha {
        @Suppress("DEPRECATION")
        return currentValueOf(LocalRippleConfiguration)?.rippleAlpha ?: StateLayerAlpha
    }
}

private val StateLayerAlpha = RippleAlpha(
    draggedAlpha = 0.16f,
    focusedAlpha = 0.1f,
    hoveredAlpha = 0.08f,
    pressedAlpha = 0.1f,
)
