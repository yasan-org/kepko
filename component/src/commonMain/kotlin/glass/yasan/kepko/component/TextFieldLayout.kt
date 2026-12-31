package glass.yasan.kepko.component

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.util.lerp
import glass.yasan.kepko.foundation.color.LocalMinimumInteractiveComponentSize
import glass.yasan.kepko.foundation.color.minimumInteractiveComponentSize
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
internal fun TextFieldLayout(
    slots: TextFieldSlots,
    visualText: String,
    singleLine: Boolean,
    animation: TextFieldAnimation,
    contentPadding: PaddingValues,
    outlined: Boolean,
    onLabelMeasured: (Size) -> Unit,
) {
    val iconPadding = horizontalIconPadding()
    val labelHalfHeight = minimizedLabelHalfHeight()
    val measurePolicy = remember(singleLine, animation, contentPadding, outlined, iconPadding, labelHalfHeight) {
        if (outlined) {
            OutlinedTextFieldMeasurePolicy(onLabelMeasured, singleLine, animation, contentPadding, iconPadding)
        } else {
            FilledTextFieldMeasurePolicy(singleLine, animation, contentPadding, labelHalfHeight)
        }
    }
    val layoutDirection = LocalLayoutDirection.current
    val startPadding = (contentPadding.calculateStartPadding(layoutDirection) - iconPadding(slots.leading, iconPadding))
        .coerceAtLeast(0.dp)
    val endPadding = (contentPadding.calculateEndPadding(layoutDirection) - iconPadding(slots.trailing, iconPadding))
        .coerceAtLeast(0.dp)
    val textPadding = Modifier
        .heightIn(min = MinTextLineHeight)
        .wrapContentHeight()
        .padding(
            start = if (slots.prefix == null) startPadding else 0.dp,
            end = if (slots.suffix == null) endPadding else 0.dp,
        )
    val label: @Composable () -> Unit = {
        slots.label?.let { label ->
            Box(
                modifier = Modifier
                    .layoutId(LABEL_ID)
                    .labelMinHeight { lerp(MinTextLineHeight, MinMinimizedLabelLineHeight, animation.labelProgress()) }
                    .wrapContentHeight()
                    .then(if (outlined) Modifier else Modifier.padding(start = startPadding, end = endPadding)),
            ) { label() }
        }
    }

    Layout(
        content = {
            slots.container()
            slots.leading?.let { IconSlot(LEADING_ID, it) }
            slots.trailing?.let { IconSlot(TRAILING_ID, it) }
            slots.prefix?.let { AffixSlot(PREFIX_ID, start = startPadding, end = AffixTextPadding, content = it) }
            slots.suffix?.let { AffixSlot(SUFFIX_ID, start = AffixTextPadding, end = endPadding, content = it) }
            if (!outlined) label()
            slots.placeholder?.invoke(Modifier.layoutId(PLACEHOLDER_ID).then(textPadding))
            Box(
                modifier = Modifier
                    .layoutId(TEXT_FIELD_ID)
                    .visualTextSemantics(visualText, hasAffix = slots.prefix != null || slots.suffix != null)
                    .then(textPadding),
                propagateMinConstraints = true,
            ) { slots.textField() }
            if (outlined) label()
        },
        measurePolicy = measurePolicy,
    )
}

@Composable
private fun IconSlot(id: String, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.layoutId(id).minimumInteractiveComponentSize(),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun AffixSlot(id: String, start: Dp, end: Dp, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .layoutId(id)
            .heightIn(min = MinTextLineHeight)
            .wrapContentHeight()
            .padding(start = start, end = end),
    ) { content() }
}

private fun iconPadding(icon: Any?, iconPadding: Dp): Dp = if (icon != null) iconPadding else 0.dp

@Composable
private fun horizontalIconPadding(): Dp {
    val interactiveSize = LocalMinimumInteractiveComponentSize.current.let { if (it.isUnspecified) 0.dp else it }
    return ((interactiveSize - IconSize) / 2).coerceAtLeast(0.dp)
}

private fun Modifier.labelMinHeight(minHeight: () -> Dp): Modifier =
    layout { measurable, constraints ->
        val resolvedMinHeight = constraints.constrainHeight(minHeight().roundToPx())
        val placeable = measurable.measure(constraints.copy(minHeight = resolvedMinHeight))
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

private fun Modifier.visualTextSemantics(visualText: String, hasAffix: Boolean): Modifier =
    if (hasAffix && visualText.isNotEmpty()) {
        semantics { text = AnnotatedString(visualText) }
    } else {
        this
    }

/** The parts of a text field after measuring, shared by both layouts. */
private class Measured(
    val leading: Placeable?,
    val trailing: Placeable?,
    val prefix: Placeable?,
    val suffix: Placeable?,
) {
    val occupiedWidth: Int get() = leading.widthOrZero + trailing.widthOrZero + prefix.widthOrZero + suffix.widthOrZero
    val sideHeight: Int get() = max(leading.heightOrZero, trailing.heightOrZero)
    val affixHeight: Int get() = max(prefix.heightOrZero, suffix.heightOrZero)
}

private fun List<Measurable>.find(id: String): Measurable? = firstOrNull { it.layoutId == id }

private fun measureSides(measurables: List<Measurable>, loose: Constraints): Measured {
    var occupied = 0
    fun measure(id: String): Placeable? =
        measurables.find(id)?.measure(loose.offset(horizontal = -occupied))?.also { occupied += it.width }

    val leading = measure(LEADING_ID)
    val trailing = measure(TRAILING_ID)
    val prefix = measure(PREFIX_ID)
    val suffix = measure(SUFFIX_ID)
    return Measured(leading, trailing, prefix, suffix)
}

private fun List<Measurable>.measureContainer(width: Int, height: Int): Placeable =
    first { it.layoutId == CONTAINER_ID }.measure(
        Constraints(
            minWidth = if (width != Constraints.Infinity) width else 0,
            maxWidth = width,
            minHeight = if (height != Constraints.Infinity) height else 0,
            maxHeight = height,
        ),
    )

/** Places everything but the label and the container, which differ between the layouts. */
private fun Placeable.PlacementScope.placeRow(
    width: Int,
    height: Int,
    sides: Measured,
    text: Placeable,
    placeholder: Placeable?,
    animation: TextFieldAnimation,
    verticalPosition: (Placeable) -> Int,
) {
    val leading = sides.leading
    val trailing = sides.trailing
    val textX = leading.widthOrZero + sides.prefix.widthOrZero

    leading?.placeRelative(0, Alignment.CenterVertically.align(leading.height, height))
    sides.prefix?.let {
        it.placeRelativeWithLayer(leading.widthOrZero, verticalPosition(it)) { alpha = animation.affixAlpha() }
    }
    text.placeRelative(textX, verticalPosition(text))
    placeholder?.placeRelativeWithLayer(textX, verticalPosition(placeholder)) {
        alpha = animation.placeholderAlpha()
    }
    sides.suffix?.let {
        it.placeRelativeWithLayer(width - trailing.widthOrZero - it.width, verticalPosition(it)) {
            alpha = animation.affixAlpha()
        }
    }
    trailing?.placeRelative(width - trailing.width, Alignment.CenterVertically.align(trailing.height, height))
}

private class FilledTextFieldMeasurePolicy(
    private val singleLine: Boolean,
    private val animation: TextFieldAnimation,
    private val paddingValues: PaddingValues,
    private val minimizedLabelHalfHeight: Dp,
) : MeasurePolicy {

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val labelProgress = animation.labelProgress()
        val topPadding = paddingValues.calculateTopPadding().roundToPx()
        val bottomPadding = paddingValues.calculateBottomPadding().roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val sides = measureSides(measurables, loose)
        val occupied = sides.occupiedWidth

        val label = measurables.find(LABEL_ID)
            ?.measure(loose.offset(vertical = -bottomPadding, horizontal = -occupied))
        val textConstraints = constraints.copy(minHeight = 0).offset(
            vertical = -topPadding - label.heightOrZero - bottomPadding,
            horizontal = -occupied,
        )
        val text = measurables.first { it.layoutId == TEXT_FIELD_ID }.measure(textConstraints)
        val placeholder = measurables.find(PLACEHOLDER_ID)?.measure(textConstraints.copy(minWidth = 0))

        val affixWidth = sides.prefix.widthOrZero + sides.suffix.widthOrZero
        val middleWidth = maxOf(text.width + affixWidth, placeholder.widthOrZero + affixWidth, label.widthOrZero)
        val width = constraints.constrainWidth(sides.leading.widthOrZero + middleWidth + sides.trailing.widthOrZero)
        val height = constraints.constrainHeight(
            max(sides.sideHeight, middleHeight(sides, text, placeholder, label, labelProgress)),
        )
        val container = measurables.measureContainer(width, height)

        val labelPosition = label?.let { labelPosition(it, width, height, sides, topPadding, labelProgress) }

        return layout(width, height) {
            container.place(0, 0)
            if (label != null && labelPosition != null) label.place(labelPosition)
            placeRow(width, height, sides, text, placeholder, animation) { placeable ->
                when {
                    label != null -> topPadding + label.height
                    singleLine -> Alignment.CenterVertically.align(placeable.height, height)
                    else -> topPadding
                }
            }
        }
    }

    private fun MeasureScope.middleHeight(
        sides: Measured,
        text: Placeable,
        placeholder: Placeable?,
        label: Placeable?,
        labelProgress: Float,
    ): Int {
        val labelHeight = label.heightOrZero
        val verticalPadding = (paddingValues.calculateTopPadding() + paddingValues.calculateBottomPadding()).roundToPx()
        val inputHeight = maxOf(
            text.height,
            placeholder.heightOrZero,
            sides.affixHeight,
            lerp(labelHeight, 0, labelProgress),
        )
        val minimizedLabelHeight = if (labelHeight > 0) {
            max(
                (minimizedLabelHalfHeight * 2).roundToPx(),
                lerp(0, labelHeight, EmphasizedAccelerateEasing.transform(labelProgress)),
            )
        } else {
            0
        }
        return verticalPadding + minimizedLabelHeight + inputHeight
    }

    private fun MeasureScope.labelPosition(
        label: Placeable,
        width: Int,
        height: Int,
        sides: Measured,
        topPadding: Int,
        labelProgress: Float,
    ): IntOffset {
        val startY = if (singleLine) {
            Alignment.CenterVertically.align(label.height, height)
        } else {
            topPadding + minimizedLabelHalfHeight.roundToPx()
        }
        val iconsWidth = sides.leading.widthOrZero + sides.trailing.widthOrZero
        val leftIcon = if (layoutDirection == LayoutDirection.Ltr) sides.leading else sides.trailing
        val x = Alignment.Start.align(label.width, width - iconsWidth, layoutDirection) + leftIcon.widthOrZero
        return IntOffset(x, lerp(startY, topPadding, labelProgress))
    }
}

private class OutlinedTextFieldMeasurePolicy(
    private val onLabelMeasured: (Size) -> Unit,
    private val singleLine: Boolean,
    private val animation: TextFieldAnimation,
    private val paddingValues: PaddingValues,
    private val horizontalIconPadding: Dp,
) : MeasurePolicy {

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val labelProgress = animation.labelProgress()
        val bottomPadding = paddingValues.calculateBottomPadding().roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val sides = measureSides(measurables, loose)
        val occupied = sides.occupiedWidth

        val horizontalPadding = paddingValues.calculateLeftPadding(layoutDirection).roundToPx() +
            paddingValues.calculateRightPadding(layoutDirection).roundToPx()
        val labelOffset = lerp(occupied + horizontalPadding, horizontalPadding, labelProgress)
        val label = measurables.find(LABEL_ID)
            ?.measure(loose.offset(horizontal = -labelOffset, vertical = -bottomPadding))
        onLabelMeasured(label?.let { Size(it.width.toFloat(), it.height.toFloat()) } ?: Size.Zero)

        val topPadding = max(label.heightOrZero / 2, paddingValues.calculateTopPadding().roundToPx())
        val textConstraints = constraints
            .offset(horizontal = -occupied, vertical = -bottomPadding - topPadding)
            .copy(minHeight = 0)
        val text = measurables.first { it.layoutId == TEXT_FIELD_ID }.measure(textConstraints)
        val placeholder = measurables.find(PLACEHOLDER_ID)?.measure(textConstraints.copy(minWidth = 0))

        val width = width(sides, text, placeholder, label, constraints, labelProgress)
        val height = height(sides, text, placeholder, label, constraints, labelProgress)
        val container = measurables.measureContainer(width, height)

        val contentTop = paddingValues.calculateTopPadding().roundToPx()
        val labelPosition = label?.let { labelPosition(it, width, height, sides, contentTop, labelProgress) }

        return layout(width, height) {
            container.place(0, 0)
            if (label != null && labelPosition != null) label.place(labelPosition)
            placeRow(width, height, sides, text, placeholder, animation) { placeable ->
                val default = if (singleLine) Alignment.CenterVertically.align(placeable.height, height) else contentTop
                max(default, label.heightOrZero / 2)
            }
        }
    }

    private fun MeasureScope.width(
        sides: Measured,
        text: Placeable,
        placeholder: Placeable?,
        label: Placeable?,
        constraints: Constraints,
        labelProgress: Float,
    ): Int {
        val affixWidth = sides.prefix.widthOrZero + sides.suffix.widthOrZero
        val middleWidth = maxOf(
            text.width + affixWidth,
            placeholder.widthOrZero + affixWidth,
            lerp(label.widthOrZero, 0, labelProgress),
        )
        val wrappedWidth = sides.leading.widthOrZero + middleWidth + sides.trailing.widthOrZero
        val labelPadding = (
            paddingValues.calculateLeftPadding(LayoutDirection.Ltr) +
                paddingValues.calculateRightPadding(LayoutDirection.Ltr)
            ).toPx()
        val minimizedLabelWidth = ((label.widthOrZero + labelPadding) * labelProgress).roundToInt()
        return constraints.constrainWidth(max(wrappedWidth, minimizedLabelWidth))
    }

    private fun MeasureScope.height(
        sides: Measured,
        text: Placeable,
        placeholder: Placeable?,
        label: Placeable?,
        constraints: Constraints,
        labelProgress: Float,
    ): Int {
        val labelHeight = label.heightOrZero
        val inputHeight = maxOf(
            text.height,
            placeholder.heightOrZero,
            sides.affixHeight,
            lerp(labelHeight, 0, labelProgress),
        )
        val topPadding = paddingValues.calculateTopPadding().toPx()
        val actualTopPadding = lerp(topPadding, max(topPadding, labelHeight / 2f), labelProgress)
        val bottomPadding = paddingValues.calculateBottomPadding().toPx()
        val middleHeight = (actualTopPadding + inputHeight + bottomPadding).roundToInt()
        return constraints.constrainHeight(max(sides.sideHeight, middleHeight))
    }

    private fun MeasureScope.labelPosition(
        label: Placeable,
        width: Int,
        height: Int,
        sides: Measured,
        contentTop: Int,
        labelProgress: Float,
    ): IntOffset {
        val startY = if (singleLine) Alignment.CenterVertically.align(label.height, height) else contentTop
        val y = lerp(startY, -(label.height / 2), labelProgress)

        val iconPadding = horizontalIconPadding.toPx()
        val startPadding = paddingValues.calculateStartPadding(layoutDirection).toPx()
        val endPadding = paddingValues.calculateEndPadding(layoutDirection).toPx()
        val leadingPlusPadding = sides.leading?.let { it.width + (startPadding - iconPadding).coerceAtLeast(0f) }
            ?: startPadding
        val trailingPlusPadding = sides.trailing?.let { it.width + (endPadding - iconPadding).coerceAtLeast(0f) }
            ?: endPadding
        val isLtr = layoutDirection == LayoutDirection.Ltr
        val expandedX = Alignment.Start.align(
            size = label.width,
            space = width - (leadingPlusPadding + trailingPlusPadding).roundToInt(),
            layoutDirection = layoutDirection,
        ) + if (isLtr) leadingPlusPadding else trailingPlusPadding
        val minimizedX = Alignment.Start.align(
            size = label.width,
            space = width - (startPadding + endPadding).roundToInt(),
            layoutDirection = layoutDirection,
        ) + if (isLtr) startPadding else endPadding

        return IntOffset(lerp(expandedX, minimizedX, labelProgress).roundToInt(), y)
    }
}

private val Placeable?.widthOrZero: Int get() = this?.width ?: 0
private val Placeable?.heightOrZero: Int get() = this?.height ?: 0

private val EmphasizedAccelerateEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

private val IconSize = 24.dp
private val MinTextLineHeight = 24.dp
private val MinMinimizedLabelLineHeight = 16.dp
private val AffixTextPadding = 2.dp

internal const val CONTAINER_ID = "Container"
private const val TEXT_FIELD_ID = "TextField"
private const val PLACEHOLDER_ID = "Hint"
private const val LABEL_ID = "Label"
private const val LEADING_ID = "Leading"
private const val TRAILING_ID = "Trailing"
private const val PREFIX_ID = "Prefix"
private const val SUFFIX_ID = "Suffix"
