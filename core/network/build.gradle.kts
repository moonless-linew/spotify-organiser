plugins {
    id("organiser.kmp")
}

kotlin {
    android { namespace = "ru.linew.spotify.organiser.core.network" }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:common"))
            api(libs.ktor.client.core)
            implementation(libs.kotlinx.json)
        }
        getByName("desktopMain").dependencies { implementation(libs.ktor.client.okhttp) }
        wasmJsMain.dependencies { implementation("io.ktor:ktor-client-js:3.3.2") }
        androidMain.dependencies { implementation(libs.ktor.client.okhttp) }
        iosMain.dependencies { implementation(libs.ktor.client.darwin) }
    }
}
