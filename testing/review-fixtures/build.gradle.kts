plugins {
    id("organiser.kmp")
}

kotlin {
    android { namespace = "ru.linew.spotify.organiser.testing.review" }

    sourceSets.commonMain.dependencies {
        api(project(":feature:review-core:api"))
    }
}
