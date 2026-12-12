plugins {
    id("organiser.feature")
}

kotlin {
    android { namespace = "ru.linew.spotify.organiser.feature.completion" }

    sourceSets.commonMain.dependencies {
        implementation(project(":core:common"))
        api(project(":feature:completion:api"))
    }
}
