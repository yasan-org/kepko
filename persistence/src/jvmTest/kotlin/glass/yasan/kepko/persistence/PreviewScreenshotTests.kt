package glass.yasan.kepko.persistence

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.takahirom.roborazzi.captureRoboImage
import sergio.sastre.composable.preview.scanner.jvm.JvmAnnotationScanner
import kotlin.test.Test

internal class PreviewScreenshotTests {

    companion object {
        // The scanner's JVM module is deprecated without a replacement for desktop previews.
        @Suppress("DEPRECATION")
        private val previews by lazy {
            JvmAnnotationScanner("glass.yasan.kepko.persistence.PreviewWithTest")
                .scanPackageTrees("glass.yasan.kepko.persistence")
                .getPreviews()
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun screenshotTests() {
        previews.forEach { preview ->
            runDesktopComposeUiTest {
                setContent {
                    preview()
                }
                onRoot().captureRoboImage(
                    filePath = "src/jvmTest/snapshots/${preview.methodName}.png",
                )
            }
        }
    }
}
