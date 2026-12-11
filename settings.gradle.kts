import org.jetbrains.intellij.platform.gradle.extensions.intellijPlatform

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.jetbrains.rdgen") {
                useModule("com.jetbrains.rd:rd-gen:${requested.version}")
            }
        }
    }
}

dependencyResolutionManagement {
    // Configure all projects' repositories
    @Suppress("UnstableApiUsage")
    repositories {
        mavenCentral()

        // IntelliJ Platform Gradle Plugin Repositories Extension - read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-repositories-extension.html
        intellijPlatform {
            defaultRepositories()
        }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    id("org.jetbrains.intellij.platform.settings") version "2.20.1"
}

rootProject.name = "intellij.aspire"

include(":protocol", ":shared", ":core", ":core.frontend", ":services.frontend", ":services.backend", ":diagram.frontend", ":diagram.backend",":docker.backend", ":database.frontend", ":database.backend",/* ":opentelemetry",*/ ":rider.backend", ":rider.frontend")

project(":core.frontend").projectDir = file("core/frontend")
project(":services.frontend").projectDir = file("services/frontend")
project(":services.backend").projectDir = file("services/backend")
project(":rider.backend").projectDir = file("rider/backend")
project(":rider.frontend").projectDir = file("rider/frontend")
project(":diagram.frontend").projectDir = file("diagram/frontend")
project(":diagram.backend").projectDir = file("diagram/backend")
project(":docker.backend").projectDir = file("docker/backend")
project(":database.frontend").projectDir = file("database/frontend")
project(":database.backend").projectDir = file("database/backend")
