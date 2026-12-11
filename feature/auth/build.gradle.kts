import java.util.Properties

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

val localProperties = rootProject.layout.projectDirectory.file("local.properties")
val spotifyClientId = providers.fileContents(localProperties).asText.map { content ->
    Properties().apply { content.reader().use(::load) }.getProperty("spotifyClientId", "").trim()
}.orElse("")

val checkSpotifyConfig = tasks.register("checkSpotifyConfig") {
    group = "verification"
    description = "Verify the Spotify client ID in the root local.properties"
    inputs.property("clientId", spotifyClientId)
    doLast {
        val value = inputs.properties.getValue("clientId") as String
        require(value.matches(Regex("[a-fA-F0-9]{32}"))) {
            "Set spotifyClientId to the 32-character Spotify Client ID in the root local.properties."
        }
    }
}

val generateSpotifyConfig = tasks.register<Sync>("generateSpotifyConfig") {
    dependsOn(checkSpotifyConfig)
    inputs.property("spotifyClientId", spotifyClientId)
    from("src/config") { expand("clientId" to spotifyClientId.get()) }
    into(layout.buildDirectory.dir("generated/spotifyConfig"))
}

kotlin {
    jvm("desktop")
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs { browser() }

    android {
        namespace = "ru.linew.spotify.organiser.feature.auth"
        compileSdk { version = release(37) { minorApiLevel = 1 } }
        minSdk = 30
        withHostTestBuilder {}
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        wasmJsMain.dependencies { implementation("org.kotlincrypto.hash:sha2:0.8.0") }
        commonMain {
            kotlin.srcDir(generateSpotifyConfig)
            dependencies {
                api(project(":shared"))
                implementation(project(":network"))
                implementation(libs.kotlinx.json)
                api(libs.multiplatform.viewmodel)
                implementation(project(":shared:ui"))
                implementation(compose.foundation)
                implementation(compose.runtime)
                implementation(compose.ui)
                implementation(libs.multiplatform.material3)
                implementation(libs.coroutines.core)
                api(libs.koin.core)
            }
        }
        getByName("androidHostTest").dependencies {
            implementation(kotlin("test"))
            implementation(libs.ktor.client.mock)
            implementation(libs.coroutines.test)
        }
    }
}
