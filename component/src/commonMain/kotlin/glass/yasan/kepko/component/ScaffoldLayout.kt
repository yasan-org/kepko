package glass.yasan.kepko.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.SubcomposeMeasureScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset

@Composable
internal fun ScaffoldLayout(
    fabPosition: FabPosition,
    contentWindowInsets: WindowInsets,
    slots: ScaffoldSlots,
) {
    val contentPadding = remember { MutablePaddingValues() }

    SubcomposeLayout { constraints ->
        measureScaffold(
            constraints = constraints,
            fabPosition = fabPosition,
            contentWindowInsets = contentWindowInsets,
            contentPadding = contentPadding,
            slots = slots,
        )
    }
}

internal class ScaffoldSlots(
    val topBar: @Composable () -> Unit,
    val bottomBar: @Composable () -> Unit,
    val snackbar: @Composable () -> Unit,
    val fab: @Composable () -> Unit,
    val content: @Composable (PaddingValues) -> Unit,
)

/**
 * Window insets that can change without recomposing whoever reads them during layout.
 */
internal class MutableWindowInsets(initialInsets: WindowInsets) : WindowInsets {

    var insets by mutableStateOf(initialInsets)

    override fun getLeft(density: Density, layoutDirection: LayoutDirection): Int =
        insets.getLeft(density, layoutDirection)

    override fun getTop(density: Density): Int = insets.getTop(density)

    override fun getRight(density: Density, layoutDirection: LayoutDirection): Int =
        insets.getRight(density, layoutDirection)

    override fun getBottom(density: Density): Int = insets.getBottom(density)
}

private class MutablePaddingValues : PaddingValues {

    var paddingHolder by mutableStateOf(PaddingValues(0.dp))

    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp =
        paddingHolder.calculateLeftPadding(layoutDirection)

    override fun calculateTopPadding(): Dp = paddingHolder.calculateTopPadding()

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp =
        paddingHolder.calculateRightPadding(layoutDirection)

    override fun calculateBottomPadding(): Dp = paddingHolder.calculateBottomPadding()
}

private class FabPlacement(val left: Int, val height: Int)

private fun SubcomposeMeasureScope.measureScaffold(
    constraints: Constraints,
    fabPosition: FabPosition,
    contentWindowInsets: WindowInsets,
    contentPadding: MutablePaddingValues,
    slots: ScaffoldSlots,
): MeasureResult {
    val layoutWidth = constraints.maxWidth
    val layoutHeight = constraints.maxHeight
    val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
    val leftInset = contentWindowInsets.getLeft(this, layoutDirection)
    val rightInset = contentWindowInsets.getRight(this, layoutDirection)
    val bottomInset = contentWindowInsets.getBottom(this)
    val insetConstraints = looseConstraints.offset(-leftInset - rightInset, -bottomInset)

    val topBarPlaceables = subcompose(ScaffoldLayoutContent.TopBar, slots.topBar)
        .map { it.measure(looseConstraints) }
    val topBarHeight = topBarPlaceables.maxOfOrNull { it.height } ?: 0

    val snackbarPlaceables = subcompose(ScaffoldLayoutContent.Snackbar, slots.snackbar)
        .map { it.measure(insetConstraints) }
    val snackbarHeight = snackbarPlaceables.maxOfOrNull { it.height } ?: 0
    val snackbarWidth = snackbarPlaceables.maxOfOrNull { it.width } ?: 0

    val fabPlaceables = subcompose(ScaffoldLayoutContent.Fab, slots.fab)
        .map { it.measure(insetConstraints) }
        .filter { it.height != 0 && it.width != 0 }
    val fabPlacement = fabPlacement(
        fabPlaceables = fabPlaceables,
        fabPosition = fabPosition,
        layoutWidth = layoutWidth,
        leftInset = leftInset,
        rightInset = rightInset,
    )

    val bottomBarPlaceables = subcompose(ScaffoldLayoutContent.BottomBar, slots.bottomBar)
        .map { it.measure(looseConstraints) }
    val bottomBarHeight = bottomBarPlaceables.maxOfOrNull { it.height }

    val overlaysBottomBar = bottomBarHeight == null || fabPosition == FabPosition.EndOverlay
    val fabOffsetFromBottom = fabPlacement?.let {
        it.height + FabSpacing.roundToPx() + if (overlaysBottomBar) bottomInset else (bottomBarHeight ?: 0)
    }
    val snackbarBottom = fabOffsetFromBottom ?: bottomBarHeight ?: bottomInset
    val snackbarOffsetFromBottom = if (snackbarHeight == 0) 0 else snackbarHeight + snackbarBottom

    contentPadding.paddingHolder = contentPadding(
        insets = contentWindowInsets.asPaddingValues(this),
        topBarHeight = topBarHeight.takeIf { topBarPlaceables.isNotEmpty() },
        bottomBarHeight = bottomBarHeight,
    )

    val bodyContentPlaceables = subcompose(ScaffoldLayoutContent.MainContent) { slots.content(contentPadding) }
        .map { it.measure(looseConstraints) }

    return layout(layoutWidth, layoutHeight) {
        topBarPlaceables.forEach { it.place(0, 0, zIndex = TOP_BAR_Z_INDEX) }
        bodyContentPlaceables.forEach { it.place(0, 0, zIndex = CONTENT_Z_INDEX) }
        snackbarPlaceables.forEach {
            it.place(
                x = (layoutWidth - snackbarWidth + leftInset - rightInset) / 2,
                y = layoutHeight - snackbarOffsetFromBottom,
                zIndex = SNACKBAR_Z_INDEX,
            )
        }
        fabPlaceables.forEach {
            it.place(fabPlacement?.left ?: 0, layoutHeight - (fabOffsetFromBottom ?: 0), zIndex = FAB_Z_INDEX)
        }
        bottomBarPlaceables.forEach {
            it.place(0, layoutHeight - (bottomBarHeight ?: 0), zIndex = BOTTOM_BAR_Z_INDEX)
        }
    }
}

private fun SubcomposeMeasureScope.contentPadding(
    insets: PaddingValues,
    topBarHeight: Int?,
    bottomBarHeight: Int?,
): PaddingValues = PaddingValues(
    top = topBarHeight?.toDp() ?: insets.calculateTopPadding(),
    bottom = bottomBarHeight?.toDp() ?: insets.calculateBottomPadding(),
    start = insets.calculateStartPadding(layoutDirection),
    end = insets.calculateEndPadding(layoutDirection),
)

private fun SubcomposeMeasureScope.fabPlacement(
    fabPlaceables: List<Placeable>,
    fabPosition: FabPosition,
    layoutWidth: Int,
    leftInset: Int,
    rightInset: Int,
): FabPlacement? {
    if (fabPlaceables.isEmpty()) return null

    val fabWidth = fabPlaceables.maxOf { it.width }
    val fabHeight = fabPlaceables.maxOf { it.height }
    val spacing = FabSpacing.roundToPx()
    val leftAligned = spacing + leftInset
    val rightAligned = layoutWidth - spacing - fabWidth - rightInset
    val isLtr = layoutDirection == LayoutDirection.Ltr

    val left = when (fabPosition) {
        FabPosition.Start -> if (isLtr) leftAligned else rightAligned
        FabPosition.End, FabPosition.EndOverlay -> if (isLtr) rightAligned else leftAligned
        FabPosition.Center -> (layoutWidth - fabWidth + leftInset - rightInset) / 2
    }

    return FabPlacement(left = left, height = fabHeight)
}

private enum class ScaffoldLayoutContent {
    TopBar,
    MainContent,
    Snackbar,
    Fab,
    BottomBar,
}

private val FabSpacing = 16.dp

private const val CONTENT_Z_INDEX = 0f
private const val TOP_BAR_Z_INDEX = 1f
private const val SNACKBAR_Z_INDEX = 2f
private const val BOTTOM_BAR_Z_INDEX = 3f
private const val FAB_Z_INDEX = 4f
