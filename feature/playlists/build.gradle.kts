plugins {
    id("organiser.compose")
}

kotlin {
    android { namespace = "ru.linew.spotify.organiser.feature.playlists" }

    sourceSets.androidMain.dependencies {
        implementation(libs.androidx.activity.compose)
        implementation(libs.androidx.core.ktx)
    }

    sourceSets.commonMain.dependencies {
        implementation(compose.components.resources)
        api(project(":feature:review-core"))
        implementation(project(":core:designsystem"))
        api(libs.multiplatform.viewmodel)
    }
}

compose.resources { packageOfResClass = "ru.linew.spotify.organiser.playlists.assets" }
