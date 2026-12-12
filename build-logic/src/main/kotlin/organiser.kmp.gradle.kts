plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
}

val artifactName = project.path.removePrefix(":").replace(':', '-')
base.archivesName.set(artifactName)

kotlin {
    jvm("desktop") {
        compilerOptions.moduleName.set(artifactName)
    }
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs { browser() }
    iosArm64()
    iosSimulatorArm64()

    android {
        compileSdk { version = release(37) { minorApiLevel = 1 } }
        minSdk = 30
    }
}

val ownerPath = project.path
if (ownerPath.startsWith(":feature:")) {
    configurations.all {
        dependencies.withType<ProjectDependency>().all {
            require(!path.startsWith(":feature:") || !path.endsWith(":impl") || path == ownerPath) {
                "$ownerPath cannot depend on $path. Use the feature API."
            }
        }
    }
}
