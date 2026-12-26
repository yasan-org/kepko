package glass.yasan.kepko.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import glass.yasan.kepko.foundation.annotation.ExperimentalKepkoApi
import glass.yasan.kepko.foundation.system.DialogNavigationBarContrastEffect
import glass.yasan.kepko.foundation.system.withoutDismissOnBackPress
import glass.yasan.kepko.foundation.theme.KepkoTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material3.ModalBottomSheet as Material3ModalBottomSheet

/**
 * A modal bottom sheet in Kepko's style.
 *
 * When [properties] let a back press dismiss it, a back gesture pulls the sheet down from its top as the gesture goes,
 * instead of Material3 scaling it in from every side, and then hides it, or settles it partially expanded first when
 * it was expanded and can be. A cancelled gesture puts it back where it was.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalKepkoApi::class)
@Composable
public fun ModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden),
    sheetMaxWidth: Dp = ModalBottomSheetDefaults.sheetMaxWidth,
    sheetGesturesEnabled: Boolean = true,
    colors: ModalBottomSheetColors = ModalBottomSheetDefaults.colors(),
    shape: Shape = ModalBottomSheetDefaults.shape,
    tonalElevation: Dp = 0.dp,
    scrimColor: Color = ModalBottomSheetDefaults.scrimColor,
    dragHandle: @Composable (() -> Unit)? = { DragHandle() },
    contentWindowInsets: @Composable () -> WindowInsets = { ModalBottomSheetDefaults.contentWindowInsets },
    properties: ModalBottomSheetProperties = ModalBottomSheetDefaults.properties(),
    header: @Composable ColumnScope.() -> Unit = { HorizontalDivider(Modifier.fillMaxWidth()) },
    title: ModalBottomSheetTitle? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val handlesBack = properties.shouldDismissOnBackPress
    val backOffset = remember { Animatable(0f) }
    Material3ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        sheetMaxWidth = sheetMaxWidth,
        sheetGesturesEnabled = sheetGesturesEnabled,
        containerColor = colors.containerColor,
        contentColor = colors.contentColor,
        shape = shape,
        tonalElevation = tonalElevation,
        scrimColor = scrimColor,
        dragHandle = dragHandle,
        contentWindowInsets = contentWindowInsets,
        properties = if (handlesBack) properties.withoutDismissOnBackPress() else properties,
        modifier = modifier.graphicsLayer { translationY = backOffset.value },
    ) {
        ModalBottomSheetBackHandler(
            enabled = handlesBack,
            sheetState = sheetState,
            backOffset = backOffset,
            onDismissRequest = onDismissRequest,
        )
        DialogNavigationBarContrastEffect()
        header()
        if (title != null) {
            ModalBottomSheetTitleContent(
                title = title,
            )
        }
        content()
    }
}

/**
 * Handles the back gesture in place of Material3, moving the sheet by [backOffset] while the gesture is in progress.
 *
 * Composed inside the sheet, so that on Android it handles the back gestures of the sheet's own window.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModalBottomSheetBackHandler(
    enabled: Boolean,
    sheetState: SheetState,
    backOffset: Animatable<Float, AnimationVector1D>,
    onDismissRequest: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val maxOffsetPx = with(LocalDensity.current) { ModalBottomSheetDefaults.predictiveBackMaxOffset.toPx() }
    val backState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)

    LaunchedEffect(backState, maxOffsetPx) {
        snapshotFlow { backState.transitionState }.collect { transitionState ->
            if (transitionState is NavigationEventTransitionState.InProgress) {
                backOffset.snapTo(transitionState.latestEvent.progress * maxOffsetPx)
            }
        }
    }

    NavigationBackHandler(
        state = backState,
        isBackEnabled = enabled && sheetState.isVisible,
        onBackCancelled = { scope.launch { backOffset.animateTo(0f) } },
        onBackCompleted = {
            if (sheetState.currentValue == SheetValue.Expanded && sheetState.hasPartiallyExpandedState) {
                scope.launch { backOffset.animateTo(0f) }
                scope.launch { sheetState.partialExpand() }
            } else {
                scope.launch {
                    try {
                        sheetState.hide()
                    } catch (cancellation: CancellationException) {
                        withContext(NonCancellable) {
                            restoreAfterHide(sheetState, backOffset, onDismissRequest)
                        }
                        throw cancellation
                    }
                    restoreAfterHide(sheetState, backOffset, onDismissRequest)
                }
            }
        },
    )
}

/**
 * Resets the gesture offset whether the sheet hid or stayed visible, and reports dismissal only if it hid.
 */
@OptIn(ExperimentalMaterial3Api::class)
private suspend fun restoreAfterHide(
    sheetState: SheetState,
    backOffset: Animatable<Float, AnimationVector1D>,
    onDismissRequest: () -> Unit,
) {
    if (sheetState.isVisible) {
        backOffset.animateTo(0f)
    } else {
        backOffset.snapTo(0f)
        onDismissRequest()
    }
}

@Composable
internal fun ModalBottomSheetTitleContent(
    title: ModalBottomSheetTitle,
    modifier: Modifier = Modifier,
    leadingContent: @Composable (() -> Unit)? = null,
) {
    TitleBarContent(
        modifier = modifier,
        windowInsets = null,
        containerColor = KepkoTheme.colors.midground,
    ) {
        Row(
            verticalAlignment = if (title.description == null) Alignment.Top else Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 16.dp, end = 16.dp),
        ) {
            if (leadingContent != null) {
                leadingContent()
            } else if (title.icon != null) {
                Icon(
                    painter = title.icon,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 12.dp),
                )
            }
            Column {
                Text(
                    text = title.text.uppercase(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = KepkoTheme.colors.content,
                )
                if (title.description != null) {
                    Text(
                        text = title.description,
                        color = KepkoTheme.colors.contentSubtle,
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(16.dp))
}
