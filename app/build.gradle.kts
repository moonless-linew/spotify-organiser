import org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpackConfig

plugins {
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    jvm("desktop")
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            commonWebpackConfig {
                outputFileName = "organiser.js"
                devServer = (devServer ?: KotlinWebpackConfig.DevServer()).apply {
                    port = 8080
                }
            }
        }
        binaries.executable()
    }

    android {
        namespace = "ru.linew.spotify.organiser.app"
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        minSdk = 30
    }

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "OrganiserApp"
            isStatic = true
        }
    }

    sourceSets {
        getByName("desktopMain").dependencies {
            val desktopRuntime = when (val arch = providers.gradleProperty("macosArch").orNull) {
                "arm64" -> compose.desktop.macos_arm64
                "x64" -> compose.desktop.macos_x64
                null -> if (providers.gradleProperty("windowsPortable").isPresent) {
                    compose.desktop.windows_x64
                } else {
                    compose.desktop.currentOs
                }
                else -> error("Unsupported macOS architecture: $arch")
            }
            implementation(desktopRuntime)
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
            implementation("com.microsoft:credential-secure-storage:1.0.3")
        }
        commonMain.dependencies {
            implementation(project(":feature:onboarding"))
            implementation(project(":feature:auth"))
            implementation(project(":feature:review"))
            implementation(project(":feature:playlists"))
            implementation(project(":feature:gestures"))
            implementation(project(":feature:assignment"))
            implementation(project(":feature:completion"))
            implementation(project(":feature:settings"))
            implementation(project(":network"))
            implementation(libs.multiplatform.navigation.compose)
            implementation(libs.multiplatform.viewmodel.compose)
            implementation(libs.multiplatform.lifecycle.compose)
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.ui)
            implementation(libs.multiplatform.material3)
            implementation(libs.koin.core)
            implementation(project(":shared:ui"))
        }
    }
}

compose.desktop {
    application {
        from(kotlin.targets["desktop"])
        mainClass = "ru.linew.spotify.organiser.desktop.MainKt"
        nativeDistributions {
            targetFormats(
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Exe,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Deb,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Dmg
            )
            packageName = "Spotify Organiser"
            packageVersion = project.version.toString()
            macOS {
                iconFile.set(project.file("src/desktopMain/packaging/organiser.icns"))
                // Apple's bundle version requires a positive major component.
                packageVersion = project.version.toString().takeUnless { it.startsWith("0.") } ?: "1.0.0"
            }
            modules(
                "java.desktop",
                "java.prefs",
                "java.naming",
                "java.security.jgss",
                "jdk.httpserver",
                "jdk.crypto.ec"
            )
            windows {
                iconFile.set(project.file("src/desktopMain/resources/organiser.ico"))
                menuGroup = "Spotify Organiser"
                shortcut = true
            }
            linux {
                packageName = "spotify-organiser"
                debMaintainer = "Anton Vorobev"
            }
        }
    }
}

val macosArch = providers.gradleProperty("macosArch").orNull
tasks.register<Sync>(if (macosArch == null) "stageWindowsClasspath" else "stageMacClasspath") {
    description = "Collect the desktop application and the selected platform runtime"
    from(tasks.named("desktopJar"))
    from(configurations.named("desktopRuntimeClasspath"))
    into(layout.buildDirectory.dir(macosArch?.let { "macos-$it-classpath" } ?: "windows-classpath"))
    duplicatesStrategy = DuplicatesStrategy.FAIL
}
