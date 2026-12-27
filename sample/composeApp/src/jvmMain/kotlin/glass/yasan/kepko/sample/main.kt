package glass.yasan.kepko.sample

import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import glass.yasan.kepko.composeapp.generated.resources.Res
import glass.yasan.kepko.composeapp.generated.resources.app_icon
import glass.yasan.kepko.composeapp.generated.resources.app_name
import glass.yasan.kepko.foundation.system.enableAdaptiveTitleBar
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

fun main(args: Array<String>) {
    if (SMOKE_TEST_ARGUMENT in args) {
        runSmokeTest()
        return
    }

    enableAdaptiveTitleBar()
    application {
        val icon by rememberUpdatedState(painterResource(Res.drawable.app_icon))

        Window(
            onCloseRequest = ::exitApplication,
            title = stringResource(Res.string.app_name),
            icon = icon,
        ) {
            SampleApp()
        }
    }
}
