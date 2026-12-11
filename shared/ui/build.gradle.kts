plugins {
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    jvm("desktop")
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs { browser() }

    android {
        namespace = "ru.linew.spotify.organiser.shared.ui"
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        minSdk = 30
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets.commonMain.dependencies {
        api(compose.runtime)
        api(project(":shared"))
        implementation(compose.components.resources)
        implementation(compose.foundation)
        implementation(compose.ui)
        implementation(libs.coil.compose)
        implementation(libs.coil.network)
        implementation(libs.multiplatform.material3)
    }
}

compose.resources { packageOfResClass = "ru.linew.spotify.organiser.ui.assets" }
