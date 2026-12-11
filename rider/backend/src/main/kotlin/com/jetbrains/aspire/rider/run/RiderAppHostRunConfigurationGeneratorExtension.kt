package com.jetbrains.aspire.rider.run

import com.intellij.openapi.components.serviceAsync
import com.intellij.openapi.project.Project
import com.jetbrains.aspire.extensions.AppHostRunConfigurationGeneratorExtension
import com.jetbrains.aspire.rider.run.file.AspireFileConfigurationGenerator
import com.jetbrains.rider.projectView.solutionDirectory
import java.nio.file.Path
import kotlin.io.path.extension

/**
 * Looks for `aspire.config.json` in the solution directory and takes over the .NET app hosts from it,
 * so they don't get an Aspire CLI run configuration:
 *
 * - A project-based app host (`.csproj`) is left to [AspireConfigurationType.tryCreateDefault].
 * - A file-based app host (`.cs`) gets file-based configurations from [AspireFileConfigurationGenerator].
 */
internal class RiderAppHostRunConfigurationGeneratorExtension : AppHostRunConfigurationGeneratorExtension {
    override fun findConfigDirectory(project: Project): Path = project.solutionDirectory.toPath()

    override suspend fun generateConfigurations(project: Project, configFile: Path, appHostFile: Path): Boolean {
        val extension = appHostFile.extension
        return when {
            extension.equals("csproj", true) -> true
            extension.equals("cs", true) -> {
                project.serviceAsync<AspireFileConfigurationGenerator>()
                    .generateDefaultConfigurations(configFile, appHostFile)
                true
            }

            else -> false
        }
    }
}
