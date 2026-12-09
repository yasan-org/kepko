plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.jetbrains.kotlin.compose)
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
        freeCompilerArgs.add("-Xcontext-sensitive-resolution")
    }
}

android {
    namespace = "glass.yasan.kepko.sample"
    compileSdk {
        val (major, minor) = libs.versions.sample.android.sdk.compile.get().split('.').map(String::toInt)
        version = release(major) { minorApiLevel = minor }
    }

    defaultConfig {
        applicationId = "glass.yasan.kepko.sample"
        minSdk = libs.versions.sample.android.sdk.min.get().toInt()
        targetSdk = libs.versions.sample.android.sdk.target.get().toInt()
        // scripts/release.sh raises this by one with every release.
        versionCode = 1
        versionName = project.version.toString()
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.toVersion(libs.versions.java.target.get())
        targetCompatibility = JavaVersion.toVersion(libs.versions.java.target.get())
    }

    lint {
        // Crowdin exports only translated strings; the rest fall back to values/.
        disable += "MissingTranslation"
    }
}

dependencies {
    implementation(project(":sample:composeApp"))
    implementation(libs.androidx.activity.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
