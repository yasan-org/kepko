package glass.yasan.kepko.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import glass.yasan.kepko.foundation.annotation.ExperimentalKepkoApi
import glass.yasan.kepko.foundation.color.LocalContentColor
import glass.yasan.kepko.foundation.color.contentColorFor
import glass.yasan.kepko.foundation.theme.KepkoTheme
import glass.yasan.kepko.resource.Strings
import kotlin.math.ln

@ExperimentalKepkoApi
@Composable
public fun Surface(
    color: Color,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    contentColor: Color = contentColorFor(containerColor = color),
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    content: @Composable () -> Unit,
) {
    val absoluteTonalElevation = LocalAbsoluteTonalElevation.current + tonalElevation
    val containerColor = containerColorAtElevation(color = color, elevation = absoluteTonalElevation)
    val shadowElevationPx = with(LocalDensity.current) { shadowElevation.toPx() }

    CompositionLocalProvider(
        LocalContentColor provides contentColor,
        LocalAbsoluteTonalElevation provides absoluteTonalElevation,
    ) {
        Box(
            modifier = modifier
                .then(
                    if (shadowElevationPx > 0f) {
                        Modifier.graphicsLayer(shadowElevation = shadowElevationPx, shape = shape, clip = false)
                    } else {
                        Modifier
                    }
                )
                .then(if (border != null) Modifier.border(border, shape) else Modifier)
                .background(color = containerColor, shape = shape)
                .clip(shape)
                .semantics(mergeDescendants = false) { isTraversalGroup = true }
                // Keeps clicks on the surface from reaching whatever is behind it.
                .pointerInput(Unit) {},
            propagateMinConstraints = true,
        ) {
            content()
        }
    }
}

/**
 * The tonal elevation of the enclosing surfaces added up, so that a nested [Surface] is tinted for its total
 * elevation.
 */
private val LocalAbsoluteTonalElevation = compositionLocalOf { 0.dp }

/**
 * Tints the foreground layer towards the midground layer as it rises. Other colors are left as they are.
 */
@Composable
private fun containerColorAtElevation(
    color: Color,
    elevation: Dp,
): Color = if (color == KepkoTheme.colors.foreground && elevation > 0.dp) {
    val alpha = (TONAL_ELEVATION_SLOPE * ln(elevation.value + 1) + TONAL_ELEVATION_BASE) / 100f
    KepkoTheme.colors.midground.copy(alpha = alpha).compositeOver(color)
} else {
    color
}

private const val TONAL_ELEVATION_SLOPE = 4.5f
private const val TONAL_ELEVATION_BASE = 2f

@ExperimentalKepkoApi
@Composable
public fun Foreground(
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    contentColor: Color = contentColorFor(containerColor = KepkoTheme.colors.foreground),
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = KepkoTheme.colors.foreground,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation,
        border = border,
        content = content,
    )
}

@ExperimentalKepkoApi
@Composable
public fun Midground(
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    contentColor: Color = contentColorFor(containerColor = KepkoTheme.colors.midground),
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = KepkoTheme.colors.midground,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation,
        border = border,
        content = content,
    )
}

@ExperimentalKepkoApi
@Composable
public fun Background(
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    contentColor: Color = contentColorFor(containerColor = KepkoTheme.colors.background),
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = KepkoTheme.colors.background,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation,
        border = border,
        content = content,
    )
}

@PreviewWithTest
@Composable
internal fun SurfaceLightPreview() {
    KepkoTheme(palette = LIGHT) { SurfacePreviewContent() }
}

@PreviewWithTest
@Composable
internal fun SurfaceDarkPreview() {
    KepkoTheme(palette = DARK) { SurfacePreviewContent() }
}

@PreviewWithTest
@Composable
internal fun SurfaceBlackPreview() {
    KepkoTheme(palette = BLACK) { SurfacePreviewContent() }
}

@PreviewWithTest
@Composable
internal fun SurfaceSolarizedLightPreview() {
    KepkoTheme(palette = SOLARIZED_LIGHT) { SurfacePreviewContent() }
}

@PreviewWithTest
@Composable
internal fun SurfaceSolarizedDarkPreview() {
    KepkoTheme(palette = SOLARIZED_DARK) { SurfacePreviewContent() }
}

@OptIn(ExperimentalKepkoApi::class)
@Composable
private fun SurfacePreviewContent() {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(16.dp),
    ) {
        Foreground(modifier = Modifier.padding(8.dp)) {
            Text(text = Strings.colorPaletteLight)
        }
        Midground(modifier = Modifier.padding(8.dp)) {
            Text(text = Strings.colorPaletteDark)
        }
        Background(modifier = Modifier.padding(8.dp)) {
            Text(text = Strings.colorPaletteBlack)
        }
    }
}
