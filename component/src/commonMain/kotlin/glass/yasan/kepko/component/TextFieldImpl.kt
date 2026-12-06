package glass.yasan.kepko.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActionScope
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState as InputTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import glass.yasan.kepko.foundation.color.ProvideLocalContentColor
import glass.yasan.kepko.foundation.theme.KepkoTheme
import glass.yasan.kepko.strings.Strings

internal class TextFieldStatus(
    val enabled: Boolean,
    val readOnly: Boolean,
    val isError: Boolean,
)

internal class TextFieldDecorations(
    val label: String?,
    val placeholder: @Composable (() -> Unit)?,
    val leadingIcon: @Composable (() -> Unit)?,
    val trailingIcon: @Composable (() -> Unit)?,
    val prefix: @Composable (() -> Unit)?,
    val suffix: @Composable (() -> Unit)?,
)

internal class TextFieldLines(
    val singleLine: Boolean,
    val maxLines: Int,
    val minLines: Int,
)

@Composable
internal fun TextFieldImpl(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    state: TextFieldStatus,
    decorations: TextFieldDecorations,
    lines: TextFieldLines,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    textStyle: TextStyle,
    shape: Shape,
    colors: TextFieldColors,
    interactionSource: MutableInteractionSource?,
    outlined: Boolean,
) {
    val fieldState = rememberValueTextFieldState(value = value, onValueChange = onValueChange)
    val keyboardActionHandler = rememberKeyboardActionHandler(
        keyboardActions = keyboardActions,
        keyboardOptions = keyboardOptions,
    )
    val lineLimits = remember(lines.singleLine, lines.minLines, lines.maxLines) {
        if (lines.singleLine) {
            TextFieldLineLimits.SingleLine
        } else {
            TextFieldLineLimits.MultiLine(
                minHeightInLines = lines.minLines,
                maxHeightInLines = lines.maxLines,
            )
        }
    }

    TextFieldImpl(
        state = fieldState,
        modifier = modifier,
        stateStatus = state,
        decorations = decorations,
        inputTransformation = null,
        outputTransformation = null,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = keyboardActionHandler,
        lineLimits = lineLimits,
        textStyle = textStyle,
        shape = shape,
        colors = colors,
        interactionSource = interactionSource,
        outlined = outlined,
    )
}

private class ValueTextFieldBridge(initialValue: String) {
    val state = InputTextFieldState(initialText = initialValue)
    var lastValue: String = initialValue
    var lastNotifiedText: String? = null
    var pendingNotification: String? = null
    var pendingSync: String? = null
}

/**
 * Keeps a [TextFieldState] in sync with a value/onValueChange text field.
 */
@Composable
private fun rememberValueTextFieldState(
    value: String,
    onValueChange: (String) -> Unit,
): InputTextFieldState {
    val bridge = remember { ValueTextFieldBridge(initialValue = value) }
    val state = bridge.state
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val stateText = state.text.toString()

    if (value != bridge.lastValue) {
        bridge.lastValue = value
        bridge.pendingNotification = null
        bridge.pendingSync = value
    } else if (stateText != value && stateText != bridge.lastNotifiedText) {
        bridge.pendingNotification = stateText
    }

    SideEffect {
        val sync = bridge.pendingSync
        bridge.pendingSync = null
        if (sync != null) {
            if (state.text.toString() != sync) {
                state.setTextAndPlaceCursorAtEnd(sync)
            }
        } else {
            val notification = bridge.pendingNotification
            bridge.pendingNotification = null
            if (notification != null) {
                bridge.lastNotifiedText = notification
                currentOnValueChange(notification)
            }
        }
    }

    return state
}

@Composable
private fun rememberKeyboardActionHandler(
    keyboardActions: KeyboardActions,
    keyboardOptions: KeyboardOptions,
): KeyboardActionHandler {
    val currentKeyboardActions = rememberUpdatedState(keyboardActions)
    val imeAction = keyboardOptions.imeAction

    return remember(imeAction) {
        KeyboardActionHandler { performDefaultAction ->
            val scope = object : KeyboardActionScope {
                override fun defaultKeyboardAction(imeAction: ImeAction) {
                    performDefaultAction()
                }
            }
            val actions = currentKeyboardActions.value
            val action = when (imeAction) {
                ImeAction.Done -> actions.onDone
                ImeAction.Go -> actions.onGo
                ImeAction.Next -> actions.onNext
                ImeAction.Previous -> actions.onPrevious
                ImeAction.Search -> actions.onSearch
                ImeAction.Send -> actions.onSend
                else -> null
            }
            if (action != null) action(scope) else performDefaultAction()
        }
    }
}

@Composable
internal fun TextFieldImpl(
    state: InputTextFieldState,
    modifier: Modifier,
    stateStatus: TextFieldStatus,
    decorations: TextFieldDecorations,
    inputTransformation: InputTransformation?,
    outputTransformation: OutputTransformation?,
    keyboardOptions: KeyboardOptions,
    onKeyboardAction: KeyboardActionHandler?,
    lineLimits: TextFieldLineLimits,
    textStyle: TextStyle,
    shape: Shape,
    colors: TextFieldColors,
    interactionSource: MutableInteractionSource?,
    outlined: Boolean,
) {
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val focused by resolvedInteractionSource.collectIsFocusedAsState()
    val textColor = textStyle.color.takeOrElse { colors.textColor(stateStatus.enabled, stateStatus.isError, focused) }
    val singleLine = lineLimits == TextFieldLineLimits.SingleLine
    val visualText = state.text.toString()

    ProvideLocalContentColor(color = textColor) {
        BasicTextField(
            state = state,
            modifier = modifier
                .then(if (outlined && decorations.label != null) Modifier.labelCutoutPadding() else Modifier)
                .errorSemantics(isError = stateStatus.isError, message = Strings.invalidInput)
                .defaultMinSize(minWidth = TextFieldMinWidth, minHeight = TextFieldMinHeight),
            enabled = stateStatus.enabled,
            readOnly = stateStatus.readOnly,
            inputTransformation = inputTransformation,
            textStyle = textStyle.merge(TextStyle(color = textColor)),
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            lineLimits = lineLimits,
            interactionSource = resolvedInteractionSource,
            cursorBrush = SolidColor(colors.cursorColor(stateStatus.isError)),
            outputTransformation = outputTransformation,
            decorator = TextFieldDecorator { innerTextField ->
                TextFieldDecorationBox(
                    visualText = visualText,
                    innerTextField = innerTextField,
                    decorations = decorations,
                    singleLine = singleLine,
                    state = stateStatus,
                    focused = focused,
                    colors = colors,
                    outlined = outlined,
                    container = {
                        TextFieldContainer(stateStatus, resolvedInteractionSource, colors, shape, outlined)
                    },
                )
            },
        )
    }
}

@Composable
private fun TextFieldContainer(
    state: TextFieldStatus,
    interactionSource: InteractionSource,
    colors: TextFieldColors,
    shape: Shape,
    outlined: Boolean,
) {
    if (outlined) {
        OutlinedContainer(state, interactionSource, colors, shape)
    } else {
        FilledContainer(state, interactionSource, colors, shape)
    }
}

@Composable
private fun FilledContainer(
    state: TextFieldStatus,
    interactionSource: InteractionSource,
    colors: TextFieldColors,
    shape: Shape,
) {
    val focused by interactionSource.collectIsFocusedAsState()
    val containerColor by animateColorAsState(
        targetValue = colors.containerColor(state.enabled, state.isError, focused),
        animationSpec = FastEffectsSpec(),
    )
    val indicator = animateIndicatorStroke(state, focused, colors)

    Box(
        modifier = Modifier
            .textFieldBackground(color = { containerColor }, shape = shape)
            .indicatorLine(stroke = { indicator }, shape = shape),
    )
}

@Composable
private fun OutlinedContainer(
    state: TextFieldStatus,
    interactionSource: InteractionSource,
    colors: TextFieldColors,
    shape: Shape,
) {
    val focused by interactionSource.collectIsFocusedAsState()
    val containerColor by animateColorAsState(
        targetValue = colors.containerColor(state.enabled, state.isError, focused),
        animationSpec = FastEffectsSpec(),
    )
    val indicator = animateIndicatorStroke(state, focused, colors)

    Box(
        modifier = Modifier
            .border(BorderStroke(indicator.width, indicator.color), shape)
            .textFieldBackground(color = { containerColor }, shape = shape),
    )
}

private class IndicatorStroke(val width: Dp, val color: Color)

@Composable
private fun animateIndicatorStroke(
    state: TextFieldStatus,
    focused: Boolean,
    colors: TextFieldColors,
): IndicatorStroke {
    val enabled = state.enabled
    val color by animateColorAsState(
        targetValue = colors.indicatorColor(enabled, state.isError, focused),
        animationSpec = if (enabled) FastEffectsSpec() else snap(),
    )
    val width by animateDpAsState(
        targetValue = if (focused && enabled) FocusedIndicatorThickness else UnfocusedIndicatorThickness,
        animationSpec = if (enabled) spring(FAST_SPATIAL_DAMPING, FAST_SPATIAL_STIFFNESS) else snap(),
    )

    return IndicatorStroke(width = width, color = color)
}

private fun Modifier.textFieldBackground(color: () -> Color, shape: Shape): Modifier =
    drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        onDrawBehind { drawOutline(outline, color = color()) }
    }

private fun Modifier.indicatorLine(stroke: () -> IndicatorStroke, shape: Shape): Modifier =
    drawWithCache {
        val shapePath = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
        onDrawWithContent {
            drawContent()
            val current = stroke()
            val line = Path().apply {
                addRect(Rect(0f, size.height - current.width.toPx(), size.width, size.height))
            }
            drawPath(path = line and shapePath, color = current.color)
        }
    }

private fun Modifier.errorSemantics(isError: Boolean, message: String): Modifier =
    if (isError) semantics { error(message) } else this

/**
 * Leaves room above an outlined text field for the half of the label that sits on its border.
 */
@Composable
private fun Modifier.labelCutoutPadding(): Modifier =
    semantics(mergeDescendants = true) {}.padding(top = minimizedLabelHalfHeight())

@Composable
internal fun minimizedLabelHalfHeight(): Dp =
    with(LocalDensity.current) { KepkoTheme.typography.bodySmall.lineHeight.toDp() / 2 }

@Suppress("FunctionName")
internal fun <T> FastEffectsSpec() = spring<T>(dampingRatio = 1f, stiffness = FAST_EFFECTS_STIFFNESS)

internal val TextFieldContentPadding = PaddingValues(all = 16.dp)
internal val TextFieldWithLabelContentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)

internal const val FAST_SPATIAL_DAMPING = 0.9f
internal const val FAST_SPATIAL_STIFFNESS = 1400f
internal const val FAST_EFFECTS_STIFFNESS = 3800f
internal const val SLOW_EFFECTS_STIFFNESS = 800f

private val TextFieldMinWidth = 280.dp
private val TextFieldMinHeight = 56.dp
private val FocusedIndicatorThickness = 2.dp
private val UnfocusedIndicatorThickness = 1.dp
