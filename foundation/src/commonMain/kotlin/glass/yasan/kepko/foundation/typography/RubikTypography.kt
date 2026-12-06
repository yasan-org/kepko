package glass.yasan.kepko.foundation.typography

import androidx.compose.runtime.Composable
import glass.yasan.kepko.resource.Fonts

@Composable
public fun rubikTypography(): Typography = typography(
    fontFamily = Fonts.rubikFontFamily(),
)
