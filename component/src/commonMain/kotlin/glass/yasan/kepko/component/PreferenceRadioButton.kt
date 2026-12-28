package glass.yasan.kepko.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import glass.yasan.kepko.icons.Icons
import glass.yasan.kepko.foundation.theme.KepkoTheme

@Composable
public fun PreferenceRadioButton(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: Painter,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
    badge: Badge? = null,
    reverse: Boolean = false,
) {
    PreferenceRadioButton(
        title = title,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        description = description,
        enabled = enabled,
        badge = badge,
        reverse = reverse,
        leadingContent = {
            Icon(
                painter = leadingIcon,
                contentDescription = null,
            )
        },
    )
}

@Composable
public fun PreferenceRadioButton(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
    leadingContent: @Composable () -> Unit = {},
    badge: Badge? = null,
    reverse: Boolean = false,
) {
    val radio: @Composable () -> Unit = {
        RadioButton(
            enabled = enabled,
            selected = selected,
            onClick = onClick,
            minimumInteractiveComponentSize = 0.dp,
            modifier = Modifier
                .padding(vertical = 12.dp)
                .focusProperties { canFocus = false },
        )
    }
    val leading = if (reverse) radio else leadingContent
    val trailing = if (reverse) leadingContent else radio

    PreferenceContainer(
        title = title,
        description = description,
        onClick = onClick,
        enabled = enabled,
        badge = badge,
        modifier = modifier,
        leadingContent = leading,
        trailingContent = trailing,
    )
}

@PreviewWithTest
@Composable
internal fun PreferenceRadioButtonLightPreview() {
    KepkoTheme(palette = LIGHT) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun PreferenceRadioButtonDarkPreview() {
    KepkoTheme(palette = DARK) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun PreferenceRadioButtonBlackPreview() {
    KepkoTheme(palette = BLACK) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun PreferenceRadioButtonSolarizedLightPreview() {
    KepkoTheme(palette = SOLARIZED_LIGHT) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun PreferenceRadioButtonSolarizedDarkPreview() {
    KepkoTheme(palette = SOLARIZED_DARK) { PreviewContent() }
}

@Composable
private fun PreviewContent() {
    val badges = arrayOf(Badge.new, null)
    val descriptions = arrayOf(
        "Lorem ipsum dolor sit amet, consectetur adipiscing elit.",
        null
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .background(KepkoTheme.colors.midground)
            .padding(vertical = 16.dp),
    ) {
        badges.forEachIndexed { annotationIndex, badge ->
            descriptions.forEachIndexed { descriptionIndex, description ->
                PreferenceRadioButton(
                    title = "PreferenceRadioButton",
                    selected = annotationIndex != 1 || descriptionIndex != 1,
                    onClick = {},
                    leadingIcon = Icons.asterisk,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    description = description,
                    badge = badge,
                )
            }
        }
        PreferenceRadioButton(
            title = "Preference RadioButton",
            selected = false,
            onClick = {},
            enabled = false,
            leadingIcon = Icons.asterisk,
            reverse = true,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}
