package glass.yasan.kepko.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import glass.yasan.kepko.foundation.theme.KepkoTheme

@Composable
public fun VerticalDivider(
    modifier: Modifier = Modifier,
    color: Color = KepkoTheme.colors.outline,
    thickness: Dp = KepkoTheme.dimensions.borderThickness,
) {
    Canvas(
        modifier = modifier
            .fillMaxHeight()
            .width(thickness),
    ) {
        val strokeWidth = thickness.toPx()

        drawLine(
            color = color,
            strokeWidth = strokeWidth,
            start = Offset(x = strokeWidth / 2, y = 0f),
            end = Offset(x = strokeWidth / 2, y = size.height),
        )
    }
}

@PreviewWithTest
@Composable
internal fun VerticalDividerPreview() {
    Column {
        KepkoTheme {
            Foreground(
                modifier = Modifier.padding(16.dp)
            ) {
                VerticalDivider()
            }
        }
    }
}
