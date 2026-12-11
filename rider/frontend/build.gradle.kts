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
        bundledModule("intellij.platform.frontend")
    }

    implementation(project(":shared"))
    implementation(project(":core"))
    implementation(project(":core.frontend"))
    implementation(project(":rider.backend"))
}
