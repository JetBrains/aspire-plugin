package com.jetbrains.aspire.run.cli

import com.intellij.execution.RunManager
import com.intellij.execution.configurations.runConfigurationType
import com.intellij.ide.util.PropertiesComponent
import com.intellij.openapi.application.EDT
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.serviceAsync
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.diagnostic.trace
import com.intellij.openapi.project.Project
import com.jetbrains.aspire.run.hasConfigurationForAppHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.file.Path
import kotlin.io.path.isRegularFile
import kotlin.io.path.nameWithoutExtension

/**
 * Generates a default Aspire CLI run configuration for an app host described by `aspire.config.json`.
 *
 * Each app host is considered only once: a configuration is generated the first time the app host is seen,
 * and only if no other Aspire run configuration targets it. A configuration the user deletes isn't recreated.
 */
@Service(Service.Level.PROJECT)
internal class AspireCliConfigurationGenerator(private val project: Project) {
    companion object {
        private val LOG = logger<AspireCliConfigurationGenerator>()

        private const val GENERATED_APP_HOSTS_KEY = "aspire.cli.generated.run.configuration.app.hosts"
    }

    suspend fun generateDefaultConfiguration(appHostPath: Path) {
        if (!withContext(Dispatchers.IO) { appHostPath.isRegularFile() }) return

        val runManager = RunManager.getInstanceAsync(project)
        val properties = project.serviceAsync<PropertiesComponent>()
        withContext(Dispatchers.EDT) {
            generateConfiguration(appHostPath, runManager, properties)
        }
    }

    private fun generateConfiguration(appHostPath: Path, runManager: RunManager, properties: PropertiesComponent) {
        val appHostFilePath = appHostPath.toString()
        val generatedAppHosts = properties.getList(GENERATED_APP_HOSTS_KEY).orEmpty()
        if (appHostFilePath in generatedAppHosts) return

        // The app host is remembered even if it already has a configuration,
        // so deleting that configuration later doesn't bring a generated one back.
        properties.setList(GENERATED_APP_HOSTS_KEY, generatedAppHosts + appHostFilePath)

        if (runManager.hasConfigurationForAppHost(appHostPath)) return

        val configurationType = runConfigurationType<AspireCliConfigurationType>()
        val configurationName = runManager.suggestUniqueName(appHostPath.nameWithoutExtension, configurationType)
        val settings = runManager.createConfiguration(configurationName, configurationType)
        (settings.configuration as AspireCliRunConfiguration).cliOptions.appHostFilePath = appHostFilePath

        runManager.addConfiguration(settings)

        LOG.trace { "Generated default Aspire CLI configuration \"$configurationName\"" }
    }
}
