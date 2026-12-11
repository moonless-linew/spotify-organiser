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
        namespace = "ru.linew.spotify.organiser.feature.onboarding"
        compileSdk { version = release(37) { minorApiLevel = 1 } }
        minSdk = 30
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets.commonMain.dependencies {
        api(project(":shared"))
        implementation(compose.runtime)
        api(libs.multiplatform.viewmodel)
        implementation(project(":shared:ui"))
        implementation(compose.foundation)
        implementation(compose.ui)
        implementation(libs.multiplatform.material3)
        api(libs.coroutines.core)
    }
}
