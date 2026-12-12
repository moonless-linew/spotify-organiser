plugins {
    id("organiser.feature")
}

kotlin {
    android { namespace = "ru.linew.spotify.organiser.feature.assignment" }

    sourceSets.commonMain.dependencies {
        implementation(project(":core:common"))
        api(project(":feature:assignment:api"))
    }
}
