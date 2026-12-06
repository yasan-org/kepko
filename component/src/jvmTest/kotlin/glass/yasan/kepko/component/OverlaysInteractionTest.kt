package glass.yasan.kepko.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import glass.yasan.kepko.foundation.annotation.ExperimentalKepkoApi
import glass.yasan.kepko.foundation.system.ModalBottomSheetProperties
import glass.yasan.kepko.foundation.theme.KepkoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class, ExperimentalKepkoApi::class)
internal class OverlaysInteractionTest {

    @Test
    fun givenModalBottomSheet_whenComposed_thenItExpandsAndShowsItsContent() {
        runDesktopComposeUiTest {
            lateinit var state: SheetState
            setContent {
                KepkoTheme {
                    state = rememberModalBottomSheetState()
                    ModalBottomSheet(onDismissRequest = {}, sheetState = state) { Text("Sheet content") }
                }
            }
            waitForIdle()

            onNodeWithText("Sheet content").assertExists()
            assertTrue(state.isVisible)
            assertEquals(SheetValue.Expanded, state.currentValue)
            assertFalse(state.hasPartiallyExpandedState)
        }
    }

    @Test
    fun givenTallModalBottomSheet_whenComposed_thenItStopsHalfWay() {
        runDesktopComposeUiTest {
            lateinit var state: SheetState
            setContent {
                KepkoTheme {
                    state = rememberModalBottomSheetState()
                    ModalBottomSheet(onDismissRequest = {}, sheetState = state) { Box(Modifier.height(TALL)) }
                }
            }
            waitForIdle()

            assertEquals(SheetValue.PartiallyExpanded, state.currentValue)
        }
    }

    @Test
    fun givenTallModalBottomSheetThatSkipsPartiallyExpanded_whenComposed_thenItExpands() {
        runDesktopComposeUiTest {
            lateinit var state: SheetState
            setContent {
                KepkoTheme {
                    state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    ModalBottomSheet(onDismissRequest = {}, sheetState = state) { Box(Modifier.height(TALL)) }
                }
            }
            waitForIdle()

            assertEquals(SheetValue.Expanded, state.currentValue)
        }
    }

    @Test
    fun givenModalBottomSheet_whenScrimIsClicked_thenItHidesAndRequestsDismissal() {
        runDesktopComposeUiTest {
            var dismissals = 0
            lateinit var state: SheetState
            setContent {
                KepkoTheme {
                    state = rememberModalBottomSheetState()
                    ModalBottomSheet(onDismissRequest = { dismissals++ }, sheetState = state) { Text("Sheet content") }
                }
            }
            waitForIdle()

            onNodeWithContentDescription("Close sheet").performClick()
            waitForIdle()

            assertFalse(state.isVisible)
            assertEquals(1, dismissals)
        }
    }

    @Test
    fun givenModalBottomSheetThatIgnoresOutsideClicks_thenTheScrimIsNotClickable() {
        runDesktopComposeUiTest {
            setContent {
                KepkoTheme {
                    ModalBottomSheet(
                        onDismissRequest = {},
                        properties = ModalBottomSheetProperties(shouldDismissOnClickOutside = false),
                    ) { Text("Sheet content") }
                }
            }
            waitForIdle()

            onNodeWithContentDescription("Close sheet").assertDoesNotExist()
        }
    }

    @Test
    fun givenModalBottomSheetThatVetoesHiding_whenScrimIsClicked_thenItStaysOpen() {
        runDesktopComposeUiTest {
            var dismissals = 0
            lateinit var state: SheetState
            setContent {
                KepkoTheme {
                    state = rememberModalBottomSheetState(confirmValueChange = { it != SheetValue.Hidden })
                    ModalBottomSheet(onDismissRequest = { dismissals++ }, sheetState = state) { Text("Sheet content") }
                }
            }
            waitForIdle()

            onNodeWithContentDescription("Close sheet").performClick()
            waitForIdle()

            assertTrue(state.isVisible)
            assertEquals(0, dismissals)
        }
    }

    @Test
    fun givenAlertDialog_whenButtonsAreClicked_thenTheirCallbacksRun() {
        runDesktopComposeUiTest {
            var confirmed by mutableStateOf(0)
            var dismissed by mutableStateOf(0)
            setContent {
                KepkoTheme {
                    AlertDialog(
                        onDismissRequest = {},
                        confirmButtonText = "Confirm",
                        onConfirmClick = { confirmed++ },
                        dismissButtonText = "Cancel",
                        onDismissClick = { dismissed++ },
                        title = "Title",
                        text = "Body",
                    )
                }
            }
            waitForIdle()

            onNodeWithText("Title").assertExists()
            onNodeWithText("Body").assertExists()
            onNodeWithText("Confirm", ignoreCase = true).performClick()
            onNodeWithText("Cancel", ignoreCase = true).performClick()

            assertEquals(1, confirmed)
            assertEquals(1, dismissed)
        }
    }

    private companion object {
        val TALL = 2000.dp
    }
}
