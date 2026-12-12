plugins {
    id("organiser.kmp")
}

kotlin {
    android { namespace = "ru.linew.spotify.organiser.feature.auth.api" }

    sourceSets.commonMain.dependencies {
        api(project(":core:resources"))
        api(libs.coroutines.core)
    }
}
