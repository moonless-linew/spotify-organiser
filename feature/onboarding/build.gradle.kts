plugins {
    id("organiser.compose")
}

kotlin {
    android { namespace = "ru.linew.spotify.organiser.feature.onboarding" }

    sourceSets.commonMain.dependencies {
        api(project(":core:resources"))
        implementation(compose.runtime)
        api(libs.multiplatform.viewmodel)
        implementation(project(":core:designsystem"))
        api(libs.coroutines.core)
    }
}
