package glass.yasan.kepko.component

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * The colors a [TextField] or an [OutlinedTextField] uses in each of its states.
 *
 * Create one with [TextFieldDefaults.colors] or [OutlinedTextFieldDefaults.colors]. The indicator
 * colors are the bottom line of a [TextField] and the border of an [OutlinedTextField].
 */
@Immutable
public data class TextFieldColors(
    val focusedContainerColor: Color,
    val unfocusedContainerColor: Color,
    val disabledContainerColor: Color,
    val errorContainerColor: Color,
    val focusedTextColor: Color,
    val unfocusedTextColor: Color,
    val disabledTextColor: Color,
    val errorTextColor: Color,
    val cursorColor: Color,
    val errorCursorColor: Color,
    val focusedIndicatorColor: Color,
    val unfocusedIndicatorColor: Color,
    val disabledIndicatorColor: Color,
    val errorIndicatorColor: Color,
    val focusedLabelColor: Color,
    val unfocusedLabelColor: Color,
    val disabledLabelColor: Color,
    val errorLabelColor: Color,
    val focusedPlaceholderColor: Color,
    val unfocusedPlaceholderColor: Color,
    val disabledPlaceholderColor: Color,
    val errorPlaceholderColor: Color,
    val focusedLeadingIconColor: Color,
    val unfocusedLeadingIconColor: Color,
    val disabledLeadingIconColor: Color,
    val errorLeadingIconColor: Color,
    val focusedTrailingIconColor: Color,
    val unfocusedTrailingIconColor: Color,
    val disabledTrailingIconColor: Color,
    val errorTrailingIconColor: Color,
    val focusedPrefixColor: Color,
    val unfocusedPrefixColor: Color,
    val disabledPrefixColor: Color,
    val errorPrefixColor: Color,
    val focusedSuffixColor: Color,
    val unfocusedSuffixColor: Color,
    val disabledSuffixColor: Color,
    val errorSuffixColor: Color,
) {

    internal fun containerColor(enabled: Boolean, isError: Boolean, focused: Boolean): Color = when {
        !enabled -> disabledContainerColor
        isError -> errorContainerColor
        focused -> focusedContainerColor
        else -> unfocusedContainerColor
    }

    internal fun textColor(enabled: Boolean, isError: Boolean, focused: Boolean): Color = when {
        !enabled -> disabledTextColor
        isError -> errorTextColor
        focused -> focusedTextColor
        else -> unfocusedTextColor
    }

    internal fun indicatorColor(enabled: Boolean, isError: Boolean, focused: Boolean): Color = when {
        !enabled -> disabledIndicatorColor
        isError -> errorIndicatorColor
        focused -> focusedIndicatorColor
        else -> unfocusedIndicatorColor
    }

    internal fun labelColor(enabled: Boolean, isError: Boolean, focused: Boolean): Color = when {
        !enabled -> disabledLabelColor
        isError -> errorLabelColor
        focused -> focusedLabelColor
        else -> unfocusedLabelColor
    }

    internal fun placeholderColor(enabled: Boolean, isError: Boolean, focused: Boolean): Color = when {
        !enabled -> disabledPlaceholderColor
        isError -> errorPlaceholderColor
        focused -> focusedPlaceholderColor
        else -> unfocusedPlaceholderColor
    }

    internal fun leadingIconColor(enabled: Boolean, isError: Boolean, focused: Boolean): Color = when {
        !enabled -> disabledLeadingIconColor
        isError -> errorLeadingIconColor
        focused -> focusedLeadingIconColor
        else -> unfocusedLeadingIconColor
    }

    internal fun trailingIconColor(enabled: Boolean, isError: Boolean, focused: Boolean): Color = when {
        !enabled -> disabledTrailingIconColor
        isError -> errorTrailingIconColor
        focused -> focusedTrailingIconColor
        else -> unfocusedTrailingIconColor
    }

    internal fun prefixColor(enabled: Boolean, isError: Boolean, focused: Boolean): Color = when {
        !enabled -> disabledPrefixColor
        isError -> errorPrefixColor
        focused -> focusedPrefixColor
        else -> unfocusedPrefixColor
    }

    internal fun suffixColor(enabled: Boolean, isError: Boolean, focused: Boolean): Color = when {
        !enabled -> disabledSuffixColor
        isError -> errorSuffixColor
        focused -> focusedSuffixColor
        else -> unfocusedSuffixColor
    }

    internal fun cursorColor(isError: Boolean): Color = if (isError) errorCursorColor else cursorColor
}
