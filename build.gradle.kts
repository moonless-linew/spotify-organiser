// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.android.kmp.library) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

allprojects {
    version = providers.gradleProperty("organiserVersion").getOrElse("0.0.1").also {
        require(it.matches(Regex("""\d\.\d\.\d""")) && it != "0.0.0") { "Expected an app version from 0.0.1 to 9.9.9" }
    }
}

val detektCli by configurations.creating
val detektFormatting by configurations.creating

dependencies {
    detektCli("io.gitlab.arturbosch.detekt:detekt-cli:1.23.8")
    detektFormatting("io.gitlab.arturbosch.detekt:detekt-formatting:1.23.8")
}

for ((taskName, format) in listOf("detekt" to false, "detektFormat" to true)) {
    tasks.register<JavaExec>(taskName) {
        group = "verification"
        description =
            if (format) {
                "Format Kotlin sources and report remaining findings"
            } else {
                "Check Kotlin sources with Detekt"
            }
        classpath = detektCli + detektFormatting
        mainClass.set("io.gitlab.arturbosch.detekt.cli.Main")
        val modules =
            rootProject.subprojects.map { it.projectDir.resolve("src") }.filter { it.isDirectory }
        val scripts =
            rootProject.allprojects.map { it.buildFile }.filter { it.exists() } +
                listOf(
                    file("settings.gradle.kts"),
                    file("build-logic/settings.gradle.kts"),
                    file("build-logic/build.gradle.kts"),
                    file("build-logic/src"),
                )
        args(
            "--input",
            (modules + scripts).distinct().joinToString(","),
            "--base-path",
            rootDir,
            "--build-upon-default-config",
            "--config",
            file("config/detekt/detekt.yml"),
            "--report",
            "html:${layout.buildDirectory.get()}/reports/detekt/detekt.html",
            "--report",
            "checkstyle:${layout.buildDirectory.get()}/reports/detekt/detekt.xml",
        )
        if (format) args("--auto-correct")
    }
}
