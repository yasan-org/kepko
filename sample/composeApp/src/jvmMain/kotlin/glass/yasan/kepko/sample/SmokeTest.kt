package glass.yasan.kepko.sample

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.LocalWindowExceptionHandlerFactory
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowExceptionHandler
import androidx.compose.ui.window.WindowExceptionHandlerFactory
import androidx.compose.ui.window.application
import kotlin.concurrent.thread
import kotlin.system.exitProcess
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay

internal const val SMOKE_TEST_ARGUMENT = "--smoke-test"

private val ScreenTime = 500.milliseconds
private val Timeout = 2.minutes

/**
 * Opens every screen once, then exits with status 0. The first error on the way exits with status 1 instead, as
 * does a run that takes longer than [Timeout].
 *
 * Run on the optimized build, this finds what ProGuard broke: such a class only fails on the screen that first
 * needs it. Only what a screen shows when it opens is covered, not what scrolling or a click would bring up.
 */
@OptIn(ExperimentalComposeUiApi::class)
internal fun runSmokeTest() {
    Thread.setDefaultUncaughtExceptionHandler { _, error -> failSmokeTest(error) }
    thread(isDaemon = true) {
        Thread.sleep(Timeout.inWholeMilliseconds)
        failSmokeTest(IllegalStateException("The smoke test did not finish within $Timeout"))
    }

    // The default handler shows the error in a dialog and keeps the app open.
    val exitOnError = WindowExceptionHandlerFactory { WindowExceptionHandler(::failSmokeTest) }

    application {
        CompositionLocalProvider(LocalWindowExceptionHandlerFactory provides exitOnError) {
            Window(
                onCloseRequest = {
                    failSmokeTest(IllegalStateException("The window was closed before the smoke test finished"))
                },
                title = "Kepko smoke test",
            ) {
                SampleApp { backStack ->
                    LaunchedEffect(backStack) {
                        smokeTestRoutes().forEach { route ->
                            backStack.open(route)
                            delay(ScreenTime)
                            withFrameNanos {}
                            println("Smoke test: opened ${route.path}")
                        }
                        println("Smoke test: passed")
                        exitProcess(0)
                    }
                }
            }
        }
    }
}

private fun smokeTestRoutes(): List<Route> =
    Route.topLevel + sampleProfiles.map { profile -> Route.ProfileTheme(profile.id) }

private fun SnapshotStateList<Route>.open(route: Route) {
    while (size > 1) removeAt(lastIndex)
    if (route != Route.Home) add(route)
}

private fun failSmokeTest(error: Throwable): Nothing {
    System.err.println("Smoke test: failed")
    error.printStackTrace()
    exitProcess(1)
}
