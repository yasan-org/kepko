package glass.yasan.kepko.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toolingGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import glass.yasan.kepko.foundation.color.LocalContentColor
import glass.yasan.kepko.foundation.theme.KepkoTheme
import glass.yasan.kepko.icons.Icons

@Composable
public fun Icon(
    painter: Painter,
    contentDescription: String? = null,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
    size: Dp = KepkoTheme.dimensions.iconSize,
) {
    val colorFilter = remember(tint) {
        if (tint == Color.Unspecified) null else ColorFilter.tint(tint)
    }
    val semantics = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(iconSizeModifier(size = size, painter = painter))
            .toolingGraphicsLayer()
            .paint(painter = painter, colorFilter = colorFilter, contentScale = ContentScale.Fit)
            .then(semantics),
    )
}

private fun iconSizeModifier(size: Dp, painter: Painter): Modifier {
    val intrinsicSize = painter.intrinsicSize
    val hasNoIntrinsicSize = intrinsicSize == Size.Unspecified ||
        (intrinsicSize.width.isInfinite() && intrinsicSize.height.isInfinite())
    return when {
        size != Dp.Unspecified -> Modifier.size(size)
        hasNoIntrinsicSize -> Modifier.size(24.dp)
        else -> Modifier
    }
}

@Composable
public fun Icon(
    bitmap: ImageBitmap,
    contentDescription: String?,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
    size: Dp = KepkoTheme.dimensions.iconSize,
) {
    Icon(
        painter = remember(bitmap) { BitmapPainter(bitmap) },
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier,
        size = size,
    )
}

@PreviewWithTest
@Composable
internal fun IconLightPreview() {
    KepkoTheme(palette = LIGHT) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun IconDarkPreview() {
    KepkoTheme(palette = DARK) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun IconBlackPreview() {
    KepkoTheme(palette = BLACK) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun IconSolarizedLightPreview() {
    KepkoTheme(palette = SOLARIZED_LIGHT) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun IconSolarizedDarkPreview() {
    KepkoTheme(palette = SOLARIZED_DARK) { PreviewContent() }
}

@Composable
private fun PreviewContent() {
    Midground {
        Row {
            Icon(painter = Icons.add, contentDescription = null)
            Icon(painter = Icons.bugReport, contentDescription = null)
            Icon(painter = Icons.check, contentDescription = null)
            Icon(painter = Icons.chevronBackward, contentDescription = null)
            Icon(painter = Icons.chevronForward, contentDescription = null)
            Icon(painter = Icons.close, contentDescription = null)
            Icon(painter = Icons.code, contentDescription = null)
            Icon(painter = Icons.delete, contentDescription = null)
            Icon(painter = Icons.edit, contentDescription = null)
            Icon(painter = Icons.error, contentDescription = null)
            Icon(painter = Icons.favorite, contentDescription = null)
            Icon(painter = Icons.info, contentDescription = null)
            Icon(painter = Icons.lock, contentDescription = null)
            Icon(painter = Icons.lockOpen, contentDescription = null)
            Icon(painter = Icons.privacyTip, contentDescription = null)
            Icon(painter = Icons.settings, contentDescription = null)
            Icon(painter = Icons.star, contentDescription = null)
            Icon(painter = Icons.warning, contentDescription = null)
        }
    }
}
