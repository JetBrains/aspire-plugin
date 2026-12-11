plugins {
    alias(libs.plugins.kotlin)
    alias(libs.plugins.intelliJPlatformModule)
}

kotlin {
    jvmToolchain(25)
}

dependencies {
    intellijPlatform {
        rider(providers.gradleProperty("riderVersion")) {
            useInstaller = false
            useCache = true
        }

        bundledModule("intellij.platform.backend")
        bundledPlugins("com.intellij.database", "rider.intellij.plugin.appender")
    }

    implementation(project(":shared"))
    implementation(project(":core"))
}
