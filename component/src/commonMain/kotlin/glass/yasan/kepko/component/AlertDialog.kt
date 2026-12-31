package glass.yasan.kepko.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import glass.yasan.kepko.foundation.color.LocalContentColor
import glass.yasan.kepko.foundation.color.LocalMinimumInteractiveComponentSize
import glass.yasan.kepko.foundation.typography.LocalTextStyle
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.DialogProperties
import glass.yasan.kepko.foundation.annotation.ExperimentalKepkoApi
import glass.yasan.kepko.foundation.border.border
import glass.yasan.kepko.foundation.theme.KepkoTheme

@ExperimentalKepkoApi
@Composable
public fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButtonText: String,
    onConfirmClick: () -> Unit,
    modifier: Modifier = Modifier,
    dismissButtonText: String? = null,
    onDismissClick: (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: String? = null,
    text: String? = null,
    shape: Shape = AlertDialogDefaults.shape,
    colors: AlertDialogColors = AlertDialogDefaults.colors(),
    border: Brush = AlertDialogDefaults.border,
    borderThickness: Dp = AlertDialogDefaults.BorderThickness,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    properties: DialogProperties = DialogProperties(),
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            Button(
                text = confirmButtonText,
                onClick = onConfirmClick,
                containerColor = colors.confirmButtonContainerColor,
                fillWidth = false,
            )
        },
        modifier = modifier,
        dismissButton = dismissButtonText?.let { buttonText ->
            {
                Button(
                    text = buttonText,
                    onClick = onDismissClick ?: onDismissRequest,
                    fillWidth = false,
                )
            }
        },
        icon = icon,
        title = title?.let { titleText ->
            {
                Text(text = titleText)
            }
        },
        text = text?.let { bodyText ->
            {
                Text(text = bodyText)
            }
        },
        shape = shape,
        colors = colors,
        border = border,
        borderThickness = borderThickness,
        tonalElevation = tonalElevation,
        properties = properties,
    )
}

@ExperimentalKepkoApi
@Composable
public fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    shape: Shape = AlertDialogDefaults.shape,
    colors: AlertDialogColors = AlertDialogDefaults.colors(),
    border: Brush = AlertDialogDefaults.border,
    borderThickness: Dp = AlertDialogDefaults.BorderThickness,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    properties: DialogProperties = DialogProperties(),
) {
    val outlinedModifier = modifier.border(
        brush = border,
        shape = shape,
        width = borderThickness,
    )

    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = outlinedModifier,
        properties = properties,
    ) {
        Surface(
            shape = shape,
            color = colors.containerColor,
            tonalElevation = tonalElevation,
        ) {
            Column(modifier = Modifier.padding(DialogPadding)) {
                icon?.let {
                    DialogSlot(
                        color = colors.iconContentColor,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Box(modifier = Modifier.padding(bottom = DialogSlotSpacing)) { it() }
                    }
                }
                title?.let {
                    DialogSlot(
                        color = colors.titleContentColor,
                        textStyle = KepkoTheme.typography.headlineSmall,
                        modifier = Modifier.align(if (icon == null) Alignment.Start else Alignment.CenterHorizontally),
                    ) {
                        Box(modifier = Modifier.padding(bottom = DialogSlotSpacing)) { it() }
                    }
                }
                text?.let {
                    DialogSlot(
                        color = colors.textContentColor,
                        textStyle = KepkoTheme.typography.bodyMedium,
                        modifier = Modifier.weight(weight = 1f, fill = false).align(Alignment.Start),
                    ) {
                        Box(modifier = Modifier.padding(bottom = DialogPadding)) { it() }
                    }
                }
                DialogSlot(
                    color = LocalContentColor.current,
                    textStyle = KepkoTheme.typography.labelLarge,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    DialogButtons(confirmButton = confirmButton, dismissButton = dismissButton)
                }
            }
        }
    }
}

@Composable
private fun DialogSlot(
    color: Color,
    modifier: Modifier,
    textStyle: TextStyle? = null,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalContentColor provides color,
        LocalTextStyle provides LocalTextStyle.current.merge(textStyle),
    ) {
        Box(modifier = modifier) { content() }
    }
}

/**
 * Lays the buttons out from the end, wrapping onto more rows when they do not fit, with the confirm button last.
 */
@Composable
private fun DialogButtons(
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)?,
) {
    val layoutDirection = LocalLayoutDirection.current
    val flipped = if (layoutDirection == LayoutDirection.Ltr) LayoutDirection.Rtl else LayoutDirection.Ltr
    val touchTargetPadding = LocalMinimumInteractiveComponentSize.current.takeOrElse { 0.dp } -
        ButtonPrimitiveDefaults.MinHeight
    val rowSpacing = (DialogButtonSpacing - touchTargetPadding).coerceIn(0.dp, DialogButtonSpacing)

    CompositionLocalProvider(LocalLayoutDirection provides flipped) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(DialogButtonSpacing),
            verticalArrangement = Arrangement.spacedBy(rowSpacing),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                confirmButton()
                dismissButton?.invoke()
            }
        }
    }
}

private val DialogPadding = 24.dp
private val DialogSlotSpacing = 16.dp
private val DialogButtonSpacing = 8.dp
