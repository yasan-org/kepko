package glass.yasan.kepko.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import glass.yasan.kepko.foundation.annotation.ExperimentalKepkoApi
import glass.yasan.kepko.foundation.system.DialogScrimEffect
import glass.yasan.kepko.foundation.system.withScrimColor
import glass.yasan.kepko.foundation.theme.KepkoTheme
import glass.yasan.kepko.resource.Strings

@ExperimentalKepkoApi
@Composable
public fun BasicAlertDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit,
) {
    val scrimColor = KepkoTheme.colors.scrim

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties.withScrimColor(scrimColor),
    ) {
        val paneTitle = Strings.dialog

        DialogScrimEffect(scrimColor)
        Box(
            modifier = modifier
                .sizeIn(minWidth = DialogMinWidth, maxWidth = DialogMaxWidth)
                .semantics { this.paneTitle = paneTitle },
            propagateMinConstraints = true,
        ) {
            content()
        }
    }
}

private val DialogMinWidth = 280.dp
private val DialogMaxWidth = 560.dp
