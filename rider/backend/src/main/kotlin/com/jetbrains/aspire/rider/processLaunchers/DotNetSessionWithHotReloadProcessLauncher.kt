package com.jetbrains.aspire.rider.processLaunchers

import com.intellij.execution.executors.DefaultRunExecutor
import com.intellij.execution.runners.ProgramRunner
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.project.Project
import com.jetbrains.aspire.rider.util.pathWithoutExeOrDllExtension
import com.jetbrains.rd.util.lifetime.Lifetime
import com.jetbrains.rider.model.RunnableProject
import com.jetbrains.rider.run.aspire.AspireProjectHotReloadConfigurationExtension
import com.jetbrains.rider.run.configurations.RuntimeHotReloadRunConfigurationInfo
import com.jetbrains.rider.run.configurations.launchSettings.LaunchSettingsJsonService
import com.jetbrains.rider.runtime.DotNetExecutable
import kotlin.io.path.Path

/**
 * An implementation of the `SessionProcessLauncherExtension` interface that modifies created [DotNetExecutable]
 * to apply a Hot Reload mechanism.
 */
internal abstract class DotNetSessionWithHotReloadProcessLauncher : DotNetRunnableSessionProcessLauncher() {
    companion object {
        private val LOG = logger<DotNetSessionWithHotReloadProcessLauncher>()
    }

    @Suppress("JetBrainsInternalApiUsage")
    protected abstract val hotReloadExtension: AspireProjectHotReloadConfigurationExtension

    @Suppress("JetBrainsInternalApiUsage")
    override suspend fun modifyDotNetExecutable(
        executable: DotNetExecutable,
        launchConfiguration: SessionProcessLaunchConfiguration,
        lifetime: Lifetime,
        project: Project
    ): Pair<DotNetExecutable, ProgramRunner.Callback?> {
        val sessionProjectPath = launchConfiguration.projectPath
        val runnableProject = findSupportedRunnableProjectByPath(sessionProjectPath, project)
            ?: return executable to null

        if (launchConfiguration.externalBuild != null && !runsProjectOutput(executable, runnableProject)) {
            LOG.info("Hot Reload is disabled for $sessionProjectPath because the process doesn't run the solution project output: ${executable.exePath}")
            return executable to null
        }

        val hotReloadRunInfo = RuntimeHotReloadRunConfigurationInfo(
            DefaultRunExecutor.EXECUTOR_ID,
            project,
            runnableProject,
            executable.projectTfm,
            null
        )

        val launchProfile = launchConfiguration.launchProfile
        val profile = if (!launchProfile.isNullOrEmpty()) {
            LaunchSettingsJsonService
                .getInstance(project)
                .loadLaunchSettingsSuspend(runnableProject)
                ?.let { it.profiles?.get(launchProfile) }
        } else null

        if (!hotReloadExtension.canExecute(lifetime, hotReloadRunInfo, profile)) {
            return executable to null
        }

        return hotReloadExtension.execute(executable, lifetime, project)
    }

    // Hot Reload applies changes compiled from the solution project.
    // For an externally built project, it is only safe if the process runs the same output that Rider builds.
    // An output is either the managed assembly or its apphost next to it.
    private fun runsProjectOutput(executable: DotNetExecutable, runnableProject: RunnableProject): Boolean {
        val executableOutput = Path(executable.exePath).normalize().pathWithoutExeOrDllExtension
        return runnableProject.projectOutputs.any {
            Path(it.exePath).normalize().pathWithoutExeOrDllExtension == executableOutput
        }
    }
}
