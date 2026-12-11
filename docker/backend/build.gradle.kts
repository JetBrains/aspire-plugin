plugins {
    alias(libs.plugins.kotlin)
    alias(libs.plugins.intelliJPlatformModule)
}

kotlin {
    jvmToolchain(25)
}

dependencies {
    intellijPlatform {
        intellijIdea(providers.gradleProperty("ideaVersion")) {
            useCache = true
        }

        bundledModule("intellij.platform.backend")
        bundledPlugins("Docker")
        bundledModule("intellij.platform.remoteServers")
    }

    implementation(project(":core"))
}
