package glass.yasan.kepko.foundation.system

import android.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import glass.yasan.kepko.foundation.annotation.ExperimentalKepkoApi

@ExperimentalKepkoApi
public actual fun edgeToEdgeDialogProperties(
    dismissOnBackPress: Boolean,
    dismissOnClickOutside: Boolean,
): DialogProperties = DialogProperties(
    dismissOnBackPress = dismissOnBackPress,
    dismissOnClickOutside = dismissOnClickOutside,
    usePlatformDefaultWidth = false,
    decorFitsSystemWindows = false,
    scrimAlpha = 0f,
)

@ExperimentalKepkoApi
@Composable
public actual fun EdgeToEdgeDialogEffect(
    isAppearanceLightStatusBars: Boolean,
    isAppearanceLightNavigationBars: Boolean,
) {
    val dialogWindow = currentDialogWindow()

    // A DisposableEffect, not a LaunchedEffect: it has to run before the dialog is first shown.
    DisposableEffect(dialogWindow, isAppearanceLightStatusBars, isAppearanceLightNavigationBars) {
        if (dialogWindow != null) {
            dialogWindow.setWindowAnimations(0)
            @Suppress("DEPRECATION")
            dialogWindow.statusBarColor = Color.TRANSPARENT
            @Suppress("DEPRECATION")
            dialogWindow.navigationBarColor = Color.TRANSPARENT
            WindowCompat.getInsetsController(dialogWindow, dialogWindow.decorView).apply {
                this.isAppearanceLightStatusBars = isAppearanceLightStatusBars
                this.isAppearanceLightNavigationBars = isAppearanceLightNavigationBars
            }
        }
        onDispose {}
    }
}
