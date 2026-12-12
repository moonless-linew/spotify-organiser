plugins {
    id("organiser.kmp")
}

kotlin {
    android {
        namespace = "ru.linew.spotify.organiser.feature.reviewcore"
        withHostTestBuilder {}
    }

    sourceSets.getByName("androidHostTest").dependencies {
        implementation(project(":testing:review-fixtures"))
        implementation(kotlin("test"))
        implementation(libs.ktor.client.mock)
        implementation(libs.coroutines.test)
    }

    sourceSets.commonMain.dependencies {
        implementation(project(":core:common"))
        api(project(":feature:review-core:api"))
        implementation(project(":core:network"))
        implementation(libs.kotlinx.json)
    }
}
