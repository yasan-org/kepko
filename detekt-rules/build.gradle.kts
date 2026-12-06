import com.vanniktech.maven.publish.MavenPublishBaseExtension

val artifactId = "detekt-rules"

plugins {
    alias(libs.plugins.jetbrains.kotlin.jvm)
}

kotlin {
    explicitApi()
}

dependencies {
    compileOnly(libs.detekt.api)

    testImplementation(libs.detekt.api)
    testImplementation(libs.detekt.test)
    testImplementation(libs.detekt.test.utils)
    testImplementation(libs.jetbrains.kotlin.test)
}

configure<MavenPublishBaseExtension> {
    coordinates(artifactId = artifactId)
}
