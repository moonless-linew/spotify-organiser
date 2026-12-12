plugins {
    id("organiser.feature")
}

kotlin {
    android { namespace = "ru.linew.spotify.organiser.feature.settings" }

    sourceSets.commonMain.dependencies {
        implementation(project(":core:common"))
        api(project(":feature:settings:api"))
    }
}
