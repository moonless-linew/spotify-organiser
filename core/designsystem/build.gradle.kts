plugins {
    id("organiser.compose")
}

kotlin {
    android { namespace = "ru.linew.spotify.organiser.core.designsystem" }

    sourceSets.commonMain.dependencies {
        api(compose.runtime)
        api(project(":core:resources"))
        implementation(compose.components.resources)
        implementation(libs.coil.compose)
        implementation(libs.coil.network)
    }
}

compose.resources { packageOfResClass = "ru.linew.spotify.organiser.ui.assets" }
