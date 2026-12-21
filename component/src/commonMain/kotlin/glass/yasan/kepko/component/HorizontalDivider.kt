package glass.yasan.kepko.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import glass.yasan.kepko.foundation.theme.KepkoTheme

@Composable
public fun HorizontalDivider(
    modifier: Modifier = Modifier,
    color: Color = KepkoTheme.colors.outline,
    thickness: Dp = KepkoTheme.dimensions.borderThickness,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness),
    ) {
        val strokeWidth = thickness.toPx()

        drawLine(
            color = color,
            strokeWidth = strokeWidth,
            start = Offset(x = 0f, y = strokeWidth / 2),
            end = Offset(x = size.width, y = strokeWidth / 2),
        )
    }
}

@PreviewWithTest
@Composable
internal fun HorizontalDividerPreview() {
    Column {
        KepkoTheme {
            Foreground(
                modifier = Modifier.padding(16.dp)
            ) {
                HorizontalDivider()
            }
        }
    }
}
