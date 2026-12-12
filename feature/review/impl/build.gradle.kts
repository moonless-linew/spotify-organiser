plugins {
    id("organiser.feature")
}

kotlin {
    android {
        namespace = "ru.linew.spotify.organiser.feature.review"
        withHostTestBuilder {}
        androidResources.enable = true
    }

    sourceSets.getByName("androidHostTest").dependencies { implementation(kotlin("test")) }

    sourceSets.commonMain.dependencies {
        implementation(project(":core:common"))
        api(project(":feature:review:api"))
        implementation(compose.components.resources)
        implementation(libs.coil.compose)
        implementation(libs.coil.network)
    }
}

compose.resources { packageOfResClass = "ru.linew.spotify.organiser.review.resources" }
