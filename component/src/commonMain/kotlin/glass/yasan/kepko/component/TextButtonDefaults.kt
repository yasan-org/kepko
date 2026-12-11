package glass.yasan.kepko.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import glass.yasan.kepko.foundation.theme.KepkoTheme

public object TextButtonDefaults {
    public val ContentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp)

    @Composable
    public fun colors(
        containerColor: Color = Color.Transparent,
        contentColor: Color = KepkoTheme.colors.content,
        disabledContainerColor: Color = Color.Transparent,
        disabledContentColor: Color = KepkoTheme.colors.contentDisabled,
    ): TextButtonColors = TextButtonColors(
        containerColor = containerColor,
        contentColor = contentColor,
        disabledContainerColor = disabledContainerColor,
        disabledContentColor = disabledContentColor,
    )
}
