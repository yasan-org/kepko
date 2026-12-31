package glass.yasan.kepko.foundation.system

import androidx.compose.runtime.Composable
import glass.yasan.kepko.foundation.annotation.ExperimentalKepkoApi

@ExperimentalKepkoApi
@Composable
public actual fun hostSystemBarsModalBottomSheetProperties(
    shouldDismissOnBackPress: Boolean,
    shouldDismissOnClickOutside: Boolean,
): ModalBottomSheetProperties = ModalBottomSheetProperties(
    shouldDismissOnBackPress = shouldDismissOnBackPress,
    shouldDismissOnClickOutside = shouldDismissOnClickOutside,
)
