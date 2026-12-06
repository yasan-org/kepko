package glass.yasan.kepko.foundation.indication

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material.ripple.createRippleModifierNode
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.unit.Dp
import glass.yasan.kepko.foundation.annotation.InternalKepkoApi
import glass.yasan.kepko.foundation.color.LocalContentColor

/**
 * The indication Kepko components show for presses, hovers, focus and drags: a ripple and state layer in the current
 * [LocalContentColor].
 *
 * @param bounded whether the ripple is clipped to the bounds of the component.
 * @param radius the radius of the ripple, or [Dp.Unspecified] to fit the component.
 */
@InternalKepkoApi
@Stable
public fun ripple(
    bounded: Boolean = true,
    radius: Dp = Dp.Unspecified,
): IndicationNodeFactory = if (bounded && radius == Dp.Unspecified) {
    DefaultRipple
} else {
    RippleNodeFactory(bounded = bounded, radius = radius)
}

private val DefaultRipple = RippleNodeFactory(bounded = true, radius = Dp.Unspecified)

private data class RippleNodeFactory(
    private val bounded: Boolean,
    private val radius: Dp,
) : IndicationNodeFactory {

    override fun create(interactionSource: InteractionSource): DelegatableNode = RippleNode(
        interactionSource = interactionSource,
        bounded = bounded,
        radius = radius,
    )
}

private class RippleNode(
    private val interactionSource: InteractionSource,
    private val bounded: Boolean,
    private val radius: Dp,
) : DelegatingNode(), CompositionLocalConsumerModifierNode {

    override fun onAttach() {
        delegate(
            createRippleModifierNode(
                interactionSource = interactionSource,
                bounded = bounded,
                radius = radius,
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
