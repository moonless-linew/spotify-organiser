plugins {
    id("organiser.kmp")
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    android { namespace = "ru.linew.spotify.organiser.feature.completion.api" }

    sourceSets.commonMain.dependencies {
        api(project(":feature:review-core:api"))
    }
}
