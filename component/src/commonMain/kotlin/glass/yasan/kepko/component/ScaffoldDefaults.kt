package glass.yasan.kepko.component

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable

public object ScaffoldDefaults {

    /** The insets a [Scaffold] accounts for and passes on to its content. */
    public val contentWindowInsets: WindowInsets
        @Composable get() = WindowInsets.systemBars
}
