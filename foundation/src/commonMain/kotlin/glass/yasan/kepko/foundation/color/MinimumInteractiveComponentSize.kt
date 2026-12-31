package glass.yasan.kepko.foundation.color

import androidx.compose.material3.MinimumInteractiveLeftAlignmentLine
import androidx.compose.material3.MinimumInteractiveTopAlignmentLine
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import kotlin.math.roundToInt
import androidx.compose.material3.LocalMinimumInteractiveComponentSize as Material3LocalMinimumInteractiveComponentSize

/**
 * The smallest size an interactive component takes up in layout, so that it stays easy to hit.
 *
 * Provide `0.dp` or [Dp.Unspecified] to switch the reservation off.
 */
internal val LocalMinimumInteractiveComponentSize: ProvidableCompositionLocal<Dp>
    get() = Material3LocalMinimumInteractiveComponentSize

@Composable
public fun ProvideLocalMinimumInteractiveComponentSize(
    size: Dp?,
    content: @Composable () -> Unit,
) {
    if (size != null) {
        CompositionLocalProvider(
            value = LocalMinimumInteractiveComponentSize provides size,
        ) {
            content()
        }
    } else {
        content()
    }
}

/**
 * Reserves at least the configured minimum interactive component size in each dimension, and centers the element in
 * that space when it measures smaller.
 *
 * Apply it before any size modifier of the element itself, so that only the reserved space grows.
 */
@Stable
public fun Modifier.kepkoMinimumInteractiveComponentSize(): Modifier = this then MinimumInteractiveComponentSizeElement

private object MinimumInteractiveComponentSizeElement :
    ModifierNodeElement<MinimumInteractiveComponentSizeNode>() {

    override fun create(): MinimumInteractiveComponentSizeNode = MinimumInteractiveComponentSizeNode()

    override fun update(node: MinimumInteractiveComponentSizeNode) = Unit

    override fun InspectorInfo.inspectableProperties() {
        name = "kepkoMinimumInteractiveComponentSize"
    }

    override fun hashCode(): Int = 0

    override fun equals(other: Any?): Boolean = other === this
}

private class MinimumInteractiveComponentSizeNode :
    Modifier.Node(),
    CompositionLocalConsumerModifierNode,
    LayoutModifierNode {

    private var alignmentLinesCache: MutableMap<AlignmentLine, Int>? = null

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val size = currentValueOf(LocalMinimumInteractiveComponentSize)
        val minimumEnabled = isAttached && size.isSpecified && size > 0.dp
        val minimum = if (minimumEnabled) size.roundToPx() else 0
        val placeable = measurable.measure(constraints)
        val width = maxOf(placeable.width, minimum)
        val height = maxOf(placeable.height, minimum)

        if (minimumEnabled) {
            updateAlignmentLines(minimum, placeable)
        } else {
            alignmentLinesCache?.clear()
        }

        return layout(
            width = width,
            height = height,
            alignmentLines = alignmentLinesCache ?: emptyMap(),
        ) {
            placeable.place(
                x = ((width - placeable.width) / 2f).roundToInt(),
                y = ((height - placeable.height) / 2f).roundToInt(),
            )
        }
    }

    private fun updateAlignmentLines(minimum: Int, placeable: Placeable) {
        val cache = alignmentLinesCache
            ?: LinkedHashMap<AlignmentLine, Int>(2).also { alignmentLinesCache = it }
        cache[MinimumInteractiveLeftAlignmentLine] =
            ((minimum - placeable.width) / 2f).roundToInt().coerceAtLeast(0)
        cache[MinimumInteractiveTopAlignmentLine] =
            ((minimum - placeable.height) / 2f).roundToInt().coerceAtLeast(0)
    }
}
