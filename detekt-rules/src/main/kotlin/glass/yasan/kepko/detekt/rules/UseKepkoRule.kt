package glass.yasan.kepko.detekt.rules

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import dev.detekt.api.RuleName
import org.jetbrains.kotlin.psi.KtImportDirective

/**
 * Reports imports of Compose and Material declarations that have a Kepko counterpart.
 */
public class UseKepkoRule(
    config: Config,
) : Rule(
    config,
    "Forbids imports of Compose and Material declarations that have a Kepko counterpart.",
) {

    override val ruleName: RuleName = RuleName(RULE_NAME)

    override fun visitImportDirective(importDirective: KtImportDirective) {
        super.visitImportDirective(importDirective)

        if (importDirective.isAllUnder) return
        val imported = importDirective.importedFqName?.asString() ?: return
        val replacement = REPLACEMENTS[imported] ?: return
        report(
            Finding(
                entity = Entity.from(importDirective),
                message = "Use `$replacement` instead of `$imported`.",
            ),
        )
    }

    public companion object {
        public const val RULE_NAME: String = "UseKepko"

        private const val MATERIAL3 = "androidx.compose.material3"
        private const val COMPONENT = "glass.yasan.kepko.component"
        private const val KEPKO_THEME = "glass.yasan.kepko.foundation.theme.KepkoTheme"
        private const val IS_SYSTEM_IN_DARK_THEME = "glass.yasan.kepko.foundation.theme.isSystemInDarkTheme"

        internal val REPLACEMENTS: Map<String, String> = mapOf(
            "$MATERIAL3.Button" to "$COMPONENT.Button",
            "$MATERIAL3.Checkbox" to "$COMPONENT.Checkbox",
            "$MATERIAL3.CircularProgressIndicator" to "$COMPONENT.CircularProgressIndicator",
            "$MATERIAL3.CircularWavyProgressIndicator" to "$COMPONENT.CircularProgressIndicator",
            "$MATERIAL3.HorizontalDivider" to "$COMPONENT.HorizontalDivider",
            "$MATERIAL3.Icon" to "$COMPONENT.Icon",
            "$MATERIAL3.LinearProgressIndicator" to "$COMPONENT.LinearProgressIndicator",
            "$MATERIAL3.LinearWavyProgressIndicator" to "$COMPONENT.LinearProgressIndicator",
            "$MATERIAL3.MaterialTheme" to KEPKO_THEME,
            "$MATERIAL3.ModalBottomSheet" to "$COMPONENT.ModalBottomSheet",
            "$MATERIAL3.RadioButton" to "$COMPONENT.RadioButton",
            "$MATERIAL3.Scaffold" to "$COMPONENT.Scaffold",
            "$MATERIAL3.Slider" to "$COMPONENT.Slider",
            "$MATERIAL3.Surface" to "$COMPONENT.Surface",
            "$MATERIAL3.Switch" to "$COMPONENT.Switch",
            "$MATERIAL3.Text" to "$COMPONENT.Text",
            "$MATERIAL3.TextField" to "$COMPONENT.TextField",
            "$MATERIAL3.VerticalDivider" to "$COMPONENT.VerticalDivider",
            "$MATERIAL3.contentColorFor" to "glass.yasan.kepko.foundation.color.contentColorFor",
            "androidx.compose.foundation.shape.CircleShape" to "$KEPKO_THEME.shapes.circle",
            "androidx.compose.foundation.isSystemInDarkTheme" to IS_SYSTEM_IN_DARK_THEME,
            "io.github.kdroidfilter.platformtools.darkmodedetector.isSystemInDarkMode" to IS_SYSTEM_IN_DARK_THEME,
        )
    }
}
