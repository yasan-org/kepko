package glass.yasan.kepko.component

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import glass.yasan.kepko.component.SheetValue.Expanded
import glass.yasan.kepko.component.SheetValue.Hidden
import glass.yasan.kepko.component.SheetValue.PartiallyExpanded

/**
 * The state of a [ModalBottomSheet]. Create one with [rememberModalBottomSheetState].
 */
@Stable
public class SheetState internal constructor(
    internal val skipPartiallyExpanded: Boolean,
    internal val positionalThreshold: () -> Float,
    internal val velocityThreshold: () -> Float,
    initialValue: SheetValue,
    internal val confirmValueChange: (SheetValue) -> Boolean,
) {

    @Suppress("DEPRECATION")
    internal val anchoredDraggableState: AnchoredDraggableState<SheetValue> =
        AnchoredDraggableState(initialValue = initialValue, confirmValueChange = confirmValueChange)

    /** The value the sheet last settled at. */
    public val currentValue: SheetValue
        get() = anchoredDraggableState.settledValue

    /** The value the sheet is moving to, or [currentValue] when it is at rest. */
    public val targetValue: SheetValue
        get() = anchoredDraggableState.targetValue

    /** Whether any part of the sheet is on screen. */
    public val isVisible: Boolean
        get() = anchoredDraggableState.currentValue != Hidden

    /** Whether the sheet is animating to a value. */
    public val isAnimationRunning: Boolean
        get() = anchoredDraggableState.isAnimationRunning

    /** Whether the sheet has been measured and can expand. */
    public val hasExpandedState: Boolean
        get() = anchoredDraggableState.anchors.hasPositionFor(Expanded)

    /** Whether the content is tall enough for the sheet to rest half open. */
    public val hasPartiallyExpandedState: Boolean
        get() = anchoredDraggableState.anchors.hasPositionFor(PartiallyExpanded)

    internal val offset: Float
        get() = anchoredDraggableState.offset

    /**
     * The distance of the sheet's top edge from the top of its container, in pixels.
     *
     * @throws IllegalStateException if read before the sheet was first laid out.
     */
    public fun requireOffset(): Float = anchoredDraggableState.requireOffset()

    /** Fully expands the sheet. */
    public suspend fun expand() {
        if (confirmValueChange(Expanded)) animateTo(Expanded, ShowSpec)
    }

    /**
     * Moves the sheet to its half open position.
     *
     * @throws IllegalStateException if the state was created with `skipPartiallyExpanded`.
     */
    public suspend fun partialExpand() {
        check(!skipPartiallyExpanded) { "This sheet skips the partially expanded state." }
        if (confirmValueChange(PartiallyExpanded)) animateTo(PartiallyExpanded, HideSpec)
    }

    /** Opens the sheet half way when its content allows that, and fully otherwise. */
    public suspend fun show() {
        val target = if (hasPartiallyExpandedState) PartiallyExpanded else Expanded
        if (confirmValueChange(target)) animateTo(target, ShowSpec)
    }

    /** Hides the sheet. */
    public suspend fun hide() {
        if (confirmValueChange(Hidden)) animateTo(Hidden, HideSpec)
    }

    private suspend fun animateTo(targetValue: SheetValue, animationSpec: FiniteAnimationSpec<Float>) {
        anchoredDraggableState.animateTo(targetValue, animationSpec)
    }

    /** Lets [flingBehavior] move the sheet, and returns the velocity it consumed. */
    internal suspend fun anchoredDrag(flingBehavior: FlingBehavior, initialVelocity: Float): Float {
        var consumedVelocity = 0f
        anchoredDraggableState.anchoredDrag {
            val scrollScope = object : ScrollScope {
                override fun scrollBy(pixels: Float): Float {
                    val anchors = anchoredDraggableState.anchors
                    val current = if (offset.isNaN()) 0f else offset
                    val newOffset = (current + pixels).coerceIn(anchors.minPosition(), anchors.maxPosition())
                    val consumed = newOffset - offset
                    dragTo(newOffset)
                    return consumed
                }
            }
            consumedVelocity = with(flingBehavior) { scrollScope.performFling(initialVelocity) }
        }
        return consumedVelocity
    }

    internal companion object {

        val ShowSpec: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 700f)
        val HideSpec: FiniteAnimationSpec<Float> = spring(dampingRatio = 1f, stiffness = 3800f)

        fun Saver(
            skipPartiallyExpanded: Boolean,
            positionalThreshold: () -> Float,
            velocityThreshold: () -> Float,
            confirmValueChange: (SheetValue) -> Boolean,
        ): Saver<SheetState, SheetValue> = Saver(
            save = { it.currentValue },
            restore = { savedValue ->
                SheetState(
                    skipPartiallyExpanded = skipPartiallyExpanded,
                    positionalThreshold = positionalThreshold,
                    velocityThreshold = velocityThreshold,
                    initialValue = savedValue,
                    confirmValueChange = confirmValueChange,
                )
            },
        )
    }
}

/**
 * Creates and remembers the state of a [ModalBottomSheet].
 *
 * @param skipPartiallyExpanded whether a tall sheet opens fully right away, instead of stopping half way first.
 * @param confirmValueChange called before the sheet moves to a value. Return false to veto the change.
 */
@Composable
public fun rememberModalBottomSheetState(
    skipPartiallyExpanded: Boolean = false,
    confirmValueChange: (SheetValue) -> Boolean = { true },
): SheetState {
    val density = LocalDensity.current
    val positionalThreshold = { with(density) { PositionalThreshold.toPx() } }
    val velocityThreshold = { with(density) { SheetVelocityThreshold.toPx() } }

    return rememberSaveable(
        skipPartiallyExpanded,
        confirmValueChange,
        saver = SheetState.Saver(skipPartiallyExpanded, positionalThreshold, velocityThreshold, confirmValueChange),
    ) {
        SheetState(
            skipPartiallyExpanded = skipPartiallyExpanded,
            positionalThreshold = positionalThreshold,
            velocityThreshold = velocityThreshold,
            initialValue = Hidden,
            confirmValueChange = confirmValueChange,
        )
    }
}

private val PositionalThreshold = 56.dp
internal val SheetVelocityThreshold = 125.dp
