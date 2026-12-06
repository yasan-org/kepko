package glass.yasan.kepko.component

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import glass.yasan.kepko.foundation.theme.KepkoTheme
import glass.yasan.kepko.resource.Strings
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min

@Composable
public fun CircularProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = ProgressIndicatorDefaults.color,
    trackColor: Color = ProgressIndicatorDefaults.trackColor,
) {
    val coercedProgress = { progress().coerceIn(0f, 1f) }
    val stroke = with(LocalDensity.current) { Stroke(width = StrokeWidth.toPx(), cap = StrokeCap.Round) }

    Canvas(
        modifier = modifier
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = coercedProgress().takeUnless { it.isNaN() } ?: 0f,
                    range = 0f..1f,
                )
            }
            .size(CircularDiameter),
    ) {
        val startAngle = CIRCULAR_START_ANGLE
        val sweep = coercedProgress() * FULL_CIRCLE
        val gapSweep = min(sweep, circularGapSweep())

        drawArc(
            startAngle = startAngle + sweep + gapSweep,
            sweep = FULL_CIRCLE - sweep - gapSweep * 2,
            color = trackColor,
            stroke = stroke,
        )
        drawArc(
            startAngle = startAngle,
            sweep = sweep,
            color = color,
            stroke = stroke,
        )
    }
}

@Composable
public fun CircularProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = ProgressIndicatorDefaults.color,
    trackColor: Color = ProgressIndicatorDefaults.trackColor,
) {
    val stroke = with(LocalDensity.current) { Stroke(width = StrokeWidth.toPx(), cap = StrokeCap.Round) }
    val transition = rememberInfiniteTransition()
    val globalRotation = transition.animateFloat(
        initialValue = 0f,
        targetValue = CIRCULAR_GLOBAL_ROTATION,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = CIRCULAR_DURATION_MILLIS, easing = LinearEasing),
        ),
    )
    val stepRotation = transition.animateFloat(
        initialValue = 0f,
        targetValue = FULL_CIRCLE,
        animationSpec = CircularStepRotationSpec,
    )
    val progress = transition.animateFloat(
        initialValue = CIRCULAR_MIN_PROGRESS,
        targetValue = CIRCULAR_MAX_PROGRESS,
        animationSpec = CircularProgressSpec,
    )

    Canvas(
        modifier = modifier
            .progressSemantics()
            .size(CircularDiameter),
    ) {
        val sweep = progress.value * FULL_CIRCLE
        val gapSweep = min(sweep, circularGapSweep())

        rotate(degrees = globalRotation.value + stepRotation.value) {
            drawArc(
                startAngle = sweep + gapSweep,
                sweep = FULL_CIRCLE - sweep - gapSweep * 2,
                color = trackColor,
                stroke = stroke,
            )
            drawArc(
                startAngle = 0f,
                sweep = sweep,
                color = color,
                stroke = stroke,
            )
        }
    }
}

@Composable
public fun LinearProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = ProgressIndicatorDefaults.color,
    trackColor: Color = ProgressIndicatorDefaults.trackColor,
) {
    val coercedProgress = { progress().coerceIn(0f, 1f) }

    Canvas(
        modifier = modifier
            .increaseVerticalSemanticsBounds()
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = coercedProgress().takeUnless { it.isNaN() } ?: 0f,
                    range = 0f..1f,
                )
            }
            .size(width = LinearWidth, height = StrokeWidth),
    ) {
        val currentProgress = coercedProgress()
        val trackStart = currentProgress + min(currentProgress, linearGapFraction())

        if (trackStart <= 1f) {
            drawLine(startFraction = trackStart, endFraction = 1f, color = trackColor)
        }
        drawLine(startFraction = 0f, endFraction = currentProgress, color = color)
        drawStopIndicator(color = color)
    }
}

@Composable
public fun LinearProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = ProgressIndicatorDefaults.color,
    trackColor: Color = ProgressIndicatorDefaults.trackColor,
) {
    val transition = rememberInfiniteTransition()
    val firstLineHead = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = linearLineSpec(delayMillis = 0, durationMillis = 1000),
    )
    val firstLineTail = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = linearLineSpec(delayMillis = 250, durationMillis = 1000),
    )
    val secondLineHead = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = linearLineSpec(delayMillis = 650, durationMillis = 850),
    )
    val secondLineTail = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = linearLineSpec(delayMillis = 900, durationMillis = 850),
    )

    Canvas(
        modifier = modifier
            .increaseVerticalSemanticsBounds()
            .progressSemantics()
            .size(width = LinearWidth, height = StrokeWidth),
    ) {
        val gap = linearGapFraction()

        // Track ahead of the first line.
        if (firstLineHead.value < 1f - gap) {
            val start = if (firstLineHead.value > 0) firstLineHead.value + gap else 0f
            drawLine(startFraction = start, endFraction = 1f, color = trackColor)
        }
        if (firstLineHead.value - firstLineTail.value > 0) {
            drawLine(startFraction = firstLineHead.value, endFraction = firstLineTail.value, color = color)
        }
        // Track between the two lines.
        if (firstLineTail.value > gap) {
            val start = if (secondLineHead.value > 0) secondLineHead.value + gap else 0f
            val end = if (firstLineTail.value < 1f) firstLineTail.value - gap else 1f
            drawLine(startFraction = start, endFraction = end, color = trackColor)
        }
        if (secondLineHead.value - secondLineTail.value > 0) {
            drawLine(startFraction = secondLineHead.value, endFraction = secondLineTail.value, color = color)
        }
        // Track behind the second line.
        if (secondLineTail.value > gap) {
            val end = if (secondLineTail.value < 1) secondLineTail.value - gap else 1f
            drawLine(startFraction = 0f, endFraction = end, color = trackColor)
        }
    }
}

public object ProgressIndicatorDefaults {

    public val color: Color
        @Composable get() = KepkoTheme.colors.content

    public val trackColor: Color
        @Composable get() = KepkoTheme.colors.contentSubtle

}

/**
 * The angle the gap between the indicator and its track takes up, widened by the round caps on both sides of it.
 */
private fun DrawScope.circularGapSweep(): Float {
    val gap = if (size.height > size.width) GapSize else GapSize + StrokeWidth
    return (gap.value / (PI * size.width.toDp().value).toFloat()) * FULL_CIRCLE
}

private fun DrawScope.drawArc(
    startAngle: Float,
    sweep: Float,
    color: Color,
    stroke: Stroke,
) {
    val inset = stroke.width / 2
    val diameter = size.width - 2 * inset

    drawArc(
        color = color,
        startAngle = startAngle,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = Size(diameter, diameter),
        style = stroke,
    )
}

/**
 * The share of the width the gap between the indicator and its track takes up, widened by the round caps on both
 * sides of it.
 */
private fun DrawScope.linearGapFraction(): Float {
    val gap = if (size.height > size.width) GapSize else GapSize + size.height.toDp()
    return gap / size.width.toDp()
}

private fun DrawScope.drawLine(
    startFraction: Float,
    endFraction: Float,
    color: Color,
) {
    val width = size.width
    val height = size.height
    val y = height / 2
    val isLtr = layoutDirection == LayoutDirection.Ltr
    val start = (if (isLtr) startFraction else 1f - endFraction) * width
    val end = (if (isLtr) endFraction else 1f - startFraction) * width

    if (height > width) {
        drawLine(color = color, start = Offset(start, y), end = Offset(end, y), strokeWidth = height)
    } else if (abs(endFraction - startFraction) > 0) {
        // Keeps the round caps inside the bounds.
        val capInset = height / 2

        drawLine(
            color = color,
            start = Offset(start.coerceIn(capInset, width - capInset), y),
            end = Offset(end.coerceIn(capInset, width - capInset), y),
            strokeWidth = height,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Draws the dot at the end of the track that marks where a determinate indicator finishes.
 */
private fun DrawScope.drawStopIndicator(color: Color) {
    val stopSize = min(StopSize.toPx(), size.height)
    val stopOffset = ((size.height - stopSize) / 2).coerceAtMost(StopTrailingSpace.toPx())

    scale(
        scaleX = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f,
        scaleY = 1f,
    ) {
        drawCircle(
            color = color,
            radius = stopSize / 2f,
            center = Offset(x = size.width - stopSize / 2f - stopOffset, y = size.height / 2f),
        )
    }
}

/**
 * Grows the semantics bounds vertically so that a thin indicator is still easy to target with a screen reader, while
 * it keeps its size in layout.
 */
private fun Modifier.increaseVerticalSemanticsBounds(): Modifier = this
    .layout { measurable, constraints ->
        val padding = VerticalSemanticsPadding.roundToPx()
        val placeable = measurable.measure(constraints.offset(vertical = padding * 2))

        layout(width = placeable.width, height = placeable.height - padding * 2) {
            placeable.place(x = 0, y = -padding)
        }
    }
    .semantics(mergeDescendants = true) {}
    .padding(vertical = VerticalSemanticsPadding)

private fun linearLineSpec(
    delayMillis: Int,
    durationMillis: Int,
): InfiniteRepeatableSpec<Float> = infiniteRepeatable(
    animation = keyframes {
        this.durationMillis = LINEAR_DURATION_MILLIS
        0f at delayMillis using LinearLineEasing
        1f at delayMillis + durationMillis
    },
)

/**
 * Turns the indicator a quarter further every 1.5 seconds, on top of its steady rotation.
 */
private val CircularStepRotationSpec: InfiniteRepeatableSpec<Float> = infiniteRepeatable(
    animation = keyframes {
        durationMillis = CIRCULAR_DURATION_MILLIS
        90f at 300 using CircularStepEasing
        90f at 1500
        180f at 1800
        180f at 3000
        270f at 3300
        270f at 4500
        360f at 4800
        360f at CIRCULAR_DURATION_MILLIS
    },
)

private val CircularProgressSpec: InfiniteRepeatableSpec<Float> = infiniteRepeatable(
    animation = keyframes {
        durationMillis = CIRCULAR_DURATION_MILLIS
        CIRCULAR_MAX_PROGRESS at CIRCULAR_DURATION_MILLIS / 2 using CircularProgressEasing
        CIRCULAR_MIN_PROGRESS at CIRCULAR_DURATION_MILLIS
    },
)

private val LinearLineEasing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
private val CircularStepEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
private val CircularProgressEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

private val StrokeWidth: Dp = 4.dp
private val GapSize: Dp = 4.dp
private val StopSize: Dp = 4.dp
private val StopTrailingSpace: Dp = 6.dp
private val CircularDiameter: Dp = 40.dp
private val LinearWidth: Dp = 240.dp
private val VerticalSemanticsPadding: Dp = 10.dp

private const val FULL_CIRCLE = 360f
private const val CIRCULAR_START_ANGLE = 270f
private const val CIRCULAR_GLOBAL_ROTATION = 1080f
private const val CIRCULAR_MIN_PROGRESS = 0.1f
private const val CIRCULAR_MAX_PROGRESS = 0.87f
private const val CIRCULAR_DURATION_MILLIS = 6000
private const val LINEAR_DURATION_MILLIS = 1750

@PreviewWithTest
@Composable
internal fun ProgressIndicatorLightPreview() {
    KepkoTheme(palette = LIGHT) { ProgressIndicatorPreviewContent() }
}

@PreviewWithTest
@Composable
internal fun ProgressIndicatorDarkPreview() {
    KepkoTheme(palette = DARK) { ProgressIndicatorPreviewContent() }
}

@PreviewWithTest
@Composable
internal fun ProgressIndicatorBlackPreview() {
    KepkoTheme(palette = BLACK) { ProgressIndicatorPreviewContent() }
}

@PreviewWithTest
@Composable
internal fun ProgressIndicatorSolarizedLightPreview() {
    KepkoTheme(palette = SOLARIZED_LIGHT) { ProgressIndicatorPreviewContent() }
}

@PreviewWithTest
@Composable
internal fun ProgressIndicatorSolarizedDarkPreview() {
    KepkoTheme(palette = SOLARIZED_DARK) { ProgressIndicatorPreviewContent() }
}

@Composable
private fun ProgressIndicatorPreviewContent() {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .background(KepkoTheme.colors.foreground)
            .padding(16.dp),
    ) {
        Text(text = Strings.preferencePaletteTitle)
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CircularProgressIndicator()
            CircularProgressIndicator(progress = { 0.5f })
        }
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        LinearProgressIndicator(
            progress = { 0.5f },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
