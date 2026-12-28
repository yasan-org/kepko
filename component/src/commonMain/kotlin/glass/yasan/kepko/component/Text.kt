package glass.yasan.kepko.component

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text as Material3Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import glass.yasan.kepko.foundation.theme.KepkoTheme
import glass.yasan.kepko.strings.Strings

@Composable
public fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    lineHeight: TextUnit = TextUnit.Unspecified,
) {
    Material3Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        lineHeight = lineHeight,
    )
}

@Composable
public fun Text(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
) {
    Material3Text(
        text = text,
        modifier = modifier,
        color = color,
        style = style,
        textAlign = textAlign,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
    )
}

@PreviewWithTest
@Composable
internal fun TextLightPreview() {
    KepkoTheme(palette = LIGHT) { TextPreviewContent() }
}

@PreviewWithTest
@Composable
internal fun TextDarkPreview() {
    KepkoTheme(palette = DARK) { TextPreviewContent() }
}

@PreviewWithTest
@Composable
internal fun TextBlackPreview() {
    KepkoTheme(palette = BLACK) { TextPreviewContent() }
}

@PreviewWithTest
@Composable
internal fun TextSolarizedLightPreview() {
    KepkoTheme(palette = SOLARIZED_LIGHT) { TextPreviewContent() }
}

@PreviewWithTest
@Composable
internal fun TextSolarizedDarkPreview() {
    KepkoTheme(palette = SOLARIZED_DARK) { TextPreviewContent() }
}

@Composable
private fun TextPreviewContent() {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .background(KepkoTheme.colors.foreground)
            .padding(16.dp),
    ) {
        Text(text = Strings.preferencePaletteTitle)
        Text(text = Strings.preferenceDarkPaletteTitle, fontWeight = FontWeight.Bold)
        Text(text = Strings.colorPaletteSystem, fontSize = 12.sp)
        Text(text = Strings.colorPaletteDarkSolarized, fontSize = 24.sp)
        Text(text = Strings.preferenceDarkPaletteDescription, maxLines = 1)
    }
}
