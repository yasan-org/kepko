package glass.yasan.kepko.foundation.system

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties
import glass.yasan.kepko.foundation.annotation.ExperimentalKepkoApi

/**
 * Properties for a dialog that fills the whole window, draws behind the system bars and has no scrim, platform
 * insets or transition of its own. The content is expected to draw and animate all of that itself.
 */
@ExperimentalKepkoApi
public expect fun edgeToEdgeDialogProperties(
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
): DialogProperties

/**
 * Finishes setting up the window of a dialog opened with [edgeToEdgeDialogProperties]. Call it inside the dialog.
 *
 * On Android it makes the system bars of the dialog window transparent, removes the window animation and sets
 * whether the system bar icons are dark. No-op elsewhere.
 */
@ExperimentalKepkoApi
@Composable
public expect fun EdgeToEdgeDialogEffect(
    isAppearanceLightStatusBars: Boolean,
    isAppearanceLightNavigationBars: Boolean,
)
