plugins {
    id("organiser.compose")
}

kotlin {
    android {
        namespace = "ru.linew.spotify.organiser.feature.review"
        withHostTestBuilder {}
        androidResources.enable = true
    }

    sourceSets.getByName("androidHostTest").dependencies { implementation(kotlin("test")) }

    sourceSets.commonMain.dependencies {
        api(project(":feature:review-core"))
        implementation(project(":core:designsystem"))
        api(libs.multiplatform.viewmodel)
        implementation(compose.components.resources)
        implementation(libs.coil.compose)
        implementation(libs.coil.network)
    }
}

compose.resources { packageOfResClass = "ru.linew.spotify.organiser.review.resources" }
