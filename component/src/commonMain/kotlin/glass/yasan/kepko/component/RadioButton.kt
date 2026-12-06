package glass.yasan.kepko.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import glass.yasan.kepko.foundation.color.ProvideLocalMinimumInteractiveComponentSize
import glass.yasan.kepko.foundation.color.minimumInteractiveComponentSize
import glass.yasan.kepko.foundation.indication.ripple
import glass.yasan.kepko.foundation.theme.KepkoTheme

@Composable
public fun RadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    minimumInteractiveComponentSize: Dp? = null,
) {
    val targetColor = if (enabled) KepkoTheme.colors.content else KepkoTheme.colors.contentDisabled
    val color by if (enabled) {
        animateColorAsState(
            targetValue = targetColor,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = COLOR_STIFFNESS),
        )
    } else {
        rememberUpdatedState(targetColor)
    }
    val dotRadius by animateDpAsState(
        targetValue = if (selected) DotSize / 2 else 0.dp,
        animationSpec = spring(dampingRatio = DOT_DAMPING_RATIO, stiffness = DOT_STIFFNESS),
    )

    ProvideLocalMinimumInteractiveComponentSize(size = minimumInteractiveComponentSize) {
        Canvas(
            modifier = modifier
                .then(
                    if (onClick != null) {
                        Modifier
                            .minimumInteractiveComponentSize()
                            .selectable(
                                selected = selected,
                                onClick = onClick,
                                enabled = enabled,
                                role = Role.RadioButton,
                                interactionSource = interactionSource,
                                indication = ripple(bounded = false, radius = StateLayerSize / 2),
                            )
                    } else {
                        Modifier
                    }
                )
                .wrapContentSize(Alignment.Center)
                .padding(IconPadding)
                .requiredSize(IconSize),
        ) {
            val strokeWidth = StrokeWidth.toPx()

            drawCircle(
                color = color,
                radius = (IconSize / 2).toPx() - strokeWidth / 2,
                style = Stroke(width = strokeWidth),
            )
            if (dotRadius > 0.dp) {
                drawCircle(
                    color = color,
                    radius = dotRadius.toPx() - strokeWidth / 2,
                )
            }
        }
    }
}

private val IconSize = 20.dp
private val IconPadding = 2.dp
private val DotSize = 12.dp
private val StrokeWidth = 2.dp
private val StateLayerSize = 40.dp

private const val COLOR_STIFFNESS = 1600f
private const val DOT_DAMPING_RATIO = 0.9f
private const val DOT_STIFFNESS = 1400f

@PreviewWithTest
@Composable
internal fun RadioButtonLightPreview() {
    KepkoTheme(palette = LIGHT) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun RadioButtonDarkPreview() {
    KepkoTheme(palette = DARK) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun RadioButtonBlackPreview() {
    KepkoTheme(palette = BLACK) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun RadioButtonSolarizedLightPreview() {
    KepkoTheme(palette = SOLARIZED_LIGHT) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun RadioButtonSolarizedDarkPreview() {
    KepkoTheme(palette = SOLARIZED_DARK) { PreviewContent() }
}

@Composable
private fun PreviewContent() {
    val selected = arrayOf(true, false)
    val enabled = arrayOf(true, false)

    Column(
        modifier = Modifier.background(KepkoTheme.colors.foreground)
    ) {
        enabled.forEach { isEnabled ->
            selected.forEach { isSelected ->
                RadioButton(
                    selected = isSelected,
                    enabled = isEnabled,
                    onClick = {},
                    modifier = Modifier.padding(8.dp),
                )
            }
        }
    }
}
