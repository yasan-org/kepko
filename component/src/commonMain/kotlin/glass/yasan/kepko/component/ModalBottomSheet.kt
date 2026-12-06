package glass.yasan.kepko.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.isUnspecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Dialog
import glass.yasan.kepko.foundation.system.EdgeToEdgeDialogEffect
import glass.yasan.kepko.foundation.system.ModalBottomSheetProperties
import glass.yasan.kepko.foundation.system.edgeToEdgeDialogProperties
import glass.yasan.kepko.resource.Strings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import glass.yasan.kepko.foundation.annotation.ExperimentalKepkoApi
import glass.yasan.kepko.foundation.system.DialogNavigationBarContrastEffect
import glass.yasan.kepko.foundation.theme.KepkoTheme

/**
 * A sheet that slides up from the bottom of the screen, over a scrim, in a window of its own.
 *
 * It opens as soon as it enters the composition. Remove it from the composition in [onDismissRequest].
 */
@OptIn(ExperimentalKepkoApi::class)
@Composable
public fun ModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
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
    val scope = rememberCoroutineScope()
    val animateToDismiss: () -> Unit = { scope.animateToDismiss(sheetState, onDismissRequest) }
    val settleToDismiss: () -> Unit = { scope.settleToDismiss(sheetState, onDismissRequest) }
    val lightSystemBars = colors.contentColor != Color.Transparent && colors.contentColor.luminance() <= DARK_LUMINANCE

    Dialog(
        onDismissRequest = settleToDismiss,
        properties = edgeToEdgeDialogProperties(
            dismissOnBackPress = properties.shouldDismissOnBackPress,
            dismissOnClickOutside = properties.shouldDismissOnClickOutside,
        ),
    ) {
        EdgeToEdgeDialogEffect(
            isAppearanceLightStatusBars = properties.isAppearanceLightStatusBars ?: lightSystemBars,
            isAppearanceLightNavigationBars = properties.isAppearanceLightNavigationBars ?: lightSystemBars,
        )
        Box(modifier = Modifier.fillMaxSize().semantics { isTraversalGroup = true }) {
            SheetScrim(
                visible = sheetState.targetValue != SheetValue.Hidden,
                color = scrimColor,
                onClick = animateToDismiss.takeIf { properties.shouldDismissOnClickOutside },
            )
            BottomSheet(
                state = sheetState,
                onDismissRequest = onDismissRequest,
                gesturesEnabled = sheetGesturesEnabled,
                style = BottomSheetStyle(
                    maxWidth = sheetMaxWidth,
                    shape = shape,
                    containerColor = colors.containerColor,
                    contentColor = colors.contentColor,
                    tonalElevation = tonalElevation,
                ),
                dragHandle = dragHandle,
                contentWindowInsets = contentWindowInsets,
                modifier = modifier
                    .align(Alignment.TopCenter)
                    .consumeWindowInsets(remember(sheetState) { SheetWindowInsets(sheetState) }),
            ) {
                DialogNavigationBarContrastEffect()
                header()
                if (title != null) {
                    ModalBottomSheetTitleContent(title = title)
                }
                content()
            }
        }
    }

    if (sheetState.hasExpandedState) {
        LaunchedEffect(sheetState) {
            if (sheetState.targetValue == SheetValue.Hidden) sheetState.show()
        }
    }
}

/** Hides the sheet when its state allows that, then reports the dismissal. Used for clicks on the scrim. */
private fun CoroutineScope.animateToDismiss(sheetState: SheetState, onDismissRequest: () -> Unit) {
    if (sheetState.confirmValueChange(SheetValue.Hidden)) {
        launch { sheetState.hide() }.invokeOnCompletion { if (!sheetState.isVisible) onDismissRequest() }
    }
}

/** Steps a fully expanded tall sheet back to half open, and hides it otherwise. Used for back presses. */
private fun CoroutineScope.settleToDismiss(sheetState: SheetState, onDismissRequest: () -> Unit) {
    if (sheetState.currentValue == SheetValue.Expanded && sheetState.hasPartiallyExpandedState) {
        launch { sheetState.partialExpand() }
    } else {
        launch { sheetState.hide() }.invokeOnCompletion { onDismissRequest() }
    }
}

@Composable
private fun SheetScrim(visible: Boolean, color: Color, onClick: (() -> Unit)?) {
    if (color.isUnspecified) return

    val closeSheet = Strings.bottomSheetClose
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(dampingRatio = 1f, stiffness = SCRIM_STIFFNESS),
        label = "ScrimAlphaAnimation",
    )
    val dismissModifier = if (onClick != null) {
        Modifier
            .pointerInput(onClick) { detectTapGestures { onClick() } }
            .semantics(mergeDescendants = true) {
                traversalIndex = 1f
                contentDescription = closeSheet
                onClick {
                    onClick()
                    true
                }
            }
    } else {
        Modifier
    }

    Canvas(modifier = Modifier.fillMaxSize().then(dismissModifier)) {
        drawRect(color = color, alpha = alpha.coerceIn(0f, 1f))
    }
}

/**
 * The part of the window above the sheet, as insets the sheet's content does not have to avoid any more.
 */
private class SheetWindowInsets(private val state: SheetState) : WindowInsets {

    override fun getLeft(density: Density, layoutDirection: LayoutDirection): Int = 0

    override fun getTop(density: Density): Int {
        val offset = state.offset
        return if (offset.isNaN()) 0 else offset.toInt().coerceAtLeast(0)
    }

    override fun getRight(density: Density, layoutDirection: LayoutDirection): Int = 0

    override fun getBottom(density: Density): Int = 0

    override fun equals(other: Any?): Boolean = other is SheetWindowInsets && state == other.state

    override fun hashCode(): Int = state.hashCode()
}

private const val DARK_LUMINANCE = 0.5f
private const val SCRIM_STIFFNESS = 1600f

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
