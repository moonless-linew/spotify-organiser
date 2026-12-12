plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "ru.linew.spotify.organiser"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "ru.linew.spotify.organiser"
        minSdk = 30
        targetSdk = 36
        versionName = project.version.toString()
        versionCode = project.version.toString().replace(".", "").toInt()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    lint {
        checkDependencies = true
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":app"))
    implementation(libs.androidx.browser)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(project(":feature:review-core:impl"))
    androidTestImplementation(project(":feature:onboarding:impl"))
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(project(":testing:review-fixtures"))
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.multiplatform.material3)
    debugImplementation(project(":core:designsystem"))
    debugImplementation(project(":feature:onboarding:impl"))
    debugImplementation(project(":feature:auth:impl"))
    debugImplementation(project(":feature:review-core:impl"))
    debugImplementation(project(":feature:review:impl"))
    debugImplementation(project(":feature:playlists:impl"))
    debugImplementation(project(":feature:gestures:impl"))
    debugImplementation(project(":feature:assignment:impl"))
    debugImplementation(project(":feature:completion:impl"))
    debugImplementation(project(":feature:settings:impl"))
}
