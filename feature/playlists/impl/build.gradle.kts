plugins {
    id("organiser.feature")
}

kotlin {
    android { namespace = "ru.linew.spotify.organiser.feature.playlists" }

    sourceSets.androidMain.dependencies {
        implementation(libs.androidx.activity.compose)
        implementation(libs.androidx.core.ktx)
    }

    sourceSets.commonMain.dependencies {
        implementation(project(":core:common"))
        implementation(compose.components.resources)
        api(project(":feature:playlists:api"))
    }
}

compose.resources { packageOfResClass = "ru.linew.spotify.organiser.playlists.assets" }
