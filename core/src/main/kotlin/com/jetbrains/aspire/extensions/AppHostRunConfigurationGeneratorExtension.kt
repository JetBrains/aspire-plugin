package com.jetbrains.aspire.extensions

import com.intellij.openapi.extensions.ExtensionPointName
import com.intellij.openapi.project.Project
import org.jetbrains.annotations.ApiStatus
import java.nio.file.Path

/**
 * Lets an IDE take over the run configurations of an app host described by `aspire.config.json`.
 *
 * If no extension handles the app host, an Aspire CLI run configuration is generated for it.
 */
@ApiStatus.Internal
interface AppHostRunConfigurationGeneratorExtension {
    companion object {
        private val EP_NAME = ExtensionPointName<AppHostRunConfigurationGeneratorExtension>(
            "com.jetbrains.aspire.appHostRunConfigurationGenerator"
        )

        fun findConfigDirectory(project: Project): Path? =
            EP_NAME.extensionList.firstNotNullOfOrNull { it.findConfigDirectory(project) }

        suspend fun generateConfigurations(project: Project, configFile: Path, appHostFile: Path): Boolean {
            for (extension in EP_NAME.extensionList) {
                if (extension.generateConfigurations(project, configFile, appHostFile)) return true
            }
            return false
        }
    }

    /**
     * Returns the directory with the `aspire.config.json` file of [project] (for example, the solution directory
     * in Rider), or `null` to use the project base directory.
     */
    fun findConfigDirectory(project: Project): Path? = null

    /**
     * Generates the default run configurations for [appHostFile], or leaves them to another IDE mechanism.
     *
     * @param configFile the `aspire.config.json` file that points to [appHostFile]
     * @param appHostFile the resolved and normalized `appHost.path`
     * @return `true` if this extension handles the app host, so no Aspire CLI run configuration is needed
     */
    suspend fun generateConfigurations(project: Project, configFile: Path, appHostFile: Path): Boolean
}
