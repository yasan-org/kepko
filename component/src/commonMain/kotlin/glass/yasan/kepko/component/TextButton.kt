package glass.yasan.kepko.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import glass.yasan.kepko.foundation.color.minimumInteractiveComponentSize
import glass.yasan.kepko.foundation.indication.ripple
import glass.yasan.kepko.foundation.color.getSemanticColors
import glass.yasan.kepko.foundation.theme.KepkoTheme
import glass.yasan.kepko.foundation.typography.LocalTextStyle

@Composable
public fun TextButton(
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    colors: TextButtonColors = TextButtonDefaults.colors(),
    enabled: Boolean = true,
    shape: Shape = KepkoTheme.shapes.extraLarge,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = TextButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
) {
    val containerColor = if (enabled) colors.containerColor else colors.disabledContainerColor
    val contentColor = if (enabled) colors.contentColor else colors.disabledContentColor

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
    ) {
        val textStyle = LocalTextStyle.current.merge(ButtonPrimitiveDefaults.textStyle)

        CompositionLocalProvider(LocalTextStyle provides textStyle) {
            Row(
                modifier = Modifier
                    .defaultMinSize(
                        minWidth = ButtonPrimitiveDefaults.MinWidth,
                        minHeight = ButtonPrimitiveDefaults.MinHeight,
                    )
                    .padding(contentPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

@PreviewWithTest
@Composable
internal fun TextButtonLightPreview() {
    KepkoTheme(palette = LIGHT) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun TextButtonDarkPreview() {
    KepkoTheme(palette = DARK) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun TextButtonBlackPreview() {
    KepkoTheme(palette = BLACK) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun TextButtonSolarizedLightPreview() {
    KepkoTheme(palette = SOLARIZED_LIGHT) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun TextButtonSolarizedDarkPreview() {
    KepkoTheme(palette = SOLARIZED_DARK) { PreviewContent() }
}

@Composable
private fun PreviewContent() {
    val contentColors = KepkoTheme.colors.getSemanticColors() +
            KepkoTheme.colors.content

    Column(
        modifier = Modifier.background(KepkoTheme.colors.foreground)
    ) {
        contentColors.forEach { contentColor ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(
                    vertical = 2.dp,
                    horizontal = 4.dp,
                ),
            ) {
                TextButton(
                    onClick = {},
                    colors = TextButtonDefaults.colors(contentColor = contentColor),
                    content = {
                        Text(
                            text = "TextButton",
                            maxLines = 1,
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = {},
                    enabled = false,
                    colors = TextButtonDefaults.colors(contentColor = contentColor),
                    content = {
                        Text(
                            text = "TextButton",
                            maxLines = 1,
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
