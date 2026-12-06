package glass.yasan.kepko.detekt.rules

import dev.detekt.api.Config
import dev.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class UseKepkoRuleTest {
    companion object {
        private const val NO_FINDINGS = 0
        private const val ONE_FINDING = 1

        private val reportedImports = listOf(
            "androidx.compose.material3.Button",
            "androidx.compose.material3.Checkbox",
            "androidx.compose.material3.CircularProgressIndicator",
            "androidx.compose.material3.CircularWavyProgressIndicator",
            "androidx.compose.material3.HorizontalDivider",
            "androidx.compose.material3.Icon",
            "androidx.compose.material3.LinearProgressIndicator",
            "androidx.compose.material3.LinearWavyProgressIndicator",
            "androidx.compose.material3.MaterialTheme",
            "androidx.compose.material3.ModalBottomSheet",
            "androidx.compose.material3.RadioButton",
            "androidx.compose.material3.Scaffold",
            "androidx.compose.material3.Slider",
            "androidx.compose.material3.Surface",
            "androidx.compose.material3.Switch",
            "androidx.compose.material3.Text",
            "androidx.compose.material3.TextField",
            "androidx.compose.material3.VerticalDivider",
            "androidx.compose.material3.contentColorFor",
            "androidx.compose.foundation.shape.CircleShape",
            "androidx.compose.foundation.isSystemInDarkTheme",
            "io.github.kdroidfilter.platformtools.darkmodedetector.isSystemInDarkMode",
        )
    }

    @Test
    fun givenEachListedImport_whenLinting_thenReportsIt() {
        // given
        val subject = UseKepkoRule(config = Config.empty)

        reportedImports.forEach { import ->
            // when
            val findings = subject.lint("import $import", compile = false)

            // then
            assertEquals(ONE_FINDING, findings.size, import)
        }
    }

    @Test
    fun givenTheListInTheTest_whenComparingWithTheRule_thenTheyCoverTheSameImports() {
        // then
        assertEquals(reportedImports.toSet(), UseKepkoRule.REPLACEMENTS.keys)
    }

    @Test
    fun givenAliasedListedImport_whenLinting_thenReportsIt() {
        // given
        val subject = UseKepkoRule(config = Config.empty)
        val code = "import androidx.compose.material3.Text as Material3Text"

        // when
        val findings = subject.lint(code, compile = false)

        // then
        assertEquals(ONE_FINDING, findings.size)
    }

    @Test
    fun givenUnlistedMaterialImport_whenLinting_thenReportsNoFindings() {
        // given
        val subject = UseKepkoRule(config = Config.empty)
        val code = """
            import androidx.compose.material3.DropdownMenu
            import androidx.compose.material3.TextFieldDefaults
            import androidx.compose.material3.*
        """.trimIndent()

        // when
        val findings = subject.lint(code, compile = false)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenKepkoImport_whenLinting_thenReportsNoFindings() {
        // given
        val subject = UseKepkoRule(config = Config.empty)
        val code = """
            import glass.yasan.kepko.component.Button
            import glass.yasan.kepko.foundation.theme.KepkoTheme
            import glass.yasan.kepko.foundation.theme.isSystemInDarkTheme
        """.trimIndent()

        // when
        val findings = subject.lint(code, compile = false)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenListedImports_whenLinting_thenTheMessageNamesTheReplacement() {
        // given
        val subject = UseKepkoRule(config = Config.empty)
        val code = """
            import androidx.compose.material3.Button
            import androidx.compose.material3.MaterialTheme
            import androidx.compose.foundation.isSystemInDarkTheme
        """.trimIndent()

        // when
        val messages = subject.lint(code, compile = false).map { finding -> finding.message }

        // then
        assertEquals(
            listOf(
                "Use `glass.yasan.kepko.component.Button` instead of `androidx.compose.material3.Button`.",
                "Use `glass.yasan.kepko.foundation.theme.KepkoTheme` instead of " +
                    "`androidx.compose.material3.MaterialTheme`.",
                "Use `glass.yasan.kepko.foundation.theme.isSystemInDarkTheme` instead of " +
                    "`androidx.compose.foundation.isSystemInDarkTheme`.",
            ),
            messages,
        )
    }
}
