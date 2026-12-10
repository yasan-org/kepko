package glass.yasan.kepko.detekt.rules

import dev.detekt.api.Config
import dev.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class UnusedScaffoldPaddingTest {
    @Test
    fun reportsDiscardedPaddingAcrossCallAndArgumentForms() {
        val sources = listOf(
            """
            import $SCAFFOLD
            fun screen() { Scaffold("Title") { Text("Body") } }
            """,
            """
            import $SCAFFOLD as Layout
            fun screen() { Layout("Title", onBackClick = {}, content = { _ -> Text("Body") }) }
            """,
            """
            fun screen() { $SCAFFOLD(topBar = {}, bottomBar = {}) { padding -> Text("Body") } }
            """,
            """
            package glass.yasan.kepko.component
            fun screen() { Scaffold(topBar = {}, content = ({ Text("Body") })) }
            """,
            """
            import $SCAFFOLD
            fun screen() {
                Scaffold(modifier, {}, {}, {}, {}, position, container, color, insets, { Text("Body") })
            }
            """,
            """
            import $SCAFFOLD
            fun screen() {
                Scaffold("Title", modifier, {}, {}, {}, {}, {}, position, container, color, insets,
                    badge, subtitle, align, false, { Text("Body") })
            }
            """,
            """
            import $SCAFFOLD
            fun screen() {
                Scaffold("Title", {}, modifier, icon, {}, {}, {}, {}, position, container, color, insets,
                    badge, subtitle, align, false, { Text("Body") })
            }
            """,
        )
        sources.forEach { assertEquals(1, lint(it).size, it) }
    }

    @Test
    fun reportsTheContentLambdaOnce() {
        val finding = lint(
            """
            import $SCAFFOLD
            fun screen() {
                Scaffold(
                    topBar = { Title() },
                    bottomBar = { Actions() },
                    content = { _ -> Text("Body") },
                )
            }
            """,
        ).single()

        assertEquals("{ _ -> Text(\"Body\") }", finding.entity.ktElement.text)
        assertEquals("Use the padding provided by Kepko Scaffold in its content.", finding.message)
    }

    @Test
    fun acceptsReadsForwardingAndVisibleCaptures() {
        val bodies = listOf(
            "Scaffold(\"Title\") { Body(Modifier.padding(it)) }",
            "Scaffold(topBar = {}, content = { padding -> Body(padding = padding) })",
            "Scaffold(\"Title\", {}) { padding -> run { Body(padding) } }",
            "Scaffold(\"Title\") { values.map { value -> Body(it, value) } }",
            "Scaffold(\"Title\") { run { Body(it) } }",
            "Scaffold(\"Title\") { padding -> val padding = copy(padding); Body(padding) }",
            "Scaffold(topBar = { Title() }, bottomBar = { Actions() }, content = ::Body)",
        )
        bodies.forEach { assertEquals(0, lint("import $SCAFFOLD\nfun screen() { $it }").size, it) }
    }

    @Test
    fun ignoresReferencesToOtherDeclarations() {
        val bodies = listOf(
            "Scaffold(\"Title\") { padding -> values.map { padding -> Body(padding) } }",
            "Scaffold(\"Title\") { padding -> val padding = other; Body(padding) }",
            "Scaffold(\"Title\") { padding -> for (padding in values) Body(padding) }",
            "Scaffold(\"Title\") { padding -> val (padding) = pair; Body(padding) }",
            "Scaffold(\"Title\") { padding -> fun nested(padding: Int) = Body(padding); nested(1) }",
            "Scaffold(\"Title\") { padding -> Body(padding = other.padding) }",
            "Scaffold(\"Title\") { values.map { it -> Body(it) } }",
            """Scaffold("Title") { Scaffold("Nested") { Body(it) } }""",
        )
        bodies.forEach { assertEquals(1, lint("import $SCAFFOLD\nfun screen() { $it }").size, it) }
    }

    @Test
    fun ignoresOtherOrShadowedScaffolds() {
        val sources = listOf(
            "import androidx.compose.material3.Scaffold\nfun screen() { Scaffold { Text() } }",
            "import glass.yasan.kepko.component.*\nfun screen() { Scaffold { Text() } }",
            "fun screen() { androidx.compose.material3.Scaffold { Text() } }",
            "import $SCAFFOLD\nfun screen() { layout.Scaffold { Text() } }",
            "import $SCAFFOLD as Layout\nfun screen(Layout: LayoutFactory) { Layout { Text() } }",
            """
            import $SCAFFOLD
            fun screen() {
                fun Scaffold(content: () -> Unit) = content()
                Scaffold { Text() }
            }
            """,
            """
            import $SCAFFOLD
            class Screen {
                fun draw() { Scaffold { Text() } }
                fun Scaffold(content: () -> Unit) = content()
            }
            """,
            """
            package glass.yasan.kepko.component
            import other.Scaffold
            fun screen() { Scaffold { Text() } }
            """,
            "fun screen(glass: LayoutFactory) { $SCAFFOLD { Text() } }",
        )
        sources.forEach { assertEquals(0, lint(it).size, it) }
    }

    private fun lint(code: String) = UnusedScaffoldPadding(Config.empty).lint(code.trimIndent(), compile = false)

    companion object {
        private const val SCAFFOLD = "glass.yasan.kepko.component.Scaffold"
    }
}
