plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    jvm("desktop")
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs { browser() }

    android {
        namespace = "ru.linew.spotify.organiser.feature.reviewcore"
        compileSdk { version = release(37) { minorApiLevel = 1 } }
        minSdk = 30
        withHostTestBuilder {}
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets.getByName("androidHostTest").dependencies {
        implementation(kotlin("test"))
        implementation(libs.ktor.client.mock)
        implementation(libs.coroutines.test)
    }

    sourceSets.commonMain.dependencies {
        api(project(":shared"))
        implementation(project(":network"))
        implementation(libs.kotlinx.json)
        api(libs.coroutines.core)
    }
}
