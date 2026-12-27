package glass.yasan.kepko.foundation.system

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Window
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.core.view.WindowCompat
import glass.yasan.kepko.foundation.annotation.ExperimentalKepkoApi
import glass.yasan.kepko.foundation.annotation.InternalKepkoApi

@ExperimentalKepkoApi
@ExperimentalMaterial3Api
@Composable
public actual fun hostSystemBarsModalBottomSheetProperties(
    shouldDismissOnBackPress: Boolean,
    shouldDismissOnClickOutside: Boolean,
): ModalBottomSheetProperties = rememberHostSystemBarsProperties(
    securePolicy = SecureFlagPolicy.Inherit,
    shouldDismissOnBackPress = shouldDismissOnBackPress,
    shouldDismissOnClickOutside = shouldDismissOnClickOutside,
)

@InternalKepkoApi
@ExperimentalMaterial3Api
@Composable
public actual fun ModalBottomSheetProperties.withoutDismissOnBackPress(): ModalBottomSheetProperties {
    val appearance = explicitSystemBarAppearance()
    return remember(securePolicy, shouldDismissOnClickOutside, appearance) {
        if (appearance == null) {
            ModalBottomSheetProperties(
                securePolicy = securePolicy,
                shouldDismissOnBackPress = false,
                shouldDismissOnClickOutside = shouldDismissOnClickOutside,
            )
        } else {
            ModalBottomSheetProperties(
                isAppearanceLightStatusBars = appearance.isAppearanceLightStatusBars,
                isAppearanceLightNavigationBars = appearance.isAppearanceLightNavigationBars,
                securePolicy = securePolicy,
                shouldDismissOnBackPress = false,
                shouldDismissOnClickOutside = shouldDismissOnClickOutside,
            )
        }
    }
}

/**
 * Reads the explicit system-bar appearance of these properties by comparing with instances built through the public
 * constructors, since Material3 keeps those values internal.
 */
@ExperimentalMaterial3Api
private fun ModalBottomSheetProperties.explicitSystemBarAppearance(): SystemBarAppearance? {
    for (isAppearanceLightStatusBars in booleanValues) {
        for (isAppearanceLightNavigationBars in booleanValues) {
            val candidate = ModalBottomSheetProperties(
                isAppearanceLightStatusBars = isAppearanceLightStatusBars,
                isAppearanceLightNavigationBars = isAppearanceLightNavigationBars,
                securePolicy = securePolicy,
                shouldDismissOnBackPress = shouldDismissOnBackPress,
                shouldDismissOnClickOutside = shouldDismissOnClickOutside,
            )
            if (this == candidate) {
                return SystemBarAppearance(
                    isAppearanceLightStatusBars = isAppearanceLightStatusBars,
                    isAppearanceLightNavigationBars = isAppearanceLightNavigationBars,
                )
            }
        }
    }
    return null
}

private val booleanValues = listOf(true, false)

private data class SystemBarAppearance(
    val isAppearanceLightStatusBars: Boolean,
    val isAppearanceLightNavigationBars: Boolean,
)

@ExperimentalMaterial3Api
@Composable
private fun rememberHostSystemBarsProperties(
    securePolicy: SecureFlagPolicy,
    shouldDismissOnBackPress: Boolean,
    shouldDismissOnClickOutside: Boolean,
): ModalBottomSheetProperties {
    val hostWindow = currentHostWindow()

    // Read once per host window, so the sheet keeps the appearance the host had when the sheet opened.
    return remember(hostWindow, securePolicy, shouldDismissOnBackPress, shouldDismissOnClickOutside) {
        if (hostWindow == null) {
            ModalBottomSheetProperties(
                securePolicy = securePolicy,
                shouldDismissOnBackPress = shouldDismissOnBackPress,
                shouldDismissOnClickOutside = shouldDismissOnClickOutside,
            )
        } else {
            val insetsController = WindowCompat.getInsetsController(hostWindow, hostWindow.decorView)
            ModalBottomSheetProperties(
                isAppearanceLightStatusBars = insetsController.isAppearanceLightStatusBars,
                isAppearanceLightNavigationBars = insetsController.isAppearanceLightNavigationBars,
                securePolicy = securePolicy,
                shouldDismissOnBackPress = shouldDismissOnBackPress,
                shouldDismissOnClickOutside = shouldDismissOnClickOutside,
            )
        }
    }
}

/** The window the caller is composed in: the enclosing dialog's window, or else the activity's. */
@Composable
private fun currentHostWindow(): Window? {
    val view = LocalView.current
    if (view.isInEditMode) return null

    return currentDialogWindow() ?: view.context.findActivity()?.window
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
