package glass.yasan.kepko.component

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.lerp
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import glass.yasan.kepko.foundation.color.LocalContentColor
import glass.yasan.kepko.foundation.typography.LocalTextStyle
import glass.yasan.kepko.resource.Fonts
import kotlin.math.roundToInt

internal class TextFieldSlots(
    val container: @Composable () -> Unit,
    val textField: @Composable () -> Unit,
    val label: @Composable (() -> Unit)?,
    val placeholder: @Composable ((Modifier) -> Unit)?,
    val leading: @Composable (() -> Unit)?,
    val trailing: @Composable (() -> Unit)?,
    val prefix: @Composable (() -> Unit)?,
    val suffix: @Composable (() -> Unit)?,
)

internal class TextFieldAnimation(
    val labelProgress: () -> Float,
    val placeholderAlpha: () -> Float,
    val affixAlpha: () -> Float,
)

@Composable
internal fun TextFieldDecorationBox(
    visualText: String,
    innerTextField: @Composable () -> Unit,
    decorations: TextFieldDecorations,
    singleLine: Boolean,
    state: TextFieldState,
    focused: Boolean,
    colors: TextFieldColors,
    outlined: Boolean,
    container: @Composable () -> Unit,
) {
    val phase = when {
        focused -> InputPhase.Focused
        visualText.isEmpty() -> InputPhase.UnfocusedEmpty
        else -> InputPhase.UnfocusedNotEmpty
    }
    val transition = updateTransition(phase, label = "TextFieldInputState")
    val hasLabel = decorations.label != null
    val labelProgress = if (hasLabel) transition.labelProgress() else null
    val placeholderAlpha = if (decorations.placeholder != null) transition.placeholderOpacity(hasLabel) else null
    val hasAffix = decorations.prefix != null || decorations.suffix != null
    val affixAlpha = if (hasAffix) transition.affixOpacity(hasLabel) else null
    val showPlaceholder by remember { derivedStateOf { (placeholderAlpha?.value ?: 0f) > 0f } }
    val showAffix by remember { derivedStateOf { (affixAlpha?.value ?: 0f) > 0f } }
    val bodyLarge = TextFieldTypography.bodyLarge

    fun color(resolve: TextFieldColors.(Boolean, Boolean, Boolean) -> Color): Color =
        colors.resolve(state.enabled, state.isError, focused)

    val labelColor = color(TextFieldColors::labelColor)
    val label: @Composable (() -> Unit)? = decorations.label?.let { text ->
        { DecoratedLabel(text = text, progress = labelProgress, color = labelColor, transition = transition) }
    }
    val placeholder: @Composable ((Modifier) -> Unit)? =
        decorations.placeholder.takeIf { visualText.isEmpty() && showPlaceholder }?.let { content ->
            { modifier ->
                Box(modifier) { Decoration(color(TextFieldColors::placeholderColor), bodyLarge, content) }
            }
        }
    val prefix = decorations.prefix.takeIf { showAffix }?.decorated(color(TextFieldColors::prefixColor), bodyLarge)
    val suffix = decorations.suffix.takeIf { showAffix }?.decorated(color(TextFieldColors::suffixColor), bodyLarge)
    val leading = decorations.leadingIcon?.decorated(color(TextFieldColors::leadingIconColor), null)
    val trailing = decorations.trailingIcon?.decorated(color(TextFieldColors::trailingIconColor), null)

    val animation = TextFieldAnimation(
        labelProgress = { labelProgress?.value ?: 1f },
        placeholderAlpha = { placeholderAlpha?.value ?: 0f },
        affixAlpha = { affixAlpha?.value ?: 0f },
    )
    val contentPadding = if (hasLabel && !outlined) TextFieldWithLabelContentPadding else TextFieldContentPadding
    val cutoutSize = remember { mutableStateOf(Size.Zero) }

    TextFieldLayout(
        slots = TextFieldSlots(
            container = { ContainerSlot(cutoutSize.takeIf { outlined }, contentPadding, container) },
            textField = innerTextField,
            label = label,
            placeholder = placeholder,
            leading = leading,
            trailing = trailing,
            prefix = prefix,
            suffix = suffix,
        ),
        visualText = visualText,
        singleLine = singleLine,
        animation = animation,
        contentPadding = contentPadding,
        outlined = outlined,
        onLabelMeasured = { size -> cutoutSize.value = size * animation.labelProgress() },
    )
}

@Composable
private fun ContainerSlot(
    cutoutSize: State<Size>?,
    contentPadding: PaddingValues,
    container: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .layoutId(CONTAINER_ID)
            .then(cutoutSize?.let { Modifier.outlineCutout(it::value, contentPadding) } ?: Modifier),
        propagateMinConstraints = true,
    ) { container() }
}

@Composable
private fun DecoratedLabel(
    text: String,
    progress: State<Float>?,
    color: Color,
    transition: Transition<InputPhase>,
) {
    val contentColor by transition.animateColor(
        transitionSpec = { FastEffectsSpec() },
        label = "LabelContentColor",
        targetValueByState = { color },
    )
    val textStyle = lerp(TextFieldTypography.bodyLarge, TextFieldTypography.bodySmall, progress?.value ?: 1f)

    Decoration(contentColor, textStyle) {
        Text(text = text, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Decoration(color: Color, textStyle: TextStyle?, content: @Composable () -> Unit) {
    val mergedStyle = LocalTextStyle.current.merge(textStyle)

    CompositionLocalProvider(
        LocalContentColor provides color,
        LocalTextStyle provides mergedStyle,
        content = content,
    )
}

private fun (@Composable () -> Unit).decorated(color: Color, textStyle: TextStyle?): @Composable () -> Unit =
    { Decoration(color, textStyle, this) }

/**
 * Stops the border from being drawn behind the label that sits on it.
 */
private fun Modifier.outlineCutout(labelSize: () -> Size, paddingValues: PaddingValues): Modifier =
    drawWithContent {
        val size = labelSize()
        if (size.width > 0f) {
            val innerPadding = OutlineCutoutPadding.toPx()
            val leftPadding = paddingValues.calculateLeftPadding(layoutDirection).toPx()
            val rightPadding = paddingValues.calculateRightPadding(layoutDirection).toPx()
            val labelStart = Alignment.Start.align(
                size = size.width.roundToInt(),
                space = (this.size.width - leftPadding - rightPadding).roundToInt(),
                layoutDirection = layoutDirection,
            ) + leftPadding
            val left = (labelStart - innerPadding).coerceAtLeast(0f)
            val right = (labelStart + size.width + innerPadding).coerceAtMost(this.size.width)
            clipRect(left, -size.height / 2, right, size.height / 2, ClipOp.Difference) {
                this@drawWithContent.drawContent()
            }
        } else {
            drawContent()
        }
    }

@Composable
private fun Transition<InputPhase>.labelProgress(): State<Float> =
    animateFloat(
        label = "LabelProgress",
        transitionSpec = { spring(FAST_SPATIAL_DAMPING, FAST_SPATIAL_STIFFNESS) },
    ) { if (it == InputPhase.UnfocusedEmpty) 0f else 1f }

@Composable
private fun Transition<InputPhase>.placeholderOpacity(hasLabel: Boolean): State<Float> =
    animateFloat(
        label = "PlaceholderOpacity",
        transitionSpec = {
            val appearing = InputPhase.UnfocusedEmpty isTransitioningTo InputPhase.Focused ||
                InputPhase.UnfocusedNotEmpty isTransitioningTo InputPhase.UnfocusedEmpty
            spring(dampingRatio = 1f, stiffness = if (appearing) SLOW_EFFECTS_STIFFNESS else FAST_EFFECTS_STIFFNESS)
        },
    ) {
        when (it) {
            InputPhase.Focused -> 1f
            InputPhase.UnfocusedEmpty -> if (hasLabel) 0f else 1f
            InputPhase.UnfocusedNotEmpty -> 0f
        }
    }

@Composable
private fun Transition<InputPhase>.affixOpacity(hasLabel: Boolean): State<Float> =
    animateFloat(
        label = "PrefixSuffixOpacity",
        transitionSpec = { FastEffectsSpec() },
    ) { if (it == InputPhase.UnfocusedEmpty && hasLabel) 0f else 1f }

private enum class InputPhase {
    Focused,
    UnfocusedEmpty,
    UnfocusedNotEmpty,
}

internal object TextFieldTypography {

    val MinimizedLabelLineHeight = 16.sp

    val bodyLarge: TextStyle
        @Composable get() = style(fontSize = 16, lineHeight = 24, letterSpacing = 0.5f)

    val bodySmall: TextStyle
        @Composable get() = style(fontSize = 12, lineHeight = 16, letterSpacing = 0.4f)

    @Composable
    private fun style(fontSize: Int, lineHeight: Int, letterSpacing: Float) = TextStyle(
        fontFamily = Fonts.rubikFontFamily(),
        fontWeight = FontWeight.Normal,
        fontSize = fontSize.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = letterSpacing.sp,
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None,
        ),
    )
}

private val OutlineCutoutPadding = 4.dp
