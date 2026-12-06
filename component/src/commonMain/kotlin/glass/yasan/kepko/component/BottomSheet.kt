package glass.yasan.kepko.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import glass.yasan.kepko.component.SheetValue.Expanded
import glass.yasan.kepko.component.SheetValue.Hidden
import glass.yasan.kepko.component.SheetValue.PartiallyExpanded
import glass.yasan.kepko.resource.Strings
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The sheet itself: a surface that can be dragged between the anchors of [state].
 */
@Composable
internal fun BottomSheet(
    state: SheetState,
    onDismissRequest: () -> Unit,
    gesturesEnabled: Boolean,
    style: BottomSheetStyle,
    dragHandle: @Composable (() -> Unit)?,
    contentWindowInsets: @Composable () -> WindowInsets,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val paneTitle = Strings.bottomSheet
    val flingBehavior = rememberSheetFlingBehavior(state, onDismissRequest)
    val nestedScroll = remember(state, flingBehavior) { SheetNestedScrollConnection(state, flingBehavior) }

    Surface(
        modifier = modifier
            .widthIn(max = style.maxWidth)
            .fillMaxWidth()
            .then(if (gesturesEnabled) Modifier.nestedScroll(nestedScroll) else Modifier)
            .then(SheetAnchorsElement(state))
            .anchoredDraggable(
                state = state.anchoredDraggableState,
                orientation = Orientation.Vertical,
                enabled = gesturesEnabled && state.currentValue != Hidden,
                flingBehavior = flingBehavior,
            )
            .semantics {
                this.paneTitle = paneTitle
                traversalIndex = 0f
            }
            .overshootScale(state, grow = true),
        shape = style.shape,
        color = style.containerColor,
        contentColor = style.contentColor,
        tonalElevation = style.tonalElevation,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(contentWindowInsets())
                .overshootScale(state, grow = false),
        ) {
            if (dragHandle != null) {
                SheetDragHandle(state, onDismissRequest, gesturesEnabled, dragHandle)
            }
            content()
        }
    }
}

@Composable
private fun SheetDragHandle(
    state: SheetState,
    onDismissRequest: () -> Unit,
    gesturesEnabled: Boolean,
    dragHandle: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val dismissLabel = Strings.bottomSheetDismiss
    val expandLabel = Strings.bottomSheetExpand
    val collapseLabel = Strings.bottomSheetCollapse
    val animateToDismiss: () -> Unit = {
        if (state.confirmValueChange(Hidden)) {
            scope.launch { state.hide() }.invokeOnCompletion { if (!state.isVisible) onDismissRequest() }
        }
    }

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .clickable {
                    when (state.currentValue) {
                        Expanded -> animateToDismiss()
                        PartiallyExpanded -> scope.launch { state.expand() }
                        Hidden -> scope.launch { state.show() }
                    }
                }
                .semantics(mergeDescendants = true) {
                    if (!gesturesEnabled) return@semantics
                    dismiss(dismissLabel) {
                        animateToDismiss()
                        true
                    }
                    if (state.currentValue == PartiallyExpanded) {
                        expand(expandLabel) {
                            scope.launch { state.expand() }
                            true
                        }
                    } else if (state.hasPartiallyExpandedState) {
                        collapse(collapseLabel) {
                            scope.launch { state.partialExpand() }
                            true
                        }
                    }
                },
        ) { dragHandle() }
    }
}

/**
 * Flings the sheet to the closest anchor, slowing down flings that would slam it into the bottom of the screen.
 */
@Composable
private fun rememberSheetFlingBehavior(state: SheetState, onDismissRequest: () -> Unit): FlingBehavior {
    val viewConfiguration = LocalViewConfiguration.current
    val density = LocalDensity.current
    val anchoredFling = AnchoredDraggableDefaults.flingBehavior(
        state = state.anchoredDraggableState,
        positionalThreshold = { _ -> state.positionalThreshold() },
        animationSpec = SheetState.ShowSpec,
    )

    return remember(anchoredFling, state, viewConfiguration, density) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                val maxVelocity = viewConfiguration.maximumFlingVelocity
                var velocity = initialVelocity.coerceIn(-maxVelocity, maxVelocity)
                val anchors = state.anchoredDraggableState.anchors
                if (velocity > 0f && anchors.hasPositionFor(Hidden)) {
                    val distanceToFloor = max(0f, anchors.positionOf(Hidden) - state.requireOffset())
                    val dampeningZone = with(density) { BoundaryDampeningZone.toPx() }
                    if (distanceToFloor < dampeningZone) {
                        val factor = distanceToFloor / dampeningZone
                        velocity *= factor * factor
                        val threshold = state.velocityThreshold()
                        if (initialVelocity >= threshold) velocity = max(velocity, threshold)
                    }
                }
                return try {
                    with(anchoredFling) { performFling(velocity) }
                } finally {
                    if (!state.isVisible) onDismissRequest()
                }
            }
        }
    }
}

/**
 * Hands scrolls the sheet's content did not use to the sheet, so a scrolled list drags the sheet once it hits its end.
 */
private class SheetNestedScrollConnection(
    private val state: SheetState,
    private val flingBehavior: FlingBehavior,
) : NestedScrollConnection {

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (available.y < 0 && source == NestedScrollSource.UserInput) consume(available.y) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (source == NestedScrollSource.UserInput && available.y != 0f) consume(available.y) else Offset.Zero

    override suspend fun onPreFling(available: Velocity): Velocity {
        val minAnchor = state.anchoredDraggableState.anchors.minPosition()
        return if (available.y < 0 && state.requireOffset() > minAnchor) {
            state.anchoredDrag(flingBehavior, available.y)
            available
        } else {
            Velocity.Zero
        }
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
        Velocity(consumed.x, state.anchoredDrag(flingBehavior, available.y))

    private fun consume(delta: Float): Offset =
        Offset(x = 0f, y = state.anchoredDraggableState.dispatchRawDelta(delta))
}

/**
 * Derives the anchors from the measured size of the sheet and places the sheet at the state's offset.
 */
private data class SheetAnchorsElement(private val state: SheetState) : ModifierNodeElement<SheetAnchorsNode>() {

    override fun create(): SheetAnchorsNode = SheetAnchorsNode(state)

    override fun update(node: SheetAnchorsNode) {
        node.state = state
    }
}

private class SheetAnchorsNode(var state: SheetState) : Modifier.Node(), LayoutModifierNode {

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        val (anchors, target) = sheetAnchors(state, IntSize(placeable.width, placeable.height), constraints)
        state.anchoredDraggableState.updateAnchors(anchors, target)

        return layout(placeable.width, placeable.height) {
            val offset = state.offset
            if (offset.isNaN()) return@layout
            withMotionFrameOfReferencePlacement { placeable.place(0, offset.roundToInt()) }
        }
    }
}

private fun sheetAnchors(
    state: SheetState,
    sheetSize: IntSize,
    constraints: Constraints,
): Pair<DraggableAnchors<SheetValue>, SheetValue> {
    val fullHeight = constraints.maxHeight.toFloat()
    val sheetHeight = sheetSize.height.toFloat()
    val anchors = DraggableAnchors {
        Hidden at fullHeight
        if (!state.skipPartiallyExpanded && sheetHeight > fullHeight / 2f) {
            PartiallyExpanded at fullHeight / 2f
        }
        if (sheetHeight != 0f) {
            Expanded at max(0f, fullHeight - sheetHeight)
        }
    }
    val target = when (state.targetValue) {
        Hidden -> Hidden
        PartiallyExpanded -> anchors.firstAvailable(PartiallyExpanded, Expanded)
        Expanded -> anchors.firstAvailable(Expanded)
    }
    return anchors to target
}

private fun DraggableAnchors<SheetValue>.firstAvailable(vararg values: SheetValue): SheetValue =
    values.firstOrNull { hasPositionFor(it) } ?: Hidden

/**
 * Stretches the sheet when it is dragged above its topmost anchor, and with [grow] false undoes that for its content.
 */
private fun Modifier.overshootScale(state: SheetState, grow: Boolean): Modifier = graphicsLayer {
    val anchored: AnchoredDraggableState<SheetValue> = state.anchoredDraggableState
    val topAnchor = anchored.anchors.minPosition()
    val overflow = if (anchored.offset < topAnchor) topAnchor - anchored.offset else 0f
    val stretch = if (overflow > 0f) (size.height + overflow) / size.height else 1f
    scaleY = if (grow) stretch else 1f / stretch
    transformOrigin = TransformOrigin(pivotFractionX = 0.5f, pivotFractionY = 0f)
}

private val BoundaryDampeningZone = 125.dp
