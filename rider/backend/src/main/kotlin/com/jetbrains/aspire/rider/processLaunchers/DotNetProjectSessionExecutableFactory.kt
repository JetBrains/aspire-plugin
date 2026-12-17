package com.jetbrains.aspire.rider.processLaunchers

import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.diagnostic.trace
import com.intellij.openapi.project.Project
import com.intellij.util.io.systemIndependentPath
import com.jetbrains.aspire.rider.launchProfiles.getWorkingDirectory
import com.jetbrains.aspire.rider.processLaunchers.executableLibrary.ExecutableLibraryExecutableFactory
import com.jetbrains.aspire.rider.run.AspireRiderRunConfiguration
import com.jetbrains.aspire.rider.util.MSBuildPropertyService
import com.jetbrains.aspire.rider.util.ProjectRunProperties
import com.jetbrains.aspire.rider.util.findByProjectPath
import com.jetbrains.aspire.rider.util.getActiveDotNetCliPath
import com.jetbrains.aspire.rider.util.getStartBrowserAction
import com.jetbrains.aspire.rider.util.parseTargetFrameworkId
import com.jetbrains.aspire.rider.util.toProjectRunProperties
import com.jetbrains.aspire.settings.AspireSettings
import com.jetbrains.rider.model.RunnableProject
import com.jetbrains.rider.model.RunnableProjectKind
import com.jetbrains.rider.model.runnableProjectsModel
import com.jetbrains.rider.projectView.solution
import com.jetbrains.rider.run.configurations.TerminalMode
import com.jetbrains.rider.run.configurations.launchSettings.LaunchSettingsJson
import com.jetbrains.rider.run.configurations.launchSettings.commands.ExecutableCommand
import com.jetbrains.rider.run.environment.MSBuildEvaluator
import com.jetbrains.rider.runtime.DotNetExecutable
import com.jetbrains.rider.runtime.dotNetCore.DotNetCoreRuntimeType
import org.jetbrains.annotations.ApiStatus
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.absolutePathString

/**
 * Factory class for creating instances of [com.jetbrains.rider.runtime.DotNetExecutable] from an Aspire session request based on a regular .NET project.
 *
 * The executable runs either the output of the AppHost build (if the project was built externally),
 * the output of the solution project, or the command that MSBuild resolves for a project outside the solution.
 */
@ApiStatus.Internal
@Service(Service.Level.PROJECT)
internal class DotNetProjectSessionExecutableFactory(private val project: Project) {
    companion object {
        fun getInstance(project: Project) = project.service<DotNetProjectSessionExecutableFactory>()

        private val LOG = logger<DotNetProjectSessionExecutableFactory>()

        private const val TARGET_PATH_PROPERTY = "TargetPath"
    }

    suspend fun createExecutable(
        launchConfiguration: SessionProcessLaunchConfiguration,
        aspireRunConfiguration: AspireRiderRunConfiguration?,
        addBrowserAction: Boolean,
        runnableProjectKinds: List<RunnableProjectKind>
    ): SessionExecutable? {
        val sessionProjectPath = launchConfiguration.projectPath
        val runnableProject =
            project.solution.runnableProjectsModel.findByProjectPath(sessionProjectPath) {
                runnableProjectKinds.contains(it.kind)
            }
        val externalBuild = launchConfiguration.externalBuild

        return when {
            externalBuild != null -> getExecutableForExternalBuild(
                sessionProjectPath,
                externalBuild,
                runnableProject,
                launchConfiguration,
                aspireRunConfiguration,
                addBrowserAction
            )

            runnableProject != null -> getExecutableForRunnableProject(
                sessionProjectPath,
                runnableProject,
                launchConfiguration,
                aspireRunConfiguration,
                addBrowserAction
            )

            else -> getExecutableForExternalProject(
                sessionProjectPath,
                launchConfiguration,
                aspireRunConfiguration,
                addBrowserAction
            )
        }
    }

    /**
     * The AppHost has already built the project, so it isn't built again.
     * The executable runs the command that MSBuild resolves for the same build inputs.
     *
     * @param runnableProject the solution project, or `null` if the project isn't in the solution.
     */
    private suspend fun getExecutableForExternalBuild(
        sessionProjectPath: Path,
        buildSettings: ExternalBuildSettings,
        runnableProject: RunnableProject?,
        launchConfiguration: SessionProcessLaunchConfiguration,
        aspireRunConfiguration: AspireRiderRunConfiguration?,
        addBrowserAction: Boolean
    ): SessionExecutable? {
        val propertyService = MSBuildPropertyService.getInstance(project)
        val launchProfile = getLaunchProfile(launchConfiguration, sessionProjectPath, project)
        val properties = propertyService.getExternallyBuiltProjectRunProperties(
            sessionProjectPath,
            buildSettings.configuration,
            buildSettings.environment,
            buildSettings.workingDirectory
        ).getOrElse {
            LOG.warn("Unable to get MSBuild run properties of $sessionProjectPath", it)
            return null
        }

        // The `Executable` launch profile chosen by the user replaces the MSBuild command
        if (launchProfile != null && launchProfile.commandName.equals(ExecutableCommand.COMMAND_NAME, true)) {
            val targetFramework = parseTargetFrameworkId(properties.targetFramework)
            val executable = ExecutableLibraryExecutableFactory.getInstance(project)
                .createExecutable(launchConfiguration, launchProfile, targetFramework)
            if (executable == null) {
                LOG.warn("Unable to create an executable from the launch profile of $sessionProjectPath")
                return null
            }

            // The process isn't the project output, so changes of the solution project can't be applied to it
            return SessionExecutable(executable, canApplyHotReload = false)
        }

        val dotNetCliPath = getActiveDotNetCliPath(project).getOrElse {
            LOG.warn("Unable to resolve MSBuild run command of $sessionProjectPath", it)
            return null
        }
        val runProperties = properties.toProjectRunProperties(sessionProjectPath, dotNetCliPath).getOrElse {
            LOG.warn("Unable to resolve MSBuild run command of $sessionProjectPath", it)
            return null
        }
        val canApplyHotReload = runnableProject != null && isSolutionProjectOutput(runProperties, runnableProject)

        return createExecutableFromRunProperties(
            launchConfiguration,
            launchProfile,
            runProperties,
            aspireRunConfiguration,
            addBrowserAction,
            canApplyHotReload
        )
    }

    // Hot Reload applies changes compiled from the solution project.
    // For an externally built project, it is only safe if the process uses the same output that Rider builds.
    // The process can run the output directly or serve it (e.g., a Blazor WebAssembly dev server),
    // so the `TargetPath` of both builds is compared instead of the process executable.
    private suspend fun isSolutionProjectOutput(
        properties: ProjectRunProperties,
        runnableProject: RunnableProject
    ): Boolean {
        val output = properties.runCommand.targetPath ?: return false

        val request = MSBuildEvaluator.PropertyRequest(
            runnableProject.projectFilePath,
            properties.targetFramework,
            listOf(TARGET_PATH_PROPERTY)
        )
        val solutionProjectOutput = MSBuildEvaluator.getInstance(project)
            .evaluatePropertiesSuspending(request)[TARGET_PATH_PROPERTY]
            ?.takeIf { it.isNotBlank() }
            ?.let { Path(it).normalize() }

        if (output != solutionProjectOutput) {
            LOG.info("Hot Reload is disabled for ${runnableProject.projectFilePath} because the process doesn't use the solution project output: $output")
            return false
        }

        return true
    }

    private suspend fun getExecutableForRunnableProject(
        sessionProjectPath: Path,
        runnableProject: RunnableProject,
        launchConfiguration: SessionProcessLaunchConfiguration,
        aspireRunConfiguration: AspireRiderRunConfiguration?,
        addBrowserAction: Boolean
    ): SessionExecutable? {
        val output = runnableProject.projectOutputs.firstOrNull() ?: return null
        val launchProfile = getLaunchProfile(launchConfiguration, runnableProject, project)
        val executablePath = output.exePath
        val workingDirectory = getWorkingDirectory(launchProfile, output)
        val arguments =
            mergeArguments(launchConfiguration.args, output.defaultArguments, launchProfile?.commandLineArgs)
        val envs = mergeEnvironmentVariables(launchConfiguration.envs, launchProfile?.environmentVariables)

        val executableParams = getExecutableParams(
            sessionProjectPath,
            executablePath,
            workingDirectory,
            arguments,
            envs,
            output.tfm,
            project
        )

        val browserSettings = launchProfile?.let {
            getStartBrowserSettings(
                project,
                Path(runnableProject.projectFilePath),
                it,
                envs,
                output.tfm,
                aspireRunConfiguration
            )
        }
        val launchBrowser = AspireSettings.getInstance().doNotLaunchBrowserForProjects.not()
        val browserAction =
            if (launchBrowser && addBrowserAction && browserSettings != null && aspireRunConfiguration != null) {
                getStartBrowserAction(aspireRunConfiguration, browserSettings)
            } else {
                { _, _, _ -> }
            }

        LOG.trace { "Executable parameters for runnable project (${runnableProject.projectFilePath}): $executableParams" }
        LOG.trace { "Browser settings for runnable project (${runnableProject.projectFilePath}): $browserSettings" }

        val executable = DotNetExecutable(
            executableParams.executablePath ?: executablePath,
            executableParams.tfm ?: output.tfm,
            executableParams.workingDirectoryPath ?: workingDirectory,
            executableParams.commandLineArgumentString ?: arguments,
            TerminalMode.Auto,
            executableParams.environmentVariables,
            false,
            browserAction,
            null,
            "",
            !executablePath.endsWith(".dll", true),
            DotNetCoreRuntimeType,
        )

        return SessionExecutable(executable, browserSettings)
    }

    private suspend fun getExecutableForExternalProject(
        sessionProjectPath: Path,
        launchConfiguration: SessionProcessLaunchConfiguration,
        aspireRunConfiguration: AspireRiderRunConfiguration?,
        addBrowserAction: Boolean
    ): SessionExecutable? {
        val propertyService = MSBuildPropertyService.getInstance(project)
        val runProperties = propertyService.getProjectRunProperties(sessionProjectPath).getOrElse {
            LOG.warn("Unable to get MSBuild run properties of $sessionProjectPath", it)
            return null
        }
        val dotNetCliPath = getActiveDotNetCliPath(project).getOrElse {
            LOG.warn("Unable to resolve MSBuild run command of $sessionProjectPath", it)
            return null
        }
        val properties = runProperties.toProjectRunProperties(sessionProjectPath, dotNetCliPath).getOrElse {
            LOG.warn("Unable to resolve MSBuild run command of $sessionProjectPath", it)
            return null
        }
        val launchProfile = getLaunchProfile(launchConfiguration, sessionProjectPath, project)

        return createExecutableFromRunProperties(
            launchConfiguration,
            launchProfile,
            properties,
            aspireRunConfiguration,
            addBrowserAction
        )
    }

    /**
     * Creates an executable that runs the session project as described by the MSBuild run [properties].
     */
    private suspend fun createExecutableFromRunProperties(
        launchConfiguration: SessionProcessLaunchConfiguration,
        launchProfile: LaunchSettingsJson.Profile?,
        properties: ProjectRunProperties,
        aspireRunConfiguration: AspireRiderRunConfiguration?,
        addBrowserAction: Boolean,
        canApplyHotReload: Boolean = true
    ): SessionExecutable {
        val sessionProjectPath = launchConfiguration.projectPath
        val runCommand = properties.runCommand
        val executablePath = runCommand.executablePath.systemIndependentPath
        val workingDirectory = getWorkingDirectory(launchProfile, properties)
        val arguments = mergeArguments(launchConfiguration.args, runCommand.arguments, launchProfile?.commandLineArgs)
        val envs = mergeEnvironmentVariables(launchConfiguration.envs, launchProfile?.environmentVariables)

        val executableParams = getExecutableParams(
            sessionProjectPath,
            executablePath,
            workingDirectory,
            arguments,
            envs,
            properties.targetFramework,
            project
        )

        val browserSettings = launchProfile?.let {
            getStartBrowserSettings(
                project,
                sessionProjectPath,
                it,
                envs,
                properties.targetFramework,
                aspireRunConfiguration
            )
        }
        val launchBrowser = AspireSettings.getInstance().doNotLaunchBrowserForProjects.not()
        val browserAction =
            if (launchBrowser && addBrowserAction && browserSettings != null && aspireRunConfiguration != null) {
                getStartBrowserAction(aspireRunConfiguration, browserSettings)
            } else {
                { _, _, _ -> }
            }

        LOG.trace { "Executable parameters for external project (${sessionProjectPath.absolutePathString()}): $executableParams" }
        LOG.trace { "Browser settings for external project (${sessionProjectPath.absolutePathString()}): $browserSettings" }

        val executable = DotNetExecutable(
            executableParams.executablePath ?: executablePath,
            executableParams.tfm ?: properties.targetFramework,
            executableParams.workingDirectoryPath ?: workingDirectory,
            executableParams.commandLineArgumentString ?: arguments,
            TerminalMode.Auto,
            executableParams.environmentVariables,
            false,
            browserAction,
            null,
            "",
            !executablePath.endsWith(".dll", true),
            DotNetCoreRuntimeType
        )

        return SessionExecutable(
            executable,
            browserSettings,
            runCommand.runsProjectOutput,
            canApplyHotReload
        )
    }
}