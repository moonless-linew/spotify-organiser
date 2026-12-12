plugins {
    id("organiser.feature")
}

kotlin {
    android { namespace = "ru.linew.spotify.organiser.feature.onboarding" }

    sourceSets.commonMain.dependencies {
        api(project(":feature:onboarding:api"))
        implementation(compose.runtime)
    }
}
