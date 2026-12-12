plugins {
    id("organiser.compose")
}

kotlin {
    android { namespace = "ru.linew.spotify.organiser.feature.completion" }

    sourceSets.commonMain.dependencies {
        implementation(project(":feature:review-core"))
        api(libs.multiplatform.viewmodel)
        implementation(project(":core:designsystem"))
    }
}
