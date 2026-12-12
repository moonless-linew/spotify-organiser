plugins {
    id("organiser.kmp")
}

kotlin {
    android { namespace = "ru.linew.spotify.organiser.feature.onboarding.api" }

    sourceSets.commonMain.dependencies {
        api(libs.coroutines.core)
    }
}
