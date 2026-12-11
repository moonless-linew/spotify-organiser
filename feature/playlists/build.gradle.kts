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
        namespace = "ru.linew.spotify.organiser.feature.playlists"
        compileSdk { version = release(37) { minorApiLevel = 1 } }
        minSdk = 30
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets.androidMain.dependencies {
        implementation(libs.androidx.activity.compose)
        implementation(libs.androidx.core.ktx)
    }

    sourceSets.commonMain.dependencies {
        implementation(compose.components.resources)
        api(project(":feature:review-core"))
        implementation(project(":shared:ui"))
        api(libs.multiplatform.viewmodel)
        implementation(compose.foundation)
        implementation(compose.ui)
        implementation(libs.multiplatform.material3)
    }
}

compose.resources { packageOfResClass = "ru.linew.spotify.organiser.playlists.assets" }
