package glass.yasan.kepko.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import glass.yasan.kepko.foundation.color.minimumInteractiveComponentSize
import glass.yasan.kepko.foundation.indication.ripple
import glass.yasan.kepko.foundation.theme.KepkoTheme
import kotlin.math.floor
import kotlin.math.max

@Composable
public fun Checkbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    colors: CheckboxColors = CheckboxDefaults.colors(),
) {
    val drawColors = animateCheckboxDrawColors(checked = checked, enabled = enabled, colors = colors)

    // The checkmark draws itself in when checked, and disappears at once shortly after being unchecked.
    val checkFraction by updateTransition(checked).animateFloat(
        transitionSpec = {
            if (targetState) {
                spring(dampingRatio = CHECK_DRAW_DAMPING_RATIO, stiffness = CHECK_DRAW_STIFFNESS)
            } else {
                snap(delayMillis = UNCHECK_SNAP_DELAY_MILLIS)
            }
        },
    ) { isChecked ->
        if (isChecked) 1f else 0f
    }

    val checkDrawingCache = remember { CheckDrawingCache() }
    val strokeWidth = with(LocalDensity.current) { floor(StrokeWidth.toPx()) }

    Canvas(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .toggleable(
                value = checked,
                onValueChange = onCheckedChange,
                enabled = enabled,
                role = Role.Checkbox,
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = StateLayerSize / 2),
            )
            .padding(BoxPadding)
            .wrapContentSize(Alignment.Center)
            .requiredSize(BoxSize),
    ) {
        drawBox(
            boxColor = drawColors.box.value,
            borderColor = drawColors.border.value,
            radius = BoxCornerRadius.toPx(),
            strokeWidth = strokeWidth,
        )
        drawCheck(
            color = drawColors.checkmark.value,
            fraction = checkFraction,
            strokeWidth = strokeWidth,
            cache = checkDrawingCache,
        )
    }
}

/**
 * Animates the colors of the checkbox, both between its checked and unchecked states and when [colors] change.
 */
@Composable
private fun animateCheckboxDrawColors(
    checked: Boolean,
    enabled: Boolean,
    colors: CheckboxColors,
): CheckboxDrawColors {
    val colorAnimationSpec = spring<Color>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow,
    )
    val checkedCheckmarkColor by animateColorAsState(colors.checkedCheckmarkColor, colorAnimationSpec)
    val uncheckedCheckmarkColor by animateColorAsState(colors.uncheckedCheckmarkColor, colorAnimationSpec)
    val checkedBoxColor by animateColorAsState(colors.checkedBoxColor, colorAnimationSpec)
    val uncheckedBoxColor by animateColorAsState(colors.uncheckedBoxColor, colorAnimationSpec)
    val checkedBorderColor by animateColorAsState(colors.checkedBorderColor, colorAnimationSpec)
    val uncheckedBorderColor by animateColorAsState(colors.uncheckedBorderColor, colorAnimationSpec)

    // Unchecking fades the colors faster than checking does.
    val stateColorAnimationSpec = spring<Color>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = if (checked) CHECK_COLOR_STIFFNESS else UNCHECK_COLOR_STIFFNESS,
    )
    val checkmarkColor = animateColorAsState(
        targetValue = if (checked) checkedCheckmarkColor else uncheckedCheckmarkColor,
        animationSpec = stateColorAnimationSpec,
    )
    val boxColor = if (enabled) {
        animateColorAsState(
            targetValue = if (checked) checkedBoxColor else uncheckedBoxColor,
            animationSpec = stateColorAnimationSpec,
        )
    } else {
        rememberUpdatedState(if (checked) colors.disabledCheckedBoxColor else colors.disabledUncheckedBoxColor)
    }
    val borderColor = if (enabled) {
        animateColorAsState(
            targetValue = if (checked) checkedBorderColor else uncheckedBorderColor,
            animationSpec = stateColorAnimationSpec,
        )
    } else {
        rememberUpdatedState(if (checked) colors.disabledBorderColor else colors.disabledUncheckedBorderColor)
    }

    return CheckboxDrawColors(checkmark = checkmarkColor, box = boxColor, border = borderColor)
}

private class CheckboxDrawColors(
    val checkmark: State<Color>,
    val box: State<Color>,
    val border: State<Color>,
)

private fun DrawScope.drawBox(
    boxColor: Color,
    borderColor: Color,
    radius: Float,
    strokeWidth: Float,
) {
    val boxSize = size.width

    if (boxColor == borderColor) {
        drawRoundRect(
            color = boxColor,
            size = Size(boxSize, boxSize),
            cornerRadius = CornerRadius(radius),
        )
    } else {
        drawRoundRect(
            color = boxColor,
            topLeft = Offset(strokeWidth, strokeWidth),
            size = Size(boxSize - strokeWidth * 2, boxSize - strokeWidth * 2),
            cornerRadius = CornerRadius(max(0f, radius - strokeWidth)),
        )
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
            size = Size(boxSize - strokeWidth, boxSize - strokeWidth),
            cornerRadius = CornerRadius(radius - strokeWidth / 2),
            style = Stroke(width = strokeWidth),
        )
    }
}

private fun DrawScope.drawCheck(
    color: Color,
    fraction: Float,
    strokeWidth: Float,
    cache: CheckDrawingCache,
) {
    val boxSize = size.width

    with(cache) {
        checkPath.rewind()
        checkPath.moveTo(boxSize * CHECK_START_X, boxSize * CHECK_START_Y)
        checkPath.lineTo(boxSize * CHECK_CORNER_X, boxSize * CHECK_CORNER_Y)
        checkPath.lineTo(boxSize * CHECK_END_X, boxSize * CHECK_END_Y)
        pathMeasure.setPath(checkPath, forceClosed = false)
        pathToDraw.rewind()
        pathMeasure.getSegment(0f, pathMeasure.length * fraction, pathToDraw, startWithMoveTo = true)
    }

    drawPath(
        path = cache.pathToDraw,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Square),
    )
}

private class CheckDrawingCache(
    val checkPath: Path = Path(),
    val pathMeasure: PathMeasure = PathMeasure(),
    val pathToDraw: Path = Path(),
)

private val BoxSize = 20.dp
private val BoxPadding = 2.dp
private val BoxCornerRadius = 2.dp
private val StrokeWidth = 2.dp
private val StateLayerSize = 40.dp

private const val CHECK_START_X = 0.2f
private const val CHECK_START_Y = 0.5f
private const val CHECK_CORNER_X = 0.4f
private const val CHECK_CORNER_Y = 0.7f
private const val CHECK_END_X = 0.8f
private const val CHECK_END_Y = 0.3f

private const val CHECK_DRAW_DAMPING_RATIO = 0.9f
private const val CHECK_DRAW_STIFFNESS = 700f
private const val CHECK_COLOR_STIFFNESS = 1600f
private const val UNCHECK_COLOR_STIFFNESS = 3800f
private const val UNCHECK_SNAP_DELAY_MILLIS = 100

@PreviewWithTest
@Composable
internal fun CheckboxLightPreview() {
    KepkoTheme(palette = LIGHT) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun CheckboxDarkPreview() {
    KepkoTheme(palette = DARK) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun CheckboxBlackPreview() {
    KepkoTheme(palette = BLACK) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun CheckboxSolarizedLightPreview() {
    KepkoTheme(palette = SOLARIZED_LIGHT) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun CheckboxSolarizedDarkPreview() {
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
                Checkbox(
                    checked = isChecked,
                    onCheckedChange = {},
                    enabled = isEnabled,
                    modifier = Modifier.padding(8.dp),
                )
            }
        }
    }
}
