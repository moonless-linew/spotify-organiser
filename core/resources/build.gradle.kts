plugins {
    id("organiser.compose")
}

kotlin {
    android { namespace = "ru.linew.spotify.organiser.core.resources" }

    sourceSets.commonMain.dependencies {
        api(compose.runtime)
        api(compose.components.resources)
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "ru.linew.spotify.organiser.strings"
}
