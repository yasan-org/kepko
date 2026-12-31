package glass.yasan.kepko.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
internal class IconTest {

    @Test
    fun whenSizeIsUnspecifiedAndPainterHasNoIntrinsicSize_thenUsesDefaultIconSize() {
        val painter = object : Painter() {
            override val intrinsicSize: Size = Size.Unspecified

            override fun DrawScope.onDraw() = Unit
        }

        runDesktopComposeUiTest {
            setContent {
                Icon(
                    painter = painter,
                    contentDescription = null,
                    modifier = Modifier.testTag("icon"),
                    size = Dp.Unspecified,
                )
            }

            onNodeWithTag("icon")
                .assertWidthIsEqualTo(24.dp)
                .assertHeightIsEqualTo(24.dp)
        }
    }
}
