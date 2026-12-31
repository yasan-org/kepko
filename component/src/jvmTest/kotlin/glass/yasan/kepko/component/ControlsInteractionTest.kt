package glass.yasan.kepko.component

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import glass.yasan.kepko.foundation.theme.KepkoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
internal class ControlsInteractionTest {

    @Test
    fun givenUncheckedCheckbox_whenClicked_thenItIsChecked() {
        runDesktopComposeUiTest {
            var checked by mutableStateOf(false)
            setContent {
                KepkoTheme {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { checked = it },
                        modifier = Modifier.testTag(TAG),
                    )
                }
            }

            onNodeWithTag(TAG).assertIsOff().performClick().assertIsOn()

            assertTrue(checked)
        }
    }

    @Test
    fun givenDisabledCheckbox_whenClicked_thenItStaysUnchecked() {
        runDesktopComposeUiTest {
            var checked by mutableStateOf(false)
            setContent {
                KepkoTheme {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { checked = it },
                        enabled = false,
                        modifier = Modifier.testTag(TAG),
                    )
                }
            }

            onNodeWithTag(TAG).assertIsNotEnabled().performClick().assertIsOff()

            assertEquals(false, checked)
        }
    }

    @Test
    fun givenUncheckedSwitch_whenClickedTwice_thenItTogglesBothWays() {
        runDesktopComposeUiTest {
            var checked by mutableStateOf(false)
            setContent {
                KepkoTheme {
                    Switch(
                        checked = checked,
                        onCheckedChange = { checked = it },
                        modifier = Modifier.testTag(TAG),
                    )
                }
            }

            onNodeWithTag(TAG).assertIsOff().performClick().assertIsOn()
            assertTrue(checked)

            onNodeWithTag(TAG).performClick().assertIsOff()
            assertEquals(false, checked)
        }
    }

    @Test
    fun givenUnselectedRadioButton_whenClicked_thenItIsSelected() {
        runDesktopComposeUiTest {
            var selected by mutableStateOf(false)
            setContent {
                KepkoTheme {
                    RadioButton(
                        selected = selected,
                        onClick = { selected = true },
                        modifier = Modifier.testTag(TAG),
                    )
                }
            }

            onNodeWithTag(TAG).performClick().assertIsSelected()

            assertTrue(selected)
        }
    }

    @Test
    fun givenSlider_whenClickedAtItsEnds_thenValueIsAtTheEndsOfTheRange() {
        runDesktopComposeUiTest {
            var value by mutableFloatStateOf(0.5f)
            setContent {
                KepkoTheme {
                    Slider(
                        value = value,
                        onValueChange = { value = it },
                        valueRange = 0f..10f,
                        modifier = Modifier.testTag(TAG).width(200.dp),
                    )
                }
            }

            onNodeWithTag(TAG).performTouchInput { click(Offset(x = centerX + HALF_WIDTH_PX - 1f, y = centerY)) }
            waitForIdle()
            assertEquals(10f, value)

            onNodeWithTag(TAG).performTouchInput { click(Offset(x = centerX - HALF_WIDTH_PX + 1f, y = centerY)) }
            waitForIdle()
            assertEquals(0f, value)
        }
    }

    @Test
    fun givenSlider_whenDraggedToTheRight_thenValueGrowsAndChangeIsFinished() {
        runDesktopComposeUiTest {
            var value by mutableFloatStateOf(0f)
            var finishedCount = 0
            setContent {
                KepkoTheme {
                    Slider(
                        value = value,
                        onValueChange = { value = it },
                        onValueChangeFinished = { finishedCount++ },
                        modifier = Modifier.testTag(TAG).width(200.dp),
                    )
                }
            }

            onNodeWithTag(TAG).performTouchInput {
                swipeRight(startX = centerX - HALF_WIDTH_PX + 2f, endX = centerX + HALF_WIDTH_PX - 1f)
            }
            waitForIdle()

            // The drag only starts once the pointer has moved past the touch slop, so it ends that much short.
            assertTrue(value > 0.9f)
            assertEquals(1, finishedCount)
        }
    }

    @Test
    fun givenSliderWithSteps_whenClickedBetweenSteps_thenValueSnapsToTheClosestStep() {
        runDesktopComposeUiTest {
            var value by mutableFloatStateOf(0f)
            setContent {
                KepkoTheme {
                    Slider(
                        value = value,
                        onValueChange = { value = it },
                        valueRange = 0f..4f,
                        steps = 3,
                        modifier = Modifier.testTag(TAG).width(200.dp),
                    )
                }
            }

            onNodeWithTag(TAG).performTouchInput { click(Offset(x = centerX + HALF_WIDTH_PX * 0.1f, y = centerY)) }
            waitForIdle()

            assertEquals(2f, value)
        }
    }

    @Test
    fun givenFocusedSlider_whenArrowAndHomeAndEndKeysArePressed_thenValueFollows() {
        runDesktopComposeUiTest {
            var value by mutableFloatStateOf(2f)
            setContent {
                KepkoTheme {
                    Slider(
                        value = value,
                        onValueChange = { value = it },
                        valueRange = 0f..4f,
                        steps = 3,
                        modifier = Modifier.testTag(TAG).width(200.dp),
                    )
                }
            }

            onNodeWithTag(TAG).requestFocus()

            onNodeWithTag(TAG).performKeyInput { pressKey(Key.DirectionRight) }
            waitForIdle()
            assertEquals(3f, value)

            onNodeWithTag(TAG).performKeyInput { pressKey(Key.DirectionLeft) }
            onNodeWithTag(TAG).performKeyInput { pressKey(Key.DirectionLeft) }
            waitForIdle()
            assertEquals(1f, value)

            onNodeWithTag(TAG).performKeyInput { pressKey(Key.MoveEnd) }
            waitForIdle()
            assertEquals(4f, value)

            onNodeWithTag(TAG).performKeyInput { pressKey(Key.MoveHome) }
            waitForIdle()
            assertEquals(0f, value)
        }
    }

    @Test
    fun givenDisabledSlider_whenClicked_thenValueDoesNotChange() {
        runDesktopComposeUiTest {
            var value by mutableFloatStateOf(0.5f)
            setContent {
                KepkoTheme {
                    Slider(
                        value = value,
                        onValueChange = { value = it },
                        enabled = false,
                        modifier = Modifier.testTag(TAG).width(200.dp),
                    )
                }
            }

            onNodeWithTag(TAG).assertIsNotEnabled().performTouchInput {
                click(Offset(x = centerX - HALF_WIDTH_PX + 1f, y = centerY))
            }
            waitForIdle()

            assertEquals(0.5f, value)
        }
    }

    @Test
    fun givenSlider_whenProgressIsSetThroughSemantics_thenValueSnapsAndIsReported() {
        runDesktopComposeUiTest {
            var value by mutableFloatStateOf(0f)
            setContent {
                KepkoTheme {
                    Slider(
                        value = value,
                        onValueChange = { value = it },
                        valueRange = 0f..4f,
                        steps = 3,
                        modifier = Modifier.testTag(TAG).width(200.dp),
                    )
                }
            }

            onNodeWithTag(TAG).performSemanticsAction(SemanticsActions.SetProgress) { action ->
                check(action(2.8f))
            }
            waitForIdle()

            assertEquals(3f, value)
            onNodeWithTag(TAG).assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo(current = 3f, range = 0f..4f, steps = 3),
                )
            )
        }
    }

    @Test
    fun givenProgressIndicators_whenRendered_thenProgressIsReported() {
        runDesktopComposeUiTest {
            setContent {
                KepkoTheme {
                    LinearProgressIndicator(progress = { 0.25f }, modifier = Modifier.testTag(LINEAR_TAG))
                    CircularProgressIndicator(progress = { 1.5f }, modifier = Modifier.testTag(CIRCULAR_TAG))
                }
            }

            onNodeWithTag(LINEAR_TAG).assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo(current = 0.25f, range = 0f..1f),
                )
            )
            onNodeWithTag(CIRCULAR_TAG).assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo(current = 1f, range = 0f..1f),
                )
            )
        }
    }

    private companion object {
        const val TAG = "control"
        const val LINEAR_TAG = "linear"
        const val CIRCULAR_TAG = "circular"

        // The slider is 200 dp wide at a density of 1. Its semantics bounds are wider than that, so positions are
        // measured from the center.
        const val HALF_WIDTH_PX = 100f
    }
}
