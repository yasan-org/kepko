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
public fun PreferenceCheckbox(
    title: String,
    checked: Boolean,
    leadingIcon: Painter,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
    badge: Badge? = null,
) {
    PreferenceCheckbox(
        title = title,
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        description = description,
        enabled = enabled,
        badge = badge,
        leadingContent = {
            Icon(
                painter = leadingIcon,
                contentDescription = null,
            )
        },
    )
}

@Composable
public fun PreferenceCheckbox(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
    leadingContent: @Composable () -> Unit = {},
    badge: Badge? = null,
) {
    PreferenceContainer(
        title = title,
        description = description,
        onClick = { onCheckedChange(!checked) },
        enabled = enabled,
        badge = badge,
        modifier = modifier,
        leadingContent = leadingContent,
        trailingContent = {
            Checkbox(
                enabled = enabled,
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.focusProperties { canFocus = false },
            )
        }
    )
}

@PreviewWithTest
@Composable
internal fun PreferenceCheckboxLightPreview() {
    KepkoTheme(palette = LIGHT) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun PreferenceCheckboxDarkPreview() {
    KepkoTheme(palette = DARK) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun PreferenceCheckboxBlackPreview() {
    KepkoTheme(palette = BLACK) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun PreferenceCheckboxSolarizedLightPreview() {
    KepkoTheme(palette = SOLARIZED_LIGHT) { PreviewContent() }
}

@PreviewWithTest
@Composable
internal fun PreferenceCheckboxSolarizedDarkPreview() {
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
        badges.forEach { badge ->
            descriptions.forEach { description ->
                PreferenceCheckbox(
                    title = "PreferenceCheckbox",
                    description = description,
                    checked = true,
                    enabled = true,
                    onCheckedChange = {},
                    badge = badge,
                    leadingIcon = Icons.asterisk,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}
