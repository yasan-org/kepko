package glass.yasan.kepko.component

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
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
import glass.yasan.kepko.foundation.color.LocalContentColor
import glass.yasan.kepko.foundation.theme.KepkoTheme
import glass.yasan.kepko.foundation.typography.LocalTextStyle
import glass.yasan.kepko.resource.Fonts
import glass.yasan.kepko.resource.Strings

@Composable
public fun TextMono(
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
    val style = LocalTextStyle.current
    val contentColor = LocalContentColor.current

    BasicText(
        text = text,
        modifier = modifier,
        style = style.merge(
            color = color.takeOrElse { style.color.takeOrElse { contentColor } },
            fontFamily = Fonts.rubikMonoFontFamily(),
            fontSize = fontSize,
            fontStyle = fontStyle,
            fontWeight = fontWeight,
            textAlign = textAlign ?: TextAlign.Unspecified,
            lineHeight = lineHeight,
        ),
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
    )
}

@PreviewWithTest
@Composable
internal fun TextMonoLightPreview() {
    KepkoTheme(palette = LIGHT) { TextMonoPreviewContent() }
}

@PreviewWithTest
@Composable
internal fun TextMonoDarkPreview() {
    KepkoTheme(palette = DARK) { TextMonoPreviewContent() }
}

@PreviewWithTest
@Composable
internal fun TextMonoBlackPreview() {
    KepkoTheme(palette = BLACK) { TextMonoPreviewContent() }
}

@PreviewWithTest
@Composable
internal fun TextMonoSolarizedLightPreview() {
    KepkoTheme(palette = SOLARIZED_LIGHT) { TextMonoPreviewContent() }
}

@PreviewWithTest
@Composable
internal fun TextMonoSolarizedDarkPreview() {
    KepkoTheme(palette = SOLARIZED_DARK) { TextMonoPreviewContent() }
}

@Composable
private fun TextMonoPreviewContent() {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .background(KepkoTheme.colors.foreground)
            .padding(16.dp),
    ) {
        TextMono(text = Strings.preferenceLightPaletteTitle)
        TextMono(text = Strings.preferenceBadgeActive, fontWeight = FontWeight.Bold)
        TextMono(text = Strings.colorPaletteLightSolarized, fontSize = 12.sp)
        TextMono(text = Strings.preferenceGrayscaleTitle, fontSize = 24.sp)
        TextMono(text = Strings.preferenceLightPaletteDescription, maxLines = 1)
    }
}
