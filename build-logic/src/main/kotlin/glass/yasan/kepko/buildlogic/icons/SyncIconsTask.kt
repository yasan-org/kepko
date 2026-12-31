package glass.yasan.kepko.buildlogic.icons

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault
import java.io.File
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.concurrent.Callable
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors

/**
 * Syncs the icons listed in the manifest into the module.
 *
 * In sync mode it downloads every Material Symbol, writes them as `ic_<name>.xml` vector
 * drawables, deletes `ic_*.xml` drawables that are no longer listed and regenerates the
 * `Icons` object, the `NamedIcon` enum, and the Swift, Rust and .NET packages. Custom icons are
 * checked in as `ic_<name>.xml` drawables and are only validated for presence and included
 * in the generated sources.
 *
 * With [checkOnly] set it changes nothing and fails if anything is out of sync. The check
 * works offline and covers the generated sources and the set of drawables; with [download]
 * it also downloads every icon and compares the drawable contents.
 */
@DisableCachingByDefault(because = "Writes into the source tree and may download icons")
public abstract class SyncIconsTask : DefaultTask() {

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val manifest: RegularFileProperty

    @get:Internal
    public abstract val drawableDirectory: DirectoryProperty

    @get:Internal
    public abstract val sourceDirectory: DirectoryProperty

    @get:Internal
    public abstract val swiftDirectory: DirectoryProperty

    @get:Internal
    public abstract val rustDirectory: DirectoryProperty

    @get:Internal
    public abstract val dotnetDirectory: DirectoryProperty

    @get:Input
    public abstract val projectVersion: Property<String>

    @get:Input
    public abstract val packageName: Property<String>

    @get:Input
    public abstract val resPackageName: Property<String>

    @get:Input
    public abstract val iconsName: Property<String>

    @get:Input
    public abstract val namedIconName: Property<String>

    @get:Input
    public abstract val checkOnly: Property<Boolean>

    @get:Input
    @get:Option(option = "download", description = "checkIcons only: also download every icon and compare the drawable contents.")
    public abstract val download: Property<Boolean>

    private val rootDirectory: File = project.rootDir

    @TaskAction
    public fun sync() {
        val manifestFile = manifest.get().asFile
        val icons = IconManifest.read(manifestFile)
        val drawables = drawableDirectory.get().asFile
        val sources = sourceDirectory.get().asFile
        val swift = swiftDirectory.get().asFile
        val rust = rustDirectory.get().asFile
        val dotnet = dotnetDirectory.get().asFile
        val check = checkOnly.get()
        validateRustVersion(rust)
        validateDotnetVersion(dotnet)
        if (!check && !download.get()) {
            throw GradleException("--no-download only applies to checkIcons. syncIcons always downloads every icon.")
        }

        val missingCustom = icons.filter { it.isCustom }
            .map { drawables.resolve(it.fileName) }
            .filterNot { it.exists() }
        if (missingCustom.isNotEmpty()) {
            throw GradleException(
                "Custom icons must be checked in:\n" +
                    missingCustom.sorted().joinToString("\n") { "  ${it.relativeTo(rootDirectory)}" },
            )
        }

        val expected = linkedMapOf<File, String>()
        val downloaded = if (!check || download.get()) {
            download(icons.filterNot { it.isCustom }).associate { (icon, xml) -> icon to xml }
        } else {
            emptyMap()
        }
        downloaded.forEach { (icon, xml) -> expected[drawables.resolve(icon.fileName)] = xml }
        IconsSourceGenerator.generate(
            packageName.get(),
            resPackageName.get(),
            iconsName.get(),
            namedIconName.get(),
            icons,
        ).forEach {
            expected[sources.resolve(it.relativePath)] = it.toString()
        }

        val drawableContents = icons.associateWith { icon ->
            downloaded[icon] ?: drawables.resolve(icon.fileName).takeIf { it.isFile }?.readText()?.normalizeLineEndings()
        }
        val nativeGenerated = drawableContents.values.none { it == null }
        if (nativeGenerated) {
            val drawableMap = drawableContents.mapValues { it.value!! }
            SwiftIconsGenerator.generate(icons, drawableMap).forEach { (path, text) ->
                expected[swift.resolve(path)] = text
            }
            RustIconsGenerator.generate(icons, drawableMap).forEach { (path, text) ->
                expected[rust.resolve(path)] = text
            }
            DotnetIconsGenerator.generate(icons, drawableMap).forEach { (path, text) ->
                expected[dotnet.resolve(path)] = text
            }
        }

        val listed = icons.map { drawables.resolve(it.fileName) }.toSet()
        val missing = listed.filterNot { it.exists() || it in expected }
        val changed = expected.filter { (file, text) -> !file.exists() || file.readText().normalizeLineEndings() != text }
            .keys
        val stale = drawables.listFiles { file -> file.name.startsWith("ic_") && file.name.endsWith(".xml") }
            .orEmpty()
            .filter { it !in listed }
            .sorted()
        val swiftAssets = swift.resolve("Resources/Assets.xcassets")
        val managedSwiftFiles = buildList {
            swift.resolve("KepkoIcons.generated.swift").takeIf { it.isFile }?.let(::add)
            if (swiftAssets.isDirectory) addAll(swiftAssets.walkTopDown().filter { it.isFile })
        }
        val rustResources = rust.resolve("resources")
        val managedRustFiles = buildList {
            rust.resolve("src/lib.rs").takeIf { it.isFile }?.let(::add)
            if (rustResources.isDirectory) addAll(rustResources.walkTopDown().filter { it.isFile })
        }
        val dotnetGenerated = dotnet.resolve("Generated")
        val managedDotnetFiles = if (dotnetGenerated.isDirectory) {
            dotnetGenerated.walkTopDown().filter { it.isFile }.toList()
        } else {
            emptyList()
        }
        val staleNative = if (nativeGenerated) {
            (managedSwiftFiles + managedRustFiles + managedDotnetFiles).filter { it !in expected.keys }.sorted()
        } else {
            emptyList()
        }
        val unlisted = stale + staleNative
        val outdated = (missing + changed).sorted()

        if (check) {
            outdated.forEach { logger.lifecycle("outdated: ${it.relativeTo(rootDirectory)}") }
            unlisted.forEach { logger.lifecycle("unlisted: ${it.relativeTo(rootDirectory)}") }
            if (outdated.isNotEmpty() || unlisted.isNotEmpty()) {
                throw GradleException("Icons are out of sync with ${manifestFile.name}. Run the syncIcons task.")
            }
        } else {
            outdated.forEach {
                it.parentFile.mkdirs()
                it.writeText(expected.getValue(it))
                logger.lifecycle("updated: ${it.relativeTo(rootDirectory)}")
            }
            unlisted.forEach {
                if (!it.delete()) throw GradleException("Could not delete ${it.relativeTo(rootDirectory)}")
                if (it.startsWith(swift)) deleteEmptyParents(it.parentFile, swift)
                if (it.startsWith(rust)) deleteEmptyParents(it.parentFile, rust)
                if (it.startsWith(dotnet)) deleteEmptyParents(it.parentFile, dotnet)
                logger.lifecycle("removed: ${it.relativeTo(rootDirectory)}")
            }
        }
        if (outdated.isEmpty() && unlisted.isEmpty()) logger.lifecycle("${icons.size} icons in sync")
    }

    private fun validateRustVersion(rust: File) {
        val manifest = rust.resolve("Cargo.toml")
        if (!manifest.isFile) return
        val expected = projectVersion.get()
        val manifestVersion = Regex("""(?m)^version\s*=\s*"([^"]+)"\s*$""")
            .find(manifest.readText())
            ?.groupValues
            ?.get(1)
        if (manifestVersion != expected) {
            throw GradleException(
                "${manifest.relativeTo(rootDirectory)} version '${manifestVersion ?: "missing"}' " +
                    "does not match the Gradle project version '$expected'.",
            )
        }
        val lock = rust.resolve("Cargo.lock")
        if (!lock.isFile) return
        val lockVersion = Regex("""(?m)^name = "kepko-icons"$\n^version = "([^"]+)"$""")
            .find(lock.readText().normalizeLineEndings())
            ?.groupValues
            ?.get(1)
        if (lockVersion != expected) {
            throw GradleException(
                "${lock.relativeTo(rootDirectory)} kepko-icons version '${lockVersion ?: "missing"}' " +
                    "does not match the Gradle project version '$expected'.",
            )
        }
    }

    private fun validateDotnetVersion(dotnet: File) {
        val project = dotnet.resolve("Kepko.Icons.csproj")
        if (!project.isFile) return
        val expected = projectVersion.get()
        val actual = Regex("""<Version>([^<]+)</Version>""")
            .find(project.readText().normalizeLineEndings())
            ?.groupValues
            ?.get(1)
        if (actual != expected) {
            throw GradleException(
                "${project.relativeTo(rootDirectory)} version '${actual ?: "missing"}' " +
                    "does not match the Gradle project version '$expected'.",
            )
        }
    }

    private fun deleteEmptyParents(start: File?, boundary: File) {
        var directory = start
        while (directory != null && directory != boundary && directory.startsWith(boundary)) {
            if (!directory.delete()) return
            directory = directory.parentFile
        }
    }

    private fun download(icons: List<Icon>): List<Pair<Icon, String>> =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(TIMEOUT_SECONDS))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build()
            .use { client -> download(client, icons) }

    private fun download(client: HttpClient, icons: List<Icon>): List<Pair<Icon, String>> {
        val executor = Executors.newFixedThreadPool(MAX_PARALLEL_DOWNLOADS)
        try {
            val downloads = icons.map { icon -> icon to executor.submit(Callable { fetch(client, icon) }) }
            val errors = mutableListOf<String>()
            val results = downloads.mapNotNull { (icon, future) ->
                runCatching { icon to VectorDrawableConverter.convert(future.get(), temporaryDir, icon.name) }
                    .onFailure {
                        val cause = if (it is ExecutionException) it.cause ?: it else it
                        errors += "${icon.name}: ${cause.message} (${icon.url})"
                    }
                    .getOrNull()
            }
            if (errors.isNotEmpty()) {
                throw GradleException("Failed to sync icons:\n" + errors.sorted().joinToString("\n") { "  $it" })
            }
            return results
        } finally {
            executor.shutdownNow()
        }
    }

    /** Downloads one icon, retrying connection failures, throttling and server errors with a growing delay. */
    private fun fetch(client: HttpClient, icon: Icon): String {
        val request = HttpRequest.newBuilder(URI.create(icon.url))
            .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
            .header("User-Agent", "kepko-sync-icons")
            .build()
        fun send() = runCatching { client.send(request, HttpResponse.BodyHandlers.ofString()) }
        var result = send()
        var attempt = 1
        while (attempt < MAX_ATTEMPTS && result.isRetryable()) {
            Thread.sleep(RETRY_DELAY_MILLIS * attempt)
            attempt++
            result = send()
        }
        val response = result.getOrThrow()
        return when (response.statusCode()) {
            HTTP_OK -> response.body()
            HTTP_NOT_FOUND -> error("symbol '${icon.symbol}' not found")
            else -> error("HTTP ${response.statusCode()}")
        }
    }

    private fun Result<HttpResponse<*>>.isRetryable(): Boolean {
        val status = getOrNull()?.statusCode() ?: return exceptionOrNull() is IOException
        return status == HTTP_TOO_MANY_REQUESTS || status >= HTTP_SERVER_ERROR
    }

    private companion object {
        const val TIMEOUT_SECONDS = 30L
        const val MAX_PARALLEL_DOWNLOADS = 16
        const val MAX_ATTEMPTS = 3
        const val RETRY_DELAY_MILLIS = 1_000L
        const val HTTP_OK = 200
        const val HTTP_NOT_FOUND = 404
        const val HTTP_TOO_MANY_REQUESTS = 429
        const val HTTP_SERVER_ERROR = 500
    }
}
