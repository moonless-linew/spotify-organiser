plugins {
    id("organiser.kmp")
}

kotlin {
    android {
        namespace = "ru.linew.spotify.organiser.core.common"
        compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11) }
        withHostTestBuilder {}
    }

    sourceSets.commonMain.dependencies {
        api(libs.coroutines.core)
    }

    sourceSets.getByName("androidHostTest").dependencies {
        implementation(kotlin("test"))
        implementation(libs.coroutines.test)
    }
}
