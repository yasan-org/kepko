package glass.yasan.kepko.sample

import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import glass.yasan.kepko.composeapp.generated.resources.Res
import glass.yasan.kepko.composeapp.generated.resources.app_icon
import glass.yasan.kepko.composeapp.generated.resources.app_name
import glass.yasan.kepko.foundation.system.enableAdaptiveTitleBar
import glass.yasan.kepko.persistence.KepkoDesktopPersistence
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    if (SMOKE_TEST_ARGUMENT in args) {
        runSmokeTest()
        return
    }

    val launchOptions = try {
        DesktopLaunchOptions.parse(args)
    } catch (error: IllegalArgumentException) {
        System.err.println("${error.message}\nUsage: --data-dir <path> --label <name> --debug")
        exitProcess(1)
    }

    launchOptions.dataDirectory?.let { directory ->
        if (!directory.isDirectory && !directory.mkdirs() && !directory.isDirectory) {
            System.err.println("Can't create preferences directory: $directory")
            exitProcess(1)
        }
        KepkoDesktopPersistence.dataDirectory = directory
        println("Preferences directory: $directory")
    }

    enableAdaptiveTitleBar()
    application {
        val icon by rememberUpdatedState(painterResource(Res.drawable.app_icon))

        Window(
            onCloseRequest = ::exitApplication,
            title = launchOptions.windowTitle(stringResource(Res.string.app_name)),
            icon = icon,
        ) {
            SampleApp()
        }
    }
}
