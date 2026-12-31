package glass.yasan.kepko.foundation.color

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MinimumInteractiveLeftAlignmentLine
import androidx.compose.material3.MinimumInteractiveTopAlignmentLine
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
internal class MinimumInteractiveComponentSizeTest {

    @Test
    fun whenChildIsSmallerThanMinimum_thenPublishesCenteredAlignmentOffsets() {
        var left = Int.MIN_VALUE
        var top = Int.MIN_VALUE

        runDesktopComposeUiTest {
            setContent {
                Layout(
                    content = {
                        Box(
                            modifier = Modifier
                                .kepkoMinimumInteractiveComponentSize()
                                .size(width = 10.dp, height = 5.dp),
                        )
                    },
                ) { measurables, constraints ->
                    val placeable = measurables.single().measure(constraints)
                    left = placeable[MinimumInteractiveLeftAlignmentLine]
                    top = placeable[MinimumInteractiveTopAlignmentLine]
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                }
            }
        }

        assertTrue(left > 0)
        assertTrue(top > left)
    }

    @Test
    fun whenChildExceedsMinimumOnAxis_thenPublishesZeroAlignmentOffsetForThatAxis() {
        var left = Int.MIN_VALUE
        var top = Int.MIN_VALUE

        runDesktopComposeUiTest {
            setContent {
                Layout(
                    content = {
                        Box(
                            modifier = Modifier
                                .kepkoMinimumInteractiveComponentSize()
                                .size(width = 60.dp, height = 5.dp),
                        )
                    },
                ) { measurables, constraints ->
                    val placeable = measurables.single().measure(constraints)
                    left = placeable[MinimumInteractiveLeftAlignmentLine]
                    top = placeable[MinimumInteractiveTopAlignmentLine]
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                }
            }
        }

        assertEquals(0, left)
        assertTrue(top > 0)
    }

    @Test
    fun whenSmallPositiveMinimumRoundsToZeroPixels_thenPublishesZeroAlignmentOffsets() {
        var left = Int.MIN_VALUE
        var top = Int.MIN_VALUE

        runDesktopComposeUiTest {
            setContent {
                CompositionLocalProvider(
                    LocalDensity provides Density(1f),
                    LocalMinimumInteractiveComponentSize provides 0.1.dp,
                ) {
                    Layout(
                        content = {
                            Box(
                                modifier = Modifier
                                    .kepkoMinimumInteractiveComponentSize()
                                    .size(0.dp),
                            )
                        },
                    ) { measurables, constraints ->
                        val placeable = measurables.single().measure(constraints)
                        left = placeable[MinimumInteractiveLeftAlignmentLine]
                        top = placeable[MinimumInteractiveTopAlignmentLine]
                        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                    }
                }
            }
        }

        assertEquals(0, left)
        assertEquals(0, top)
    }
}
