package glass.yasan.kepko.foundation.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import glass.yasan.kepko.foundation.color.Colors
import glass.yasan.kepko.foundation.color.LocalColors
import glass.yasan.kepko.foundation.color.LocalContentColor
import glass.yasan.kepko.foundation.dimension.Dimensions
import glass.yasan.kepko.foundation.dimension.LocalDimensions
import glass.yasan.kepko.foundation.indication.ripple
import glass.yasan.kepko.foundation.shape.LocalShapes
import glass.yasan.kepko.foundation.shape.Shapes
import glass.yasan.kepko.foundation.typography.LocalTextStyle
import glass.yasan.kepko.foundation.typography.LocalTypography
import glass.yasan.kepko.foundation.typography.Typography
import glass.yasan.kepko.foundation.typography.rubikTypography

@Composable
public fun KepkoTheme(
    palette: ColorPalette,
    grayscale: Boolean = false,
    dimensions: Dimensions = KepkoTheme.dimensions,
    shapes: Shapes = KepkoTheme.shapes,
    content: @Composable () -> Unit,
) {
    KepkoTheme(
        colors = Colors(palette = palette, grayscale = grayscale),
        dimensions = dimensions,
        shapes = shapes,
        content = content,
    )
}

@Composable
public fun KepkoTheme(
    isDark: Boolean = isSystemInDarkTheme(),
    grayscale: Boolean = false,
    dimensions: Dimensions = KepkoTheme.dimensions,
    shapes: Shapes = KepkoTheme.shapes,
    content: @Composable () -> Unit,
) {
    KepkoTheme(
        palette = if (isDark) ColorPalette.DARK else ColorPalette.LIGHT,
        grayscale = grayscale,
        dimensions = dimensions,
        shapes = shapes,
        content = content,
    )
}

@Composable
public fun KepkoTheme(
    colors: Colors,
    dimensions: Dimensions = KepkoTheme.dimensions,
    shapes: Shapes = KepkoTheme.shapes,
    content: @Composable () -> Unit,
) {
    val typography = rubikTypography()
    val selectionColors = remember(colors.content) {
        TextSelectionColors(
            handleColor = colors.content,
            backgroundColor = colors.content.copy(alpha = TEXT_SELECTION_BACKGROUND_ALPHA),
        )
    }

    CompositionLocalProvider(
        LocalColors provides colors,
        LocalDimensions provides dimensions,
        LocalShapes provides shapes,
        LocalTypography provides typography,
        LocalContentColor provides colors.content,
        LocalTextStyle provides LocalTextStyle.current.merge(typography.bodyLarge),
        LocalTextSelectionColors provides selectionColors,
        LocalIndication provides ripple(),
        content = content,
    )
}

private const val TEXT_SELECTION_BACKGROUND_ALPHA = 0.4f

public object KepkoTheme {

    public val colors: Colors
        @Composable
        @ReadOnlyComposable
        get() = LocalColors.current

    public val dimensions: Dimensions
        @Composable
        @ReadOnlyComposable
        get() = LocalDimensions.current

    public val shapes: Shapes
        @Composable
        @ReadOnlyComposable
        get() = LocalShapes.current

    public val typography: Typography
        @Composable
        @ReadOnlyComposable
        get() = LocalTypography.current

}
