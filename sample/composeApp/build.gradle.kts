import java.net.URLClassLoader
import java.util.zip.ZipFile
import org.gradle.api.tasks.JavaExec
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.jetbrains.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.jetbrains.kotlin.compose)
    alias(libs.plugins.jetbrains.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

kotlin {
    applyDefaultHierarchyTemplate()

    compilerOptions {
        freeCompilerArgs.add("-Xcontext-sensitive-resolution")
        freeCompilerArgs.add("-opt-in=glass.yasan.kepko.foundation.annotation.ExperimentalKepkoApi")
        freeCompilerArgs.add("-opt-in=glass.yasan.kepko.foundation.annotation.InternalKepkoApi")
    }

    android {
        namespace = "glass.yasan.kepko.sample.shared"
        compileSdk {
            val (major, minor) = libs.versions.sample.android.sdk.compile.get().split('.').map(String::toInt)
            version = release(major) { minorApiLevel = minor }
        }
        minSdk = libs.versions.sample.android.sdk.min.get().toInt()


        androidResources { enable = true }
    }

    jvm()

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            commonWebpackConfig {
                outputFileName = "composeApp.js"
            }
        }
        binaries.executable()
    }

    js {
        browser {
            commonWebpackConfig {
                outputFileName = "composeApp.js"
            }
        }
        binaries.executable()
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        commonMain {
            dependencies {
                implementation(project(":navigation"))
                implementation(project(":icons"))
                implementation(project(":strings"))
                implementation(project(":fonts"))
                implementation(project(":persistence"))
                implementation(project(":serialization"))

                implementation(libs.jetbrains.compose.runtime)
                implementation(libs.jetbrains.compose.foundation)
                implementation(libs.jetbrains.compose.material3)
                implementation(libs.jetbrains.compose.ui)
                implementation(libs.jetbrains.compose.components.resources)
                implementation(libs.jetbrains.compose.ui.tooling.preview)
                implementation(libs.androidx.navigation3.runtime)
                implementation(libs.androidx.navigation3.ui)
                implementation(libs.platformtools.darkmodedetector)
                implementation(libs.kotlinx.serialization.json)
            }
        }
        val nonMobileMain = create("nonMobileMain") {
            dependsOn(commonMain.get())
        }
        jvmMain {
            dependsOn(nonMobileMain)
        }
        jsMain { dependsOn(nonMobileMain) }
        wasmJsMain { dependsOn(nonMobileMain) }
        jvmTest {
            dependencies {
                implementation(project(":icons"))
                implementation(project(":strings"))
                implementation(project(":fonts"))
                implementation(libs.composable.preview.scanner.jvm)
                implementation(libs.roborazzi.compose.desktop)
                implementation(libs.jetbrains.kotlin.test)
                implementation(libs.jetbrains.compose.ui.test)
            }
        }
        androidMain {
        }
    }
}

dependencies {
    "androidRuntimeClasspath"(libs.jetbrains.compose.ui.tooling)
}

tasks.register<Delete>("cleanSnapshots") {
    delete(fileTree("assets/readme") { include("*.png") })
}

tasks.register("cleanRecordSnapshots") {
    description = "Deletes all snapshots and re-records them"
    dependsOn("cleanSnapshots")
    finalizedBy("recordRoborazziJvm")
}

tasks.register("verifySnapshots") {
    description = "Verifies snapshots match baselines"
    dependsOn("verifyRoborazziJvm")
}

val isCleanRecord = providers.gradleProperty("cleanRecordSnapshots").isPresent ||
    gradle.startParameter.taskNames.any { it.contains("cleanRecordSnapshots") }

tasks.named("jvmTest") {
    mustRunAfter("cleanSnapshots")
    if (isCleanRecord) {
        outputs.upToDateWhen { false }
    }
}

// ProGuard has written classes that the JVM refuses to load or to verify, which only shows as a crash on the screen
// that first needs the class. Loading every optimized class here fails the release build instead.
tasks.matching { it.name == "proguardReleaseJars" }.configureEach {
    doLast {
        val jars = outputs.files.asFileTree.matching { include("**/*.jar") }.files
        val malformed = mutableListOf<String>()
        val urls = jars.map { it.toURI().toURL() }.toTypedArray()
        URLClassLoader(urls, ClassLoader.getPlatformClassLoader()).use { loader ->
            jars.forEach { jar ->
                ZipFile(jar).use { zip ->
                    zip.entries().asSequence()
                        .map { it.name }
                        .filter { it.endsWith(".class") && !it.startsWith("META-INF/") }
                        .filterNot { it.endsWith("module-info.class") }
                        .forEach { entry ->
                            val name = entry.removeSuffix(".class").replace('/', '.')
                            try {
                                // Listing the methods makes the JVM verify the bytecode too.
                                Class.forName(name, false, loader).declaredMethods
                            } catch (error: LinkageError) {
                                // Any other error is a class that needs a dependency the app does not ship.
                                if (error is ClassFormatError || error is VerifyError) {
                                    malformed += "$name in ${jar.name}: ${error.message?.lineSequence()?.first()}"
                                }
                            }
                        }
                }
            }
        }
        if (malformed.isNotEmpty()) {
            throw GradleException("ProGuard wrote classes that the JVM rejects:\n" + malformed.joinToString("\n"))
        }
    }
}

compose.desktop {
    application {
        mainClass = "glass.yasan.kepko.sample.MainKt"

        buildTypes.release.proguard {
            configurationFiles.from(project.file("proguard-desktop.pro"))
        }

        nativeDistributions {
            targetFormats(
                TargetFormat.Dmg,
                TargetFormat.Msi,
                TargetFormat.Deb,
                TargetFormat.Rpm,
                TargetFormat.Exe,
                TargetFormat.Pkg,
            )
            packageName = "Kepko"
            packageVersion = project.version.toString()
            description = "Explore the Kepko design system for Compose Multiplatform"
            licenseFile.set(rootProject.file("LICENSE"))
            macOS {
                iconFile.set(project.file("src/jvmMain/resources/app_icon.icns"))
                bundleID = "glass.yasan.kepko.sample"
                dockName = "Kepko"
            }
            windows {
                iconFile.set(project.file("src/jvmMain/resources/app_icon.ico"))
            }
            linux {
                iconFile.set(project.file("src/commonMain/composeResources/drawable/app_icon.png"))
                packageName = "kepko-sample"
                debMaintainer = "yasanglass@gmail.com"
                appCategory = "Development"
                rpmLicenseType = "Apache-2.0"
                menuGroup = "Development"
            }
        }
    }
}


// Dev runs are debug builds. A second copy in another worktree can keep its own preferences and title label:
// ./gradlew :sample:composeApp:run -PkepkoDataDir=~/.kepko-worktrees/feature -PkepkoLabel=feature
tasks.withType<JavaExec>().configureEach {
    if (name == "run" || name == "hotRunJvm" || name == "hotDevJvm") {
        args("--debug")
        providers.gradleProperty("kepkoDataDir").orNull?.let { args("--data-dir", it) }
        providers.gradleProperty("kepkoLabel").orNull?.let { args("--label", it) }
    }
}
