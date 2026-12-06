package glass.yasan.kepko.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import glass.yasan.kepko.foundation.border.borderStrokeFor
import glass.yasan.kepko.foundation.color.contentColorFor
import glass.yasan.kepko.foundation.color.getLayerColors
import glass.yasan.kepko.foundation.theme.KepkoTheme
import glass.yasan.kepko.resource.Fonts

public object ButtonPrimitiveDefaults {
    public val ContentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 8.dp)

    public val MinWidth: Dp = 58.dp

    public val MinHeight: Dp = 40.dp

    @Composable
    public fun contentPadding(
        contentPadding: PaddingValues = ContentPadding,
    ): PaddingValues = contentPadding

    public val containerColor: Color
        @Composable
        @ReadOnlyComposable
        get() = KepkoTheme.colors.foreground

    @Composable
    public fun contentColor(containerColor: Color): Color = contentColorFor(containerColor)

    public val disabledContentColor: Color
        @Composable
        @ReadOnlyComposable
        get() = KepkoTheme.colors.contentDisabled

    @Composable
    public fun disabledContainerColor(containerColor: Color): Color =
        if (containerColor in KepkoTheme.colors.getLayerColors()) {
            containerColor
        } else {
            KepkoTheme.colors.foreground
        }

    public val shape: Shape
        @Composable
        @ReadOnlyComposable
        get() = KepkoTheme.shapes.extraLarge

    @Composable
    public fun border(containerColor: Color): BorderStroke? = borderStrokeFor(containerColor)

    public val textStyle: TextStyle
        @Composable
        get() = TextStyle(
            fontFamily = Fonts.rubikFontFamily(),
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.1.sp,
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.None,
            ),
        )

    public val indication: Indication
        @Composable
        @ReadOnlyComposable
        get() = LocalIndication.current
}
