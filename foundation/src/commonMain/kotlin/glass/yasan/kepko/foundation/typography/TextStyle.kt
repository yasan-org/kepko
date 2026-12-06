package glass.yasan.kepko.foundation.typography

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.text.TextStyle

/**
 * The text style that text components use by default at this point of the composition.
 */
public val LocalTextStyle: ProvidableCompositionLocal<TextStyle> =
    compositionLocalOf(structuralEqualityPolicy()) { TextStyle.Default.copy(lineHeightStyle = DefaultLineHeightStyle) }
