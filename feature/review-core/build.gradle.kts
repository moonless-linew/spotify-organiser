plugins {
    id("organiser.kmp")
}

kotlin {
    android {
        namespace = "ru.linew.spotify.organiser.feature.reviewcore"
        withHostTestBuilder {}
    }

    sourceSets.getByName("androidHostTest").dependencies {
        implementation(kotlin("test"))
        implementation(libs.ktor.client.mock)
        implementation(libs.coroutines.test)
    }

    sourceSets.commonMain.dependencies {
        api(project(":core:resources"))
        implementation(project(":core:network"))
        implementation(libs.kotlinx.json)
        api(libs.coroutines.core)
    }
}
