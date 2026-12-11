plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    jvm("desktop")
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs { browser() }

    android {
        namespace = "ru.linew.spotify.organiser.feature.greetings"
        compileSdk { version = release(37) { minorApiLevel = 1 } }
        minSdk = 30
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets.commonMain.dependencies {
        implementation(project(":shared:ui"))
        implementation(compose.foundation)
        implementation(compose.runtime)
        implementation(compose.ui)
        implementation(libs.multiplatform.material3)
        implementation(libs.multiplatform.lifecycle.compose)
        implementation(libs.coroutines.core)
        api(libs.koin.core)
    }
}
