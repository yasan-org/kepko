package glass.yasan.kepko.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import glass.yasan.kepko.resource.Fonts

/**
 * The text styles components give to their slots.
 */
internal object ComponentTypography {

    val headlineSmall: TextStyle
        @Composable get() = style(fontSize = 24, lineHeight = 32, letterSpacing = 0f)

    val bodyLarge: TextStyle
        @Composable get() = style(fontSize = 16, lineHeight = 24, letterSpacing = 0.5f)

    val bodyMedium: TextStyle
        @Composable get() = style(fontSize = 14, lineHeight = 20, letterSpacing = 0.25f)

    val bodySmall: TextStyle
        @Composable get() = style(fontSize = 12, lineHeight = BODY_SMALL_LINE_HEIGHT, letterSpacing = 0.4f)

    val labelLarge: TextStyle
        @Composable get() = style(fontSize = 14, lineHeight = 20, letterSpacing = 0.1f, fontWeight = FontWeight.Medium)

    const val BODY_SMALL_LINE_HEIGHT = 16

    @Composable
    private fun style(
        fontSize: Int,
        lineHeight: Int,
        letterSpacing: Float,
        fontWeight: FontWeight = FontWeight.Normal,
    ) = TextStyle(
        fontFamily = Fonts.rubikFontFamily(),
        fontWeight = fontWeight,
        fontSize = fontSize.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = letterSpacing.sp,
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None,
        ),
    )
}
