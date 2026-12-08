package com.jetbrains.aspire.run.config

import com.intellij.openapi.components.serviceAsync
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity
import com.jetbrains.aspire.extensions.AppHostRunConfigurationGeneratorExtension
import com.jetbrains.aspire.run.cli.AspireCliConfigurationGenerator
import kotlin.io.path.Path

/**
 * Creates default run configurations for the app host from [ASPIRE_CONFIG_JSON_NAME] in the project directory
 * (or in the directory from [AppHostRunConfigurationGeneratorExtension.findConfigDirectory]).
 *
 * An IDE can take over the app host with [AppHostRunConfigurationGeneratorExtension] (for example, Rider generates
 * its own configurations for `.csproj` and `.cs` app hosts). Otherwise, the app host gets an Aspire CLI run
 * configuration from [AspireCliConfigurationGenerator].
 */
internal class AspireConfigJsonStartupActivity : ProjectActivity {
    override suspend fun execute(project: Project) {
        val configDirectory = AppHostRunConfigurationGeneratorExtension.findConfigDirectory(project)
            ?: project.basePath?.let { Path(it) }
            ?: return
        val configPath = configDirectory.resolve(ASPIRE_CONFIG_JSON_NAME)
        val appHostPath = readAspireConfigAppHostPath(configPath) ?: return

        if (AppHostRunConfigurationGeneratorExtension.generateConfigurations(project, configPath, appHostPath)) return

        project.serviceAsync<AspireCliConfigurationGenerator>().generateDefaultConfiguration(appHostPath)
    }
}
