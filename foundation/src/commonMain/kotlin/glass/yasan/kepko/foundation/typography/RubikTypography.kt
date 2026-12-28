package glass.yasan.kepko.foundation.typography

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import glass.yasan.kepko.fonts.Fonts

@Composable
public fun rubikTypography(): Typography = typography(
    fontFamily = Fonts.rubikFontFamily(),
)
