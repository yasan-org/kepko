package glass.yasan.kepko.foundation.system

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import glass.yasan.kepko.foundation.annotation.ExperimentalKepkoApi

/**
 * How a modal bottom sheet reacts to dismiss requests and how it treats the system bars.
 *
 * @param shouldDismissOnBackPress whether pressing back, or Escape, dismisses the sheet.
 * @param shouldDismissOnClickOutside whether clicking the scrim dismisses the sheet.
 * @param isAppearanceLightStatusBars whether the status bar icons are dark, for a light background. Android only.
 * When null, it follows the sheet's content color.
 * @param isAppearanceLightNavigationBars the same for the navigation bar.
 */
@Immutable
public class ModalBottomSheetProperties(
    public val shouldDismissOnBackPress: Boolean = true,
    public val shouldDismissOnClickOutside: Boolean = true,
    public val isAppearanceLightStatusBars: Boolean? = null,
    public val isAppearanceLightNavigationBars: Boolean? = null,
) {

    override fun equals(other: Any?): Boolean =
        this === other || other is ModalBottomSheetProperties &&
            shouldDismissOnBackPress == other.shouldDismissOnBackPress &&
            shouldDismissOnClickOutside == other.shouldDismissOnClickOutside &&
            isAppearanceLightStatusBars == other.isAppearanceLightStatusBars &&
            isAppearanceLightNavigationBars == other.isAppearanceLightNavigationBars

    override fun hashCode(): Int {
        var result = shouldDismissOnBackPress.hashCode()
        result = HASH_PRIME * result + shouldDismissOnClickOutside.hashCode()
        result = HASH_PRIME * result + isAppearanceLightStatusBars.hashCode()
        result = HASH_PRIME * result + isAppearanceLightNavigationBars.hashCode()
        return result
    }

    private companion object {
        const val HASH_PRIME = 31
    }
}

/**
 * Properties for a modal bottom sheet that leaves the system bar icons as the window behind it has them.
 *
 * On Android a modal bottom sheet opens in its own window, whose status and navigation bar icon colors would
 * otherwise follow the sheet's content color. The bars sit over the screen behind the sheet, not over the sheet,
 * so the icons can end up with no contrast against it. These properties copy the icon appearance from the host window
 * instead. On other platforms they are the defaults.
 */
@ExperimentalKepkoApi
@Composable
public expect fun hostSystemBarsModalBottomSheetProperties(
    shouldDismissOnBackPress: Boolean = true,
    shouldDismissOnClickOutside: Boolean = true,
): ModalBottomSheetProperties
