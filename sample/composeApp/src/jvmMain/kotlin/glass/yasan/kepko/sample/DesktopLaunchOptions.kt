package glass.yasan.kepko.sample

import java.io.File

internal const val DATA_DIR_ARGUMENT = "--data-dir"
internal const val LABEL_ARGUMENT = "--label"
internal const val DEBUG_ARGUMENT = "--debug"

/**
 * Desktop-only options for running several copies of the app side by side, for example from separate worktrees:
 * each can point at its own preferences directory and show a label in its window title.
 */
internal data class DesktopLaunchOptions(
    val dataDirectory: File? = null,
    val label: String? = null,
    val isDebug: Boolean = false,
) {
    /**
     * `Kepko`, `Kepko <label>`, `Kepko (Debug)`, or `Kepko <label> (Debug)`.
     */
    fun windowTitle(appName: String): String = buildString {
        append(appName)
        label?.let { append(' ').append(it) }
        if (isDebug) append(" (Debug)")
    }

    companion object {
        /**
         * Reads [DATA_DIR_ARGUMENT], [LABEL_ARGUMENT] and [DEBUG_ARGUMENT]. A relative data directory is resolved
         * against [workingDirectory], and a leading `~` against the user's home.
         *
         * @throws IllegalArgumentException when an argument is unknown or misses its value.
         */
        fun parse(
            args: Array<String>,
            workingDirectory: File = File(System.getProperty("user.dir")),
            home: File = File(System.getProperty("user.home")),
        ): DesktopLaunchOptions {
            var dataDirectory: File? = null
            var label: String? = null
            var isDebug = false

            var index = 0
            while (index < args.size) {
                val argument = args[index++]
                val name = argument.substringBefore('=')
                val inlineValue = if ('=' in argument) argument.substringAfter('=') else null

                fun value(): String {
                    val value = if (inlineValue != null) {
                        inlineValue
                    } else {
                        val next = args.getOrNull(index++)
                        require(next != null && !next.startsWith("--")) { "$name needs a value" }
                        next
                    }
                    require(value.isNotEmpty()) { "$name needs a value" }
                    return value
                }

                when (name) {
                    DATA_DIR_ARGUMENT -> dataDirectory = resolveDataDirectory(value(), workingDirectory, home)
                    LABEL_ARGUMENT -> label = value().trim().also {
                        require(it.isNotEmpty()) { "$name can't be blank" }
                    }
                    DEBUG_ARGUMENT -> {
                        require(inlineValue == null) { "$DEBUG_ARGUMENT takes no value" }
                        isDebug = true
                    }
                    else -> throw IllegalArgumentException("Unknown argument: $argument")
                }
            }

            return DesktopLaunchOptions(
                dataDirectory = dataDirectory,
                label = label,
                isDebug = isDebug,
            )
        }

        private fun resolveDataDirectory(value: String, workingDirectory: File, home: File): File {
            val expanded = when {
                value == "~" -> home.path
                value.startsWith("~/") || value.startsWith("~\\") -> File(home, value.drop(2)).path
                else -> value
            }
            val file = File(expanded)

            return (if (file.isAbsolute) file else File(workingDirectory, expanded)).absoluteFile.normalize()
        }
    }
}
