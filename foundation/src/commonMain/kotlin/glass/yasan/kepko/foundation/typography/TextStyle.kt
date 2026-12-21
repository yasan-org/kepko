package glass.yasan.kepko.foundation.typography

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.LocalTextStyle as Material3LocalTextStyle

/**
 * The text style that text components use by default at this point of the composition.
 */
public val LocalTextStyle: ProvidableCompositionLocal<TextStyle>
    get() = Material3LocalTextStyle
