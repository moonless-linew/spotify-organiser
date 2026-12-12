plugins {
    id("organiser.compose")
}

val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":core:designsystem"))
        implementation(catalog.findLibrary("multiplatform-viewmodel").get())
        implementation(catalog.findLibrary("multiplatform-viewmodel-compose").get())
        implementation(catalog.findLibrary("multiplatform-lifecycle-compose").get())
    }
}
