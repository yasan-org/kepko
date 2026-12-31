package glass.yasan.kepko.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateMeasurement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import glass.yasan.kepko.foundation.color.minimumInteractiveComponentSize
import glass.yasan.kepko.foundation.indication.ripple
import glass.yasan.kepko.foundation.theme.KepkoTheme
import kotlinx.coroutines.launch

@Composable
public fun Switch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val colors = KepkoTheme.colors
    val accentColor = if (enabled) colors.content else colors.contentDisabled
    val trackColor = if (checked) accentColor else colors.foreground
    val thumbColor = if (checked) colors.foreground else accentColor

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .toggleable(
                value = checked,
                onValueChange = onCheckedChange,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = null,
            )
            .wrapContentSize(Alignment.Center)
            .requiredSize(width = TrackWidth, height = TrackHeight)
            .border(width = TrackOutlineWidth, color = accentColor, shape = CircleShape)
            .background(color = trackColor, shape = CircleShape),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .then(
                    ThumbElement(
                        interactionSource = interactionSource,
                        checked = checked,
                        animationSpec = spring(dampingRatio = THUMB_DAMPING_RATIO, stiffness = THUMB_STIFFNESS),
                    )
                )
                .indication(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = false, radius = StateLayerSize / 2),
                )
                .background(color = thumbColor, shape = CircleShape),
        )
    }
}

private data class ThumbElement(
    val interactionSource: InteractionSource,
    val checked: Boolean,
    val animationSpec: FiniteAnimationSpec<Float>,
) : ModifierNodeElement<ThumbNode>() {

    override fun create(): ThumbNode = ThumbNode(
        interactionSource = interactionSource,
        checked = checked,
        animationSpec = animationSpec,
    )

    override fun update(node: ThumbNode) {
        node.interactionSource = interactionSource
        if (node.checked != checked) {
            node.invalidateMeasurement()
        }
        node.checked = checked
        node.animationSpec = animationSpec
        node.update()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "switchThumb"
        properties["interactionSource"] = interactionSource
        properties["checked"] = checked
        properties["animationSpec"] = animationSpec
    }
}

/**
 * Sizes and places the thumb: it is larger while checked or pressed, and slides between the two ends of the track.
 */
private class ThumbNode(
    var interactionSource: InteractionSource,
    var checked: Boolean,
    var animationSpec: FiniteAnimationSpec<Float>,
) : Modifier.Node(), LayoutModifierNode {

    override val shouldAutoInvalidate: Boolean
        get() = false

    private var isPressed = false
    private var offsetAnimatable: Animatable<Float, AnimationVector1D>? = null
    private var sizeAnimatable: Animatable<Float, AnimationVector1D>? = null
    private var initialOffset: Float = Float.NaN
    private var initialSize: Float = Float.NaN

    override fun onAttach() {
        coroutineScope.launch {
            var pressCount = 0
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> pressCount++
                    is PressInteraction.Release -> pressCount--
                    is PressInteraction.Cancel -> pressCount--
                }
                val pressed = pressCount > 0
                if (isPressed != pressed) {
                    isPressed = pressed
                    invalidateMeasurement()
                }
            }
        }
    }

    override fun onReset() {
        super.onReset()
        offsetAnimatable = null
        sizeAnimatable = null
        initialSize = Float.NaN
        initialOffset = Float.NaN
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val size = when {
            isPressed -> PressedThumbDiameter
            checked -> CheckedThumbDiameter
            else -> UncheckedThumbDiameter
        }.toPx()
        val actualSize = (sizeAnimatable?.value ?: size).toInt()
        val placeable = measurable.measure(Constraints.fixed(actualSize, actualSize))

        val uncheckedOffset = ((TrackHeight - size.toDp()) / 2f).toPx()
        val checkedOffset = (TrackWidth - CheckedThumbDiameter - CheckedThumbPadding).toPx()
        val offset = when {
            isPressed && checked -> checkedOffset - TrackOutlineWidth.toPx()
            isPressed && !checked -> TrackOutlineWidth.toPx()
            checked -> checkedOffset
            else -> uncheckedOffset
        }

        if (sizeAnimatable?.targetValue != size) {
            coroutineScope.launch {
                sizeAnimatable?.animateTo(size, if (isPressed) snap() else animationSpec)
            }
        }
        if (offsetAnimatable?.targetValue != offset) {
            coroutineScope.launch {
                offsetAnimatable?.animateTo(offset, if (isPressed) snap() else animationSpec)
            }
        }
        if (initialSize.isNaN() && initialOffset.isNaN()) {
            initialSize = size
            initialOffset = offset
        }

        return layout(actualSize, actualSize) {
            placeable.placeRelative(x = offsetAnimatable?.value?.toInt() ?: offset.toInt(), y = 0)
        }
    }

    fun update() {
        if (sizeAnimatable == null && !initialSize.isNaN()) {
            sizeAnimatable = Animatable(initialSize)
        }
        if (offsetAnimatable == null && !initialOffset.isNaN()) {
            offsetAnimatable = Animatable(initialOffset)
        }
    }
}

private val TrackWidth = 52.dp
private val TrackHeight = 32.dp
private val TrackOutlineWidth = 2.dp
private val CheckedThumbDiameter = 24.dp
private val UncheckedThumbDiameter = 16.dp
private val PressedThumbDiameter = 28.dp
private val CheckedThumbPadding = (TrackHeight - CheckedThumbDiameter) / 2
private val StateLayerSize = 40.dp

private const val THUMB_DAMPING_RATIO = 0.9f
private const val THUMB_STIFFNESS = 1400f

@PreviewWithTest
@Composable
internal fun SwitchLightPreview() {
    KepkoTheme(palette = LIGHT) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun SwitchDarkPreview() {
    KepkoTheme(palette = DARK) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun SwitchBlackPreview() {
    KepkoTheme(palette = BLACK) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun SwitchSolarizedLightPreview() {
    KepkoTheme(palette = SOLARIZED_LIGHT) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun SwitchSolarizedDarkPreview() {
    KepkoTheme(palette = SOLARIZED_DARK) { PreviewContent() }
}

@Composable
private fun PreviewContent() {
    val checked = arrayOf(true, false)
    val enabled = arrayOf(true, false)

    Column(
        modifier = Modifier.background(KepkoTheme.colors.foreground)
    ) {
        checked.forEach { isChecked ->
            enabled.forEach { isEnabled ->
                Switch(
                    checked = isChecked,
                    onCheckedChange = {},
                    enabled = isEnabled,
                    modifier = Modifier
                        .padding(
                            vertical = 8.dp,
                            horizontal = 16.dp,
                        ),
                )
            }
        }
    }
}
