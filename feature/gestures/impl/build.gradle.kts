plugins {
    id("organiser.feature")
}

kotlin {
    android { namespace = "ru.linew.spotify.organiser.feature.gestures" }

    sourceSets.commonMain.dependencies {
        implementation(project(":core:common"))
        api(project(":feature:gestures:api"))
    }
}
