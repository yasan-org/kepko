package glass.yasan.kepko.component

import androidx.annotation.IntRange
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSizeIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.util.lerp
import glass.yasan.kepko.foundation.color.minimumInteractiveComponentSize
import glass.yasan.kepko.foundation.theme.KepkoTheme
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
public fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    @IntRange(from = 0) steps: Int = 0,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    require(steps >= 0) { "steps should be >= 0" }

    val animatedValue by animateFloatAsState(value)
    val focusManager = LocalFocusManager.current

    val state = remember(steps, valueRange) { SliderState(animatedValue, steps, valueRange) }
    state.value = animatedValue
    state.isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    Layout(
        content = {
            Thumb(
                interactionSource = interactionSource,
                enabled = enabled,
                modifier = Modifier
                    .layoutId(SliderComponent.THUMB)
                    .wrapContentWidth()
                    .onSizeChanged { state.thumbWidth = it.width },
            )
            Track(
                state = state,
                enabled = enabled,
                modifier = Modifier.layoutId(SliderComponent.TRACK),
            )
        },
        modifier = modifier
            .moveFocusOnVerticalArrows(focusManager)
            .minimumInteractiveComponentSize()
            .requiredSizeIn(minWidth = ThumbWidth, minHeight = TrackHeight)
            .sliderSemantics(
                state = state,
                enabled = enabled,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
            )
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .slideOnKeyEvents(
                state = state,
                enabled = enabled,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
            )
            .sliderTap(
                state = state,
                interactionSource = interactionSource,
                enabled = enabled,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
            )
            .sliderDrag(
                state = state,
                interactionSource = interactionSource,
                enabled = enabled,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
            ),
    ) { measurables, constraints ->
        measureSlider(measurables = measurables, constraints = constraints, state = state)
    }
}

private fun MeasureScope.measureSlider(
    measurables: List<Measurable>,
    constraints: Constraints,
    state: SliderState,
): MeasureResult {
    val thumbPlaceable = measurables.first { it.layoutId == SliderComponent.THUMB }.measure(constraints)
    val trackPlaceable = measurables.first { it.layoutId == SliderComponent.TRACK }.measure(
        constraints.offset(horizontal = -thumbPlaceable.width).copy(minHeight = 0)
    )

    val sliderWidth = thumbPlaceable.width + trackPlaceable.width
    val sliderHeight = max(trackPlaceable.height, thumbPlaceable.height)
    val trackOffsetX = thumbPlaceable.width / 2
    val fraction = state.coercedValueAsFraction
    // With steps, the thumb travels between the rounded ends of the track, where the outermost ticks sit.
    val fractionOffset = if (state.steps > 0 && !state.isOnFirstOrLastTick(fraction)) {
        val trackCornerSize = trackPlaceable.height / 2
        ((trackPlaceable.width - trackCornerSize * 2) * fraction).roundToInt() + trackCornerSize
    } else {
        (trackPlaceable.width * fraction).roundToInt()
    }

    state.totalWidth = sliderWidth

    return layout(sliderWidth, sliderHeight) {
        trackPlaceable.placeRelative(
            x = trackOffsetX,
            y = (sliderHeight - trackPlaceable.height) / 2,
        )
        thumbPlaceable.placeRelative(
            x = fractionOffset + trackOffsetX - thumbPlaceable.width / 2,
            y = (sliderHeight - thumbPlaceable.height) / 2,
        )
    }
}

/**
 * The handle of the slider, which narrows while the slider is pressed, dragged or focused.
 */
@Composable
private fun Thumb(
    interactionSource: MutableInteractionSource,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val interactions = remember { mutableStateListOf<Interaction>() }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is FocusInteraction.Focus -> interactions.add(interaction)
                is FocusInteraction.Unfocus -> interactions.remove(interaction.focus)
                is PressInteraction.Press -> interactions.add(interaction)
                is PressInteraction.Release -> interactions.remove(interaction.press)
                is PressInteraction.Cancel -> interactions.remove(interaction.press)
                is DragInteraction.Start -> interactions.add(interaction)
                is DragInteraction.Stop -> interactions.remove(interaction.start)
                is DragInteraction.Cancel -> interactions.remove(interaction.start)
            }
        }
    }

    Box(
        modifier = modifier
            .size(width = ThumbWidth, height = ThumbHeight)
            .hoverable(interactionSource = interactionSource)
            .pointerHoverIcon(icon = PointerIcon.Hand),
        contentAlignment = Alignment.Center,
    ) {
        Spacer(
            modifier = Modifier
                .size(
                    width = if (interactions.isNotEmpty()) ThumbWidth / 2 else ThumbWidth,
                    height = ThumbHeight,
                )
                .background(
                    color = if (enabled) KepkoTheme.colors.content else KepkoTheme.colors.contentDisabled,
                    shape = CircleShape,
                ),
        )
    }
}

@Composable
private fun Track(
    state: SliderState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val accentColor = if (enabled) KepkoTheme.colors.content else KepkoTheme.colors.contentDisabled
    val inactiveTrackColor = KepkoTheme.colors.background
    val activeTickColor = KepkoTheme.colors.foreground
    val trackPath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(TrackHeight),
    ) {
        drawTrack(
            tickFractions = state.tickFractions,
            fraction = state.coercedValueAsFraction,
            isOnFirstOrLastTick = state.isOnFirstOrLastTick(state.coercedValueAsFraction),
            thumbWidth = state.thumbWidth,
            activeTrackColor = accentColor,
            inactiveTrackColor = inactiveTrackColor,
            activeTickColor = activeTickColor,
            inactiveTickColor = accentColor,
            path = trackPath,
        )
    }
}

/**
 * Draws the active part of the track up to the thumb and the inactive part after it, with a gap around the thumb, a
 * stop indicator at the far end and a tick for every step.
 */
private fun DrawScope.drawTrack(
    tickFractions: FloatArray,
    fraction: Float,
    isOnFirstOrLastTick: Boolean,
    thumbWidth: Int,
    activeTrackColor: Color,
    inactiveTrackColor: Color,
    activeTickColor: Color,
    inactiveTickColor: Color,
    path: Path,
) {
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val cornerSize = size.height / 2
    val insideCornerSize = TrackInsideCornerSize.toPx()
    val thumbGap = thumbWidth / 2f + ThumbTrackGapSize.toPx()
    val thumbCenter = if (tickFractions.isNotEmpty() && !isOnFirstOrLastTick) {
        (size.width - cornerSize * 2) * fraction + cornerSize
    } else {
        size.width * fraction
    }

    val inactiveTrackStart = thumbCenter + thumbGap
    if (thumbCenter < size.width - thumbGap - cornerSize) {
        drawTrackSegment(
            path = path,
            left = if (isRtl) 0f else inactiveTrackStart,
            width = size.width - inactiveTrackStart,
            color = inactiveTrackColor,
            leftCornerSize = if (isRtl) cornerSize else insideCornerSize,
            rightCornerSize = if (isRtl) insideCornerSize else cornerSize,
        )
        drawCircle(
            color = activeTrackColor,
            center = Offset(x = if (isRtl) cornerSize else size.width - cornerSize, y = center.y),
            radius = StopIndicatorSize.toPx() / 2f,
        )
    }

    val activeTrackEnd = thumbCenter - thumbGap
    if (activeTrackEnd > if (isRtl) insideCornerSize else cornerSize) {
        drawTrackSegment(
            path = path,
            left = if (isRtl) size.width - activeTrackEnd else 0f,
            width = activeTrackEnd,
            color = activeTrackColor,
            leftCornerSize = if (isRtl) insideCornerSize else cornerSize,
            rightCornerSize = if (isRtl) cornerSize else insideCornerSize,
        )
    }

    val thumbGapRange = thumbCenter - thumbGap..thumbCenter + thumbGap
    tickFractions.forEachIndexed { index, tick ->
        // The stop indicator already marks the last step.
        if (index == tickFractions.lastIndex) return@forEachIndexed

        val tickCenter = lerp(cornerSize, size.width - cornerSize, tick)
        if (tickCenter in thumbGapRange) return@forEachIndexed

        drawCircle(
            color = if (tickCenter in 0f..activeTrackEnd) activeTickColor else inactiveTickColor,
            center = Offset(x = if (isRtl) size.width - tickCenter else tickCenter, y = center.y),
            radius = TickSize.toPx() / 2f,
        )
    }
}

private fun DrawScope.drawTrackSegment(
    path: Path,
    left: Float,
    width: Float,
    color: Color,
    leftCornerSize: Float,
    rightCornerSize: Float,
) {
    val leftCorner = CornerRadius(leftCornerSize, leftCornerSize)
    val rightCorner = CornerRadius(rightCornerSize, rightCornerSize)

    path.addRoundRect(
        RoundRect(
            rect = Rect(offset = Offset(x = left, y = 0f), size = Size(width = width, height = size.height)),
            topLeft = leftCorner,
            topRight = rightCorner,
            bottomRight = rightCorner,
            bottomLeft = leftCorner,
        )
    )
    drawPath(path = path, color = color)
    path.rewind()
}

/**
 * Left and Right move the thumb, so Up and Down are the only arrows that can leave the slider.
 */
private fun Modifier.moveFocusOnVerticalArrows(focusManager: FocusManager): Modifier = onPreviewKeyEvent { event ->
    val direction = when (event.key) {
        Key.DirectionUp -> FocusDirection.Up
        Key.DirectionDown -> FocusDirection.Down
        else -> return@onPreviewKeyEvent false
    }
    event.type == KeyEventType.KeyDown && focusManager.moveFocus(direction)
}

private fun Modifier.sliderSemantics(
    state: SliderState,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)?,
): Modifier = this
    .semantics {
        if (!enabled) disabled()
        stateDescription = "${(state.value * 100).roundToInt() / 100f}"
        setProgress { targetValue ->
            val newValue = state.snapToTick(targetValue)

            if (newValue == state.value) {
                false
            } else {
                onValueChange(newValue)
                onValueChangeFinished?.invoke()
                true
            }
        }
    }
    .increaseHorizontalSemanticsBounds()
    .progressSemantics(
        value = state.value,
        valueRange = state.valueRange,
        steps = state.steps,
    )

/**
 * Grows the semantics bounds horizontally so that the slider is easy to target with a screen reader, while it keeps
 * its size in layout.
 */
private fun Modifier.increaseHorizontalSemanticsBounds(): Modifier = this
    .layout { measurable, constraints ->
        val padding = HorizontalSemanticsPadding.roundToPx()
        val placeable = measurable.measure(constraints.offset(horizontal = padding * 2))

        layout(width = placeable.width - padding * 2, height = placeable.height) {
            placeable.place(x = -padding, y = 0)
        }
    }
    .semantics(mergeDescendants = true) {}
    .padding(horizontal = HorizontalSemanticsPadding)

/**
 * Moves the value with the keyboard: Left and Right by one step, Page Up and Page Down by up to ten, and Home and End
 * to the ends of the range.
 */
private fun Modifier.slideOnKeyEvents(
    state: SliderState,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)?,
): Modifier = onKeyEvent { event ->
    if (!enabled || event.key !in SliderKeys) return@onKeyEvent false

    when (event.type) {
        KeyEventType.KeyDown -> {
            val range = state.valueRange
            val stepCount = if (state.steps > 0) state.steps + 1 else DEFAULT_KEY_STEP_COUNT
            val step = abs(range.endInclusive - range.start) / stepCount
            val page = (stepCount / PAGE_STEP_DIVISOR).coerceIn(1, MAX_PAGE_STEPS) * step
            val direction = if (state.isRtl) -1 else 1

            val newValue = when (event.key) {
                Key.MoveHome, Key.NumPadMoveHome -> range.start
                Key.MoveEnd, Key.NumPadMoveEnd -> range.endInclusive
                Key.DirectionRight, Key.NumPadDirectionRight -> state.value + direction * step
                Key.DirectionLeft, Key.NumPadDirectionLeft -> state.value - direction * step
                Key.PageUp, Key.NumPadPageUp -> state.value + page
                else -> state.value - page
            }
            onValueChange(newValue.coerceIn(range))
            true
        }

        KeyEventType.KeyUp -> {
            onValueChangeFinished?.invoke()
            true
        }

        else -> false
    }
}

@Composable
private fun Modifier.sliderTap(
    state: SliderState,
    interactionSource: MutableInteractionSource,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)?,
): Modifier {
    if (!enabled) return this

    val currentOnValueChange = rememberUpdatedState(onValueChange)
    val currentOnValueChangeFinished = rememberUpdatedState(onValueChangeFinished)

    return pointerInput(state, interactionSource) {
        detectTapGestures(
            onPress = { offset ->
                var press: PressInteraction.Press? = PressInteraction.Press(offset)
                try {
                    press?.let { interactionSource.tryEmit(it) }
                    state.onPress(offset)
                    val released = tryAwaitRelease()
                    press?.let {
                        interactionSource.tryEmit(
                            if (released) PressInteraction.Release(it) else PressInteraction.Cancel(it)
                        )
                    }
                    press = null
                } finally {
                    press?.let { interactionSource.emit(PressInteraction.Cancel(it)) }
                }
            },
            onTap = {
                state.dispatchRawDelta(0f, currentOnValueChange.value)
                if (!state.isDragging) {
                    currentOnValueChangeFinished.value?.invoke()
                }
            },
        )
    }
}

@Composable
private fun Modifier.sliderDrag(
    state: SliderState,
    interactionSource: MutableInteractionSource,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)?,
): Modifier {
    val draggableState = rememberDraggableState { delta ->
        state.dispatchRawDelta(delta, onValueChange)
    }

    return draggable(
        orientation = Orientation.Horizontal,
        reverseDirection = state.isRtl,
        enabled = enabled,
        interactionSource = interactionSource,
        onDragStarted = { state.isDragging = true },
        onDragStopped = {
            state.isDragging = false
            onValueChangeFinished?.invoke()
        },
        startDragImmediately = state.isDragging,
        state = draggableState,
    )
}

/**
 * Holds the value of a slider and turns presses and drags, which arrive in pixels, into values of [valueRange].
 */
private class SliderState(
    value: Float,
    val steps: Int,
    val valueRange: ClosedFloatingPointRange<Float>,
) {

    /** The fraction of every step, both ends included, or empty when the slider is continuous. */
    val tickFractions: FloatArray = if (steps == 0) {
        floatArrayOf()
    } else {
        FloatArray(steps + 2) { it.toFloat() / (steps + 1) }
    }

    private var valueState by mutableFloatStateOf(snapToTick(value))

    var value: Float
        get() = valueState
        set(newValue) {
            valueState = snapToTick(newValue)
        }

    var totalWidth by mutableIntStateOf(0)
    var thumbWidth by mutableIntStateOf(0)
    var isDragging by mutableStateOf(false)
    var isRtl = false

    private var rawOffset by mutableFloatStateOf(0f)
    private var pressOffset by mutableFloatStateOf(0f)

    val coercedValueAsFraction: Float
        get() = fraction(
            start = valueRange.start,
            end = valueRange.endInclusive,
            position = value.coerceIn(valueRange.start, valueRange.endInclusive),
        )

    fun isOnFirstOrLastTick(fraction: Float): Boolean =
        fraction == tickFractions.firstOrNull() || fraction == tickFractions.lastOrNull()

    /** Coerces [newValue] into [valueRange] and, with steps, moves it to the closest one. */
    fun snapToTick(newValue: Float): Float {
        val coerced = newValue.coerceIn(valueRange.start, valueRange.endInclusive)
        if (tickFractions.isEmpty()) return coerced

        val start = valueRange.start.toDouble()
        val end = valueRange.endInclusive.toDouble()
        val lastIndex = tickFractions.lastIndex
        var closestValue = coerced
        var minDistance = Float.POSITIVE_INFINITY

        for (index in tickFractions.indices) {
            val tickValue = (start + (end - start) * index / lastIndex).toFloat()
            val distance = abs(tickValue - coerced)
            if (distance < minDistance) {
                minDistance = distance
                closestValue = tickValue
            }
        }
        return closestValue
    }

    fun onPress(position: Offset) {
        val x = if (isRtl) totalWidth - position.x else position.x
        pressOffset = x - rawOffset
    }

    fun dispatchRawDelta(
        delta: Float,
        onValueChange: (Float) -> Unit,
    ) {
        val maxPx = max(totalWidth - thumbWidth / 2f, 0f)
        val minPx = min(thumbWidth / 2f, maxPx)

        rawOffset += delta + pressOffset
        pressOffset = 0f

        val offsetInTrack = rawOffset.coerceIn(minPx, maxPx)
        val newValue = snapToTick(
            lerp(valueRange.start, valueRange.endInclusive, fraction(minPx, maxPx, offsetInTrack))
        )
        if (newValue != value) {
            onValueChange(newValue)
        }
    }

    private fun fraction(
        start: Float,
        end: Float,
        position: Float,
    ): Float = (if (end - start == 0f) 0f else (position - start) / (end - start)).coerceIn(0f, 1f)
}

private enum class SliderComponent {
    THUMB,
    TRACK,
}

private val SliderKeys = setOf(
    Key.DirectionLeft,
    Key.NumPadDirectionLeft,
    Key.DirectionRight,
    Key.NumPadDirectionRight,
    Key.MoveHome,
    Key.NumPadMoveHome,
    Key.MoveEnd,
    Key.NumPadMoveEnd,
    Key.PageUp,
    Key.NumPadPageUp,
    Key.PageDown,
    Key.NumPadPageDown,
)

private val TrackHeight = 16.dp
private val TrackInsideCornerSize = 2.dp
private val ThumbWidth = 4.dp
private val ThumbHeight = 44.dp
private val ThumbTrackGapSize = 6.dp
private val StopIndicatorSize = 4.dp
private val TickSize = 4.dp
private val HorizontalSemanticsPadding = 10.dp

private const val DEFAULT_KEY_STEP_COUNT = 100
private const val PAGE_STEP_DIVISOR = 10
private const val MAX_PAGE_STEPS = 10

@PreviewWithTest
@Composable
internal fun SliderLightPreview() {
    KepkoTheme(palette = LIGHT) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun SliderDarkPreview() {
    KepkoTheme(palette = DARK) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun SliderBlackPreview() {
    KepkoTheme(palette = BLACK) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun SliderSolarizedLightPreview() {
    KepkoTheme(palette = SOLARIZED_LIGHT) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun SliderSolarizedDarkPreview() {
    KepkoTheme(palette = SOLARIZED_DARK) { PreviewContent() }
}

@Composable
private fun PreviewContent() {
    val values = arrayOf(0, 25, 50, 75, 100)
    val enabled = arrayOf(true, false)

    Column(
        modifier = Modifier.background(KepkoTheme.colors.foreground)
    ) {
        values.forEach { value ->
            enabled.forEach { isEnabled ->
                Column(
                    modifier = Modifier.padding(16.dp),
                ) {
                    Slider(
                        value = value / 100f,
                        onValueChange = {},
                        steps = 5,
                        enabled = isEnabled,
                    )
                }
                HorizontalDivider(thickness = 1.dp)
            }
        }
    }
}
