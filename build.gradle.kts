import com.vanniktech.maven.publish.DeploymentValidation
import com.vanniktech.maven.publish.MavenPublishBaseExtension
import org.gradle.plugins.signing.Sign
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

plugins {
    alias(libs.plugins.jetbrains.kotlin.compose) apply false
    alias(libs.plugins.jetbrains.kotlin.multiplatform) apply false
    alias(libs.plugins.jetbrains.kotlin.jvm) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.jetbrains.compose) apply false
    alias(libs.plugins.vanniktech.maven.publish) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.detekt) apply true
    alias(libs.plugins.jetbrains.dokka)
    alias(libs.plugins.jetbrains.kover)
}

dependencies {
    dokka(project(":icons"))
    dokka(project(":fonts"))
    dokka(project(":strings"))
    dokka(project(":foundation"))
    dokka(project(":component"))
    dokka(project(":serialization"))
    dokka(project(":persistence"))
    dokka(project(":navigation"))

    kover(project(":icons"))
    kover(project(":fonts"))
    kover(project(":strings"))
    kover(project(":foundation"))
    kover(project(":component"))
    kover(project(":serialization"))
    kover(project(":persistence"))
    kover(project(":navigation"))
    kover(project(":detekt-rules"))

    detektPlugins(project(":detekt-rules"))
}

dokka {
    moduleName.set("Kepko")
    dokkaPublications.html {
        includes.from("README.md")
    }
}

detekt {
    buildUponDefaultConfig = true
    allRules = false
    config.setFrom("$projectDir/detekt-rules/config/detekt.yml")
    autoCorrect = true
}

allprojects {
    group = "glass.yasan.kepko"
    version = "1.9.1"
}

fun Project.configureDetekt() {
    pluginManager.apply("dev.detekt")
    detekt {
        buildUponDefaultConfig = true
        config.setFrom("$rootDir/detekt-rules/config/detekt.yml")
        source.from(
            "src/androidMain/kotlin",
            "src/androidTest/kotlin",
            "src/appleMain/kotlin",
            "src/commonMain/kotlin",
            "src/commonTest/kotlin",
            "src/iosMain/kotlin",
            "src/iosTest/kotlin",
            "src/jvmAndroidMain/kotlin",
            "src/jvmMain/kotlin",
            "src/jvmTest/kotlin",
            "src/main/kotlin",
            "src/test/kotlin",
        )
    }
    // `:detekt-rules` loads itself too: detekt rejects the yml's `kepko` key without the rule set.
    // After editing a rule, run `./gradlew --stop`: the daemon keeps the old rule set loaded.
    dependencies {
        "detektPlugins"(project(":detekt-rules"))
    }
}

// The desktop and Android bytecode of every module targets the Java version in the catalog.
fun Project.configureJavaTarget() {
    val javaTarget = rootProject.libs.versions.java.target.get()
    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions.jvmTarget.set(JvmTarget.fromTarget(javaTarget))
    }
    tasks.withType<JavaCompile>().configureEach {
        sourceCompatibility = javaTarget
        targetCompatibility = javaTarget
    }
}

// Every Kotlin compilation of every module, on every target and in tests, fails on a warning.
fun Project.configureWarningsAsErrors() {
    tasks.withType<KotlinCompilationTask<*>>().configureEach {
        compilerOptions.allWarningsAsErrors.set(true)
    }
}

fun Project.configurePublishing() {
    pluginManager.apply("com.vanniktech.maven.publish")
    configure<MavenPublishBaseExtension> {
        publishToMavenCentral(
            automaticRelease = true,
            validateDeployment = DeploymentValidation.NONE,
        )

        signAllPublications()

        pom {
            name.set("Kepko")
            description.set("An opinionated design system for Compose Multiplatform.")
            inceptionYear.set("2025")
            url.set("https://github.com/yasan-org/kepko/")
            licenses {
                license {
                    name.set("The Apache License, Version 2.0")
                    url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                    distribution.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                }
            }
            developers {
                developer {
                    id.set("yasanglass")
                    name.set("Yasan Glass")
                    url.set("https://github.com/yasanglass/")
                }
            }
            scm {
                url.set("https://github.com/yasan-org/kepko/")
                connection.set("scm:git:git://github.com/yasan-org/kepko.git")
                developerConnection.set("scm:git:ssh://git@github.com/yasan-org/kepko.git")
            }
        }
    }

    configure<PublishingExtension> {
        repositories.maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/yasan-org/kepko")
            credentials(PasswordCredentials::class)
        }
    }

    tasks.withType<Sign>().configureEach {
        isEnabled = gradle.startParameter.taskNames.none { it.contains("MavenLocal") }
    }
}

subprojects {
    val isSample = path.contains("sample")

    configureDetekt()
    configureJavaTarget()
    configureWarningsAsErrors()

    if (isSample.not()) {
        pluginManager.apply("org.jetbrains.dokka")
        pluginManager.apply("org.jetbrains.kotlinx.kover")
        configurePublishing()

        tasks.withType<Jar>().configureEach {
            from(rootProject.file("LICENSE")) {
                into("META-INF")
            }
            from(rootProject.file("NOTICE")) {
                into("META-INF")
            }
        }
    }
}
