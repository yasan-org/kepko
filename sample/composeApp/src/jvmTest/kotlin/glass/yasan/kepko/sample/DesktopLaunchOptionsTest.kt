package glass.yasan.kepko.sample

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

internal class DesktopLaunchOptionsTest {

    private val root = File(System.getProperty("java.io.tmpdir")).absoluteFile.normalize()
    private val workingDirectory = File(root, "work/kepko/sample/composeApp")
    private val home = File(root, "home/me")

    private fun parse(vararg args: String) = DesktopLaunchOptions.parse(
        args = arrayOf(*args),
        workingDirectory = workingDirectory,
        home = home,
    )

    @Test
    fun givenNoArguments_whenTitleBuilt_thenShowsOnlyTheAppName() {
        assertEquals("Kepko", parse().windowTitle("Kepko"))
    }

    @Test
    fun givenAllOptions_whenTitleBuilt_thenShowsLabelBeforeTheDebugMarker() {
        val options = parse("--label", "feature", "--debug")

        assertEquals("Kepko feature (Debug)", options.windowTitle("Kepko"))
    }

    @Test
    fun givenOnlyADebugRun_whenTitleBuilt_thenShowsTheDebugMarker() {
        assertEquals("Kepko (Debug)", parse("--debug").windowTitle("Kepko"))
    }

    @Test
    fun givenOnlyALabel_whenTitleBuilt_thenShowsItWithoutADebugMarker() {
        assertEquals("Kepko Staging", parse("--label=Staging").windowTitle("Kepko"))
    }

    @Test
    fun givenADataDirectory_whenParsed_thenAcceptsBothSeparateAndInlineValues() {
        val directory = File(root, "tmp/a")

        assertEquals(directory, parse("--data-dir", directory.path).dataDirectory)
        assertEquals(directory, parse("--data-dir=${directory.path}").dataDirectory)
    }

    @Test
    fun givenARelativeOrHomeDataDirectory_whenParsed_thenResolvesIt() {
        assertEquals(
            File(workingDirectory, "local-data"),
            parse("--data-dir", "local-data").dataDirectory,
        )
        assertEquals(
            File(home, ".kepko-worktrees/a"),
            parse("--data-dir", "~/.kepko-worktrees/a").dataDirectory,
        )
    }

    @Test
    fun givenABadArgument_whenParsed_thenRejectsIt() {
        listOf(
            arrayOf("--unknown"),
            arrayOf("--label"),
            arrayOf("--label", " "),
            arrayOf("--label", "--debug"),
            arrayOf("--data-dir"),
            arrayOf("--data-dir", "--debug"),
            arrayOf("--debug=yes"),
        ).forEach { args ->
            assertFailsWith<IllegalArgumentException>(args.joinToString(" ")) {
                DesktopLaunchOptions.parse(args, workingDirectory = workingDirectory, home = home)
            }
        }
    }
}
