import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.jetbrains.intellij.platform.gradle.Constants
import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.intellij.platform.gradle.tasks.PrepareSandboxTask
import org.jetbrains.intellij.platform.gradle.tasks.VerifyPluginTask
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import kotlin.io.path.absolute
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile

plugins {
    alias(libs.plugins.kotlin)
    alias(libs.plugins.serialization)
    alias(libs.plugins.intelliJPlatform)
    alias(libs.plugins.changelog)
}

val dotnetBuildConfiguration = providers.gradleProperty("dotnetBuildConfiguration").get()

val riderSdkPath by lazy {
    val path = intellijPlatform.platformPath.resolve("lib/DotNetSdkForRdPlugins").absolute()
    if (!path.isDirectory()) error("$path does not exist or not a directory")

    println("Rider SDK path: $path")
    return@lazy path
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        freeCompilerArgs.add("-Xcontext-parameters")
    }
}

// Dependencies are managed with Gradle version catalog - read more: https://docs.gradle.org/current/userguide/version_catalogs.html
dependencies {
    // IntelliJ Platform Gradle Plugin Dependencies Extension - read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-dependencies-extension.html
    intellijPlatform {
        rider(providers.gradleProperty("riderVersion")) {
            useInstaller = false
            useCache = true
        }

        pluginModule(implementation(project(":shared")))
        pluginModule(implementation(project(":core")))
        pluginModule(implementation(project(":core.frontend")))
        pluginModule(implementation(project(":services.frontend")))
        pluginModule(implementation(project(":services.backend")))
        pluginModule(implementation(project(":diagram.frontend")))
        pluginModule(implementation(project(":diagram.backend")))
        pluginModule(implementation(project(":docker.backend")))
        pluginModule(implementation(project(":database.frontend")))
        pluginModule(implementation(project(":database.backend")))
//        pluginModule(implementation(project(":opentelemetry")))
        pluginModule(implementation(project(":rider.backend")))
        pluginModule(implementation(project(":rider.frontend")))

        testFramework(TestFrameworkType.Bundled)

        testBundledPlugins("tanvd.grazi")
        testBundledModule("intellij.rider.rdclient.dotnet")
        testBundledModule("intellij.rd.client")
        testBundledModule("intellij.platform.debugger")
        testBundledPlugin("intellij.structureView.plugin")
        testBundledPlugin("intellij.bookmarks.plugin")
        testBundledPlugin("org.jetbrains.plugins.terminal")
        testBundledModule("intellij.terminal.frontend")
    }

    compileOnly(libs.serializationJson)
    testImplementation(libs.junit.jupiter.api)
    testImplementation(libs.junit.jupiter.params)
    testRuntimeOnly(libs.opentest4j)
    testRuntimeOnly(libs.junit.jupiter.engine)
    testRuntimeOnly(libs.junit.platform.launcher)
    testRuntimeOnly(libs.junit)
    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.kotlinx.coroutines.test) {
        exclude(group = "org.jetbrains.kotlinx", module = "kotlinx-coroutines-core")
        exclude(group = "org.jetbrains.kotlinx", module = "kotlinx-coroutines-core-jvm")
        exclude(group = "org.jetbrains.kotlinx", module = "kotlinx-coroutines-bom")
    }

    testUiRuntimeOnly(libs.junit)
}

// Configure IntelliJ Platform Gradle Plugin - read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-extension.html
intellijPlatform {
    publishing {
        hidden = true
    }

    pluginVerification {
        ignoredProblemsFile = layout.projectDirectory.file("gradle/plugin-verifier-ignored-problems.txt")
        failureLevel = listOf(
            VerifyPluginTask.FailureLevel.COMPATIBILITY_PROBLEMS,
            VerifyPluginTask.FailureLevel.OVERRIDE_ONLY_API_USAGES,
        )
        ides {
            create(
                IntelliJPlatformType.Rider,
                providers.gradleProperty("pluginVerificationIdeVersion").get()
            ) {
                useInstaller = false
                useCache = true
            }
        }
    }
}

tasks {
    val generateDotNetSdkProperties by registering {
        val dotNetSdkGeneratedPropsFile = projectDir.resolve("build/DotNetSdkPath.Generated.props")
        doLast {
            dotNetSdkGeneratedPropsFile.writeTextIfChanged("""
            <Project>
              <PropertyGroup>
                <DotNetSdkPath>$riderSdkPath</DotNetSdkPath>
              </PropertyGroup>
            </Project>
            """.trimIndent())
        }
    }

    val generateNuGetConfig by registering {
        val nuGetConfigFile = projectDir.resolve("nuget.config")
        doLast {
            nuGetConfigFile.writeTextIfChanged("""
            <?xml version="1.0" encoding="utf-8"?>
            <!-- Auto-generated from 'generateNuGetConfig' task of build.gradle.kts -->
            <!-- Run `gradlew prepareDotNetPart` to regenerate -->
            <configuration>
                <packageSources>
                    <add key="rider-sdk" value="$riderSdkPath" />
                </packageSources>
            </configuration>
            """.trimIndent())
        }
    }

    val rdGen = ":protocol:rdgen"

    val prepareDotNetPart by registering {
        dependsOn(rdGen, generateDotNetSdkProperties, generateNuGetConfig)
    }

    val compileDotNet by registering(Exec::class) {
        dependsOn(prepareDotNetPart)
        inputs.property("dotnetBuildConfiguration", dotnetBuildConfiguration)

        executable("./dotnet.cmd")
        args("build", "-consoleLoggerParameters:ErrorsOnly", "-c", dotnetBuildConfiguration, "AspirePlugin.slnx")
    }

    withType<KotlinCompile> {
        dependsOn(rdGen)
    }

    buildPlugin {
        dependsOn(compileDotNet)
        archiveBaseName.set("aspire-plugin")
    }

    withType<PrepareSandboxTask> {
        dependsOn(compileDotNet)

        val outputFolder = file("$projectDir/src/dotnet/AspirePlugin/bin/$dotnetBuildConfiguration")
        val pluginFiles = listOf(
            "$outputFolder/AspirePlugin.dll",
            "$outputFolder/AspirePlugin.pdb"
        )

        for (f in pluginFiles) {
            from(f) { into("${rootProject.name}/dotnet") }
        }

        doLast {
            for (f in pluginFiles) {
                val file = file(f)
                if (!file.exists()) throw RuntimeException("File \"$file\" does not exist")
            }
        }
    }

    test {
        // Ignore IJ Platform JUnit5 framework set up and tear down
        systemProperty("intellij.build.test.ignoreFirstAndLastTests", "true")
        // Avoid a Rider test framework teardown race between the lightweight backend and the IntelliJ application
        systemProperty("lightweight.backend.enabled", "false")
        // Work around the Rider 2026.3.0.1 PSI read-action listener race during test startup.
        systemProperty("psi.enable.persistent.syntax.tree", "false")
        systemProperty("psi.enable.persistent.syntax.tree.locking.listener", "false")
        useJUnitPlatform()
        environment["LOCAL_ENV_RUN"] = "true"
    }

    named<Test>("testUi") {
        systemProperty("aspire.ui.test.data.path", layout.projectDirectory.dir("testData").asFile.absolutePath)
    }

    withType<Test>().configureEach {
        testLogging {
            // Pass `-PtestShowStandardStreams=false` to keep test output only in reports and IDE logs
            showStandardStreams = providers.gradleProperty("testShowStandardStreams").map(String::toBoolean).getOrElse(true)
            exceptionFormat = TestExceptionFormat.FULL
        }
    }
}

val riderModel: Configuration by configurations.creating {
    isCanBeConsumed = true
    isCanBeResolved = false
}

artifacts {
    add(riderModel.name, provider {
        intellijPlatform.platformPath.resolve("lib/rd/rider-model.jar").also {
            check(it.isRegularFile()) {
                "rider-model.jar is not found at \"$it\"."
            }
        }
    }) {
        builtBy(Constants.Tasks.INITIALIZE_INTELLIJ_PLATFORM_PLUGIN)
    }
}

fun File.writeTextIfChanged(content: String) {
    val bytes = content.toByteArray()

    if (!exists() || !readBytes().contentEquals(bytes)) {
        println("Writing $path")
        parentFile.mkdirs()
        writeBytes(bytes)
    }
}
