package glass.yasan.kepko.foundation.typography

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

/**
 * The text styles of a Kepko theme, from the largest display text down to the smallest label.
 */
@Immutable
public data class Typography(
    val displayLarge: TextStyle = textStyle(FontWeight.Normal, fontSize = 57, lineHeight = 64, letterSpacing = -0.2f),
    val displayMedium: TextStyle = textStyle(FontWeight.Normal, fontSize = 45, lineHeight = 52, letterSpacing = 0.0f),
    val displaySmall: TextStyle = textStyle(FontWeight.Normal, fontSize = 36, lineHeight = 44, letterSpacing = 0.0f),
    val headlineLarge: TextStyle = textStyle(FontWeight.Normal, fontSize = 32, lineHeight = 40, letterSpacing = 0.0f),
    val headlineMedium: TextStyle = textStyle(FontWeight.Normal, fontSize = 28, lineHeight = 36, letterSpacing = 0.0f),
    val headlineSmall: TextStyle = textStyle(FontWeight.Normal, fontSize = 24, lineHeight = 32, letterSpacing = 0.0f),
    val titleLarge: TextStyle = textStyle(FontWeight.Normal, fontSize = 22, lineHeight = 28, letterSpacing = 0.0f),
    val titleMedium: TextStyle = textStyle(FontWeight.Medium, fontSize = 16, lineHeight = 24, letterSpacing = 0.2f),
    val titleSmall: TextStyle = textStyle(FontWeight.Medium, fontSize = 14, lineHeight = 20, letterSpacing = 0.1f),
    val bodyLarge: TextStyle = textStyle(FontWeight.Normal, fontSize = 16, lineHeight = 24, letterSpacing = 0.5f),
    val bodyMedium: TextStyle = textStyle(FontWeight.Normal, fontSize = 14, lineHeight = 20, letterSpacing = 0.2f),
    val bodySmall: TextStyle = textStyle(FontWeight.Normal, fontSize = 12, lineHeight = 16, letterSpacing = 0.4f),
    val labelLarge: TextStyle = textStyle(FontWeight.Medium, fontSize = 14, lineHeight = 20, letterSpacing = 0.1f),
    val labelMedium: TextStyle = textStyle(FontWeight.Medium, fontSize = 12, lineHeight = 16, letterSpacing = 0.5f),
    val labelSmall: TextStyle = textStyle(FontWeight.Medium, fontSize = 11, lineHeight = 16, letterSpacing = 0.5f),
)

/**
 * The typography of the current [glass.yasan.kepko.foundation.theme.KepkoTheme].
 */
public val LocalTypography: ProvidableCompositionLocal<Typography> = staticCompositionLocalOf { Typography() }

/**
 * A [Typography] with every style set in [fontFamily].
 */
@Composable
public fun typography(fontFamily: FontFamily): Typography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = fontFamily),
        displayMedium = displayMedium.copy(fontFamily = fontFamily),
        displaySmall = displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = titleLarge.copy(fontFamily = fontFamily),
        titleMedium = titleMedium.copy(fontFamily = fontFamily),
        titleSmall = titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = bodySmall.copy(fontFamily = fontFamily),
        labelLarge = labelLarge.copy(fontFamily = fontFamily),
        labelMedium = labelMedium.copy(fontFamily = fontFamily),
        labelSmall = labelSmall.copy(fontFamily = fontFamily),
    )
}

internal val DefaultLineHeightStyle: LineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

private fun textStyle(fontWeight: FontWeight, fontSize: Int, lineHeight: Int, letterSpacing: Float) = TextStyle(
    fontWeight = fontWeight,
    fontSize = fontSize.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
    lineHeightStyle = DefaultLineHeightStyle,
)
