package glass.yasan.kepko.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import glass.yasan.kepko.foundation.theme.KepkoTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
internal class TypedApiInteractionTest {

    @Test
    fun givenTextButton_whenClicked_thenOnClickIsCalled() {
        runDesktopComposeUiTest {
            var clicks = 0
            setContent {
                KepkoTheme {
                    TextButton(onClick = { clicks++ }, content = { Text("Go") }, modifier = Modifier.testTag(TAG))
                }
            }

            onNodeWithTag(TAG).performClick()

            assertEquals(1, clicks)
        }
    }

    @Test
    fun givenDisabledTextButton_whenClicked_thenOnClickIsNotCalled() {
        runDesktopComposeUiTest {
            var clicks = 0
            setContent {
                KepkoTheme {
                    TextButton(
                        onClick = { clicks++ },
                        content = { Text("Go") },
                        enabled = false,
                        modifier = Modifier.testTag(TAG),
                    )
                }
            }

            onNodeWithTag(TAG).assertIsNotEnabled().performClick()

            assertEquals(0, clicks)
        }
    }

    @Test
    fun givenTextField_whenTextIsTyped_thenValueChanges() {
        runDesktopComposeUiTest {
            var value by mutableStateOf("")
            setContent {
                KepkoTheme {
                    TextField(
                        value = value,
                        onValueChange = { value = it },
                        label = "Name",
                        modifier = Modifier.testTag(TAG),
                    )
                }
            }

            onNodeWithTag(TAG).performTextInput("Kepko")
            waitForIdle()

            assertEquals("Kepko", value)
            onNodeWithTag(TAG).assertIsFocused()
            onNodeWithText("Name").assertExists()
        }
    }

    @Test
    fun givenOutlinedTextField_whenTextIsTyped_thenValueChanges() {
        runDesktopComposeUiTest {
            var value by mutableStateOf("")
            setContent {
                KepkoTheme {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        label = "Name",
                        placeholder = { Text("Placeholder") },
                        modifier = Modifier.testTag(TAG),
                    )
                }
            }

            onNodeWithTag(TAG).performTextInput("Kepko")
            waitForIdle()

            assertEquals("Kepko", value)
            onNodeWithText("Placeholder").assertDoesNotExist()
        }
    }

    @Test
    fun givenEmptyTextFieldWithoutLabel_thenPlaceholderIsShown() {
        runDesktopComposeUiTest {
            setContent {
                KepkoTheme {
                    TextField(value = "", onValueChange = {}, placeholder = { Text("Placeholder") })
                }
            }

            onNodeWithText("Placeholder").assertExists()
        }
    }

    @Test
    fun givenTextFieldInError_thenErrorIsExposedToAccessibility() {
        runDesktopComposeUiTest {
            setContent {
                KepkoTheme {
                    TextField(value = "x", onValueChange = {}, isError = true, modifier = Modifier.testTag(TAG))
                }
            }

            onNodeWithTag(TAG).assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Invalid input"))
        }
    }

    @Test
    fun givenDisabledTextField_thenItIsNotEnabled() {
        runDesktopComposeUiTest {
            setContent {
                KepkoTheme {
                    TextField(value = "x", onValueChange = {}, enabled = false, modifier = Modifier.testTag(TAG))
                }
            }

            onNodeWithTag(TAG).assertIsNotEnabled().assertTextEquals("x")
        }
    }

    @Test
    fun givenScaffoldWithBars_thenContentPaddingMatchesBarHeights() {
        runDesktopComposeUiTest {
            var padding by mutableStateOf(PaddingValues(0.dp))
            setContent {
                KepkoTheme {
                    Scaffold(
                        topBar = { Box(Modifier.height(TOP_BAR_HEIGHT)) },
                        bottomBar = { Box(Modifier.height(BOTTOM_BAR_HEIGHT)) },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    ) { contentPadding ->
                        padding = contentPadding
                        Box(Modifier.fillMaxSize())
                    }
                }
            }
            waitForIdle()

            // The scaffold draws a divider under the top bar, which counts towards its height.
            assertEquals(true, padding.calculateTopPadding() >= TOP_BAR_HEIGHT)
            assertEquals(BOTTOM_BAR_HEIGHT, padding.calculateBottomPadding())
        }
    }

    @Test
    fun givenScaffoldWithFab_thenFabFollowsItsPosition() {
        runDesktopComposeUiTest {
            var position by mutableStateOf(FabPosition.End)
            setContent {
                KepkoTheme {
                    Scaffold(
                        topBar = {},
                        floatingActionButton = { Box(Modifier.size(FAB_SIZE).testTag(TAG)) },
                        floatingActionButtonPosition = position,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        modifier = Modifier.testTag(ROOT_TAG),
                    ) { contentPadding -> Box(Modifier.fillMaxSize().padding(contentPadding)) }
                }
            }

            val root = onNodeWithTag(ROOT_TAG).getUnclippedBoundsInRoot()
            assertDpEquals(root.right - FAB_SPACING, onNodeWithTag(TAG).getUnclippedBoundsInRoot().right)
            assertDpEquals(root.bottom - FAB_SPACING, onNodeWithTag(TAG).getUnclippedBoundsInRoot().bottom)

            position = FabPosition.Start
            waitForIdle()

            assertDpEquals(root.left + FAB_SPACING, onNodeWithTag(TAG).getUnclippedBoundsInRoot().left)
        }
    }

    private fun assertDpEquals(expected: Dp, actual: Dp) {
        assertEquals(expected.value, actual.value, absoluteTolerance = 0.5f)
    }

    private companion object {
        const val TAG = "target"
        const val ROOT_TAG = "root"
        val TOP_BAR_HEIGHT = 40.dp
        val BOTTOM_BAR_HEIGHT = 30.dp
        val FAB_SIZE = 56.dp
        val FAB_SPACING = 16.dp
    }
}
