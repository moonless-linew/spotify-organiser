import org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpackConfig

plugins {
    id("organiser.compose")
    alias(libs.plugins.sqldelight)
}

kotlin {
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

    android { namespace = "ru.linew.spotify.organiser.app" }

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "OrganiserApp"
            isStatic = true
        }
    }

    sourceSets {
        androidMain.dependencies { implementation(libs.sqldelight.android) }
        iosMain.dependencies { implementation(libs.sqldelight.native) }
        getByName("desktopTest").dependencies { implementation(kotlin("test")) }

        getByName("iosSimulatorArm64Main").dependencies {
            implementation(project(":testing:review-fixtures"))
        }

        getByName("desktopMain").dependencies {
            implementation(libs.sqldelight.sqlite)
            val desktopRuntime = when (val arch = providers.gradleProperty("macosArch").orNull) {
                "arm64" -> compose.desktop.macos_arm64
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
            implementation(project(":core:common"))
            implementation(project(":feature:onboarding:impl"))
            implementation(project(":feature:auth:impl"))
            implementation(project(":feature:review-core:impl"))
            implementation(project(":feature:review:impl"))
            implementation(project(":feature:playlists:impl"))
            implementation(project(":feature:gestures:impl"))
            implementation(project(":feature:assignment:impl"))
            implementation(project(":feature:completion:impl"))
            implementation(project(":feature:settings:impl"))
            implementation(project(":core:network"))
            implementation(libs.multiplatform.navigation.compose)
            implementation(libs.multiplatform.lifecycle.compose)
            implementation(compose.runtime)
            implementation(libs.koin.core)
            implementation(project(":core:designsystem"))
        }
    }
}

sqldelight {
    databases {
        create("HistoryDatabase") {
            packageName.set("ru.linew.spotify.organiser.history")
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
                "java.sql",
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
