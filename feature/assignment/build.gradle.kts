plugins {
    id("organiser.compose")
}

kotlin {
    android { namespace = "ru.linew.spotify.organiser.feature.assignment" }

    sourceSets.commonMain.dependencies {
        api(project(":feature:review-core"))
        implementation(project(":core:designsystem"))
        api(libs.multiplatform.viewmodel)
    }
}
