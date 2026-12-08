package com.jetbrains.aspire

import com.intellij.driver.client.Driver
import com.intellij.driver.sdk.ManualWaitForIndicators
import com.intellij.driver.sdk.waitForIndicators
import com.intellij.ide.starter.community.PublicIdeDownloader
import com.intellij.ide.starter.driver.engine.runIdeWithDriver
import com.intellij.ide.starter.ide.IdeDownloader
import com.intellij.ide.starter.ide.installer.IdeInstallerFile
import com.intellij.ide.starter.ide.installer.StandardInstaller
import com.intellij.ide.starter.models.IdeInfo
import com.intellij.ide.starter.models.TestCase
import com.intellij.ide.starter.project.LocalProjectInfo
import com.intellij.ide.starter.runner.IDECommandLine
import com.intellij.ide.starter.runner.Starter
import com.intellij.openapi.util.SystemInfo
import com.intellij.tools.ide.starter.product.rider.Rider
import java.nio.file.FileSystemException
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.copyTo
import kotlin.io.path.createLinkPointingTo
import kotlin.io.path.deleteIfExists
import kotlin.io.path.extension
import kotlin.io.path.inputStream
import kotlin.io.path.nameWithoutExtension
import kotlin.time.Duration.Companion.minutes

internal const val DEFAULT_ASPIRE_SOLUTION = "DefaultAspireSolution"
internal const val DEFAULT_ASPIRE_APP_HOST = "DefaultAspireSolution.AppHost"

private val solutionLoadTimeout = 10.minutes
private val ideRunTimeout = 20.minutes

/**
 * Starts Rider with the plugin built by `buildPlugin`, opens a copy of `testData/solutions/[solutionName]`
 * and runs [block] after all background activities are finished.
 */
internal fun runRiderWithSolution(
    testName: String,
    tempDir: Path,
    solutionName: String = DEFAULT_ASPIRE_SOLUTION,
    block: Driver.() -> Unit
) {
    val solutionDir = copySolution(solutionName, tempDir)
    val solutionFile = solutionDir.resolve("$solutionName.sln")
    val projectInfo = LocalProjectInfo(solutionDir)
    val publicRiderTestCase = TestCase(IdeInfo.Rider, projectInfo).withVersion(requiredSystemProperty("ide.test.version"))
    val riderInfo = publicRiderTestCase.ideInfo.copy(getInstaller = {
        val downloader = WindowsZipIdeDownloader()
        StandardInstaller(downloader)
    })
    val testCase = publicRiderTestCase.onIDE(riderInfo)
    val pluginArchive = Path(requiredSystemProperty("path.to.build.plugin"))
    val commandLine = IDECommandLine.Args(solutionFile.toAbsolutePath().toString())

    Starter.newContext(testName, testCase)
        .apply { pluginConfigurator.installPluginFromPath(pluginArchive) }
        .applyVMOptionsPatch {
            // Starter trusts only the project path it knows, which may differ from the solution path Rider opens
            addSystemProperty("idea.trust.all.projects", true)
            addSystemProperty("ide.show.tips.on.startup.default.value", false)
            addSystemProperty("eap.login.enabled", false)
        }
        .runIdeWithDriver(commandLine = commandLine, runTimeout = ideRunTimeout)
        .useDriverAndCloseIde {
            // `pauseOnIndicators` only waits for projects already open when the driver connects,
            // but Rider opens the solution from the command line after that.
            @OptIn(ManualWaitForIndicators::class)
            waitForIndicators(solutionLoadTimeout)
            block()
        }
}

private fun copySolution(solutionName: String, tempDir: Path): Path {
    val testDataDir = Path(requiredSystemProperty("aspire.ui.test.data.path"))
    val sourceDir = testDataDir.resolve("solutions").resolve(solutionName)
    val targetDir = tempDir.resolve(solutionName)
    sourceDir.toFile().copyRecursively(targetDir.toFile())
    testDataDir.resolve("NuGet.config").copyTo(tempDir.resolve("NuGet.config"))

    return targetDir
}

/**
 * On Windows x64, [PublicIdeDownloader] downloads the `.win.zip` distribution but saves it with the `.exe` extension,
 * so Starter unpacks it as an installer with 7-Zip, and the run fails if 7-Zip is not installed. This downloader
 * exposes the same file under the `.zip` extension, so Starter unpacks it without 7-Zip. The `.exe` stays in place,
 * which keeps the cached download reusable by the next runs.
 */
private class WindowsZipIdeDownloader : IdeDownloader {
    private val delegate = PublicIdeDownloader()

    override fun downloadIdeInstaller(ideInfo: IdeInfo, installerDirectory: Path): IdeInstallerFile {
        val installer = delegate.downloadIdeInstaller(ideInfo, installerDirectory)
        val installerFile = installer.installerFile
        if (!SystemInfo.isWindows || installerFile.extension != "exe" || !installerFile.isZipArchive()) return installer

        val zipFile = installerFile.resolveSibling("${installerFile.nameWithoutExtension}.zip")
        // Recreate the alias on every run, so it never points to an outdated download
        zipFile.deleteIfExists()
        try {
            zipFile.createLinkPointingTo(installerFile)
        } catch (_: FileSystemException) {
            installerFile.copyTo(zipFile)
        } catch (_: UnsupportedOperationException) {
            installerFile.copyTo(zipFile)
        }

        return IdeInstallerFile(zipFile, installer.buildNumber)
    }

    private fun Path.isZipArchive(): Boolean {
        val signature = inputStream().use { it.readNBytes(ZIP_SIGNATURE.size) }
        return signature.contentEquals(ZIP_SIGNATURE)
    }

    private companion object {
        private val ZIP_SIGNATURE = byteArrayOf(0x50, 0x4B, 0x03, 0x04)
    }
}

private fun requiredSystemProperty(name: String): String =
    checkNotNull(System.getProperty(name)) { "System property '$name' is not set. Run the tests with the `testUi` Gradle task." }
