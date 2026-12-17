@file:Suppress("UnstableApiUsage")

package com.jetbrains.aspire.rider.processLaunchers

import com.intellij.execution.RunManager
import com.intellij.execution.configurations.ConfigurationTypeUtil
import com.intellij.execution.configurations.RunProfile
import com.intellij.execution.executors.DefaultDebugExecutor
import com.intellij.execution.executors.DefaultRunExecutor
import com.intellij.execution.process.ProcessListener
import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.execution.runners.ExecutionEnvironmentBuilder
import com.intellij.execution.runners.ProgramRunner
import com.intellij.execution.ui.RunContentDescriptor
import com.intellij.ide.browsers.StartBrowserSettings
import com.intellij.openapi.application.EDT
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.diagnostic.trace
import com.intellij.openapi.project.Project
import com.jetbrains.aspire.otlp.OpenTelemetryProtocolServerExtension
import com.jetbrains.aspire.rider.run.AspireConfigurationType
import com.jetbrains.aspire.rider.run.AspireRiderRunConfiguration
import com.jetbrains.aspire.run.AspireRunConfigurationManager
import com.jetbrains.aspire.worker.AspireWorker
import com.jetbrains.rd.util.lifetime.Lifetime
import com.jetbrains.rider.run.configurations.RunnableProjectKinds
import com.jetbrains.rider.run.environment.withDetectedExecutableType
import com.jetbrains.rider.runtime.DotNetExecutable
import com.jetbrains.rider.runtime.DotNetRuntime
import com.jetbrains.rider.runtime.RiderDotNetActiveRuntimeHost
import com.jetbrains.rider.runtime.dotNetCore.DotNetCoreRuntime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.file.Path

/**
 * An implementation of the [DotNetSessionProcessLauncherExtension] interface that creates a [DotNetExecutable]
 * from a [SessionProcessLaunchConfiguration] and uses it to create Run/Debug profiles.
 */
internal abstract class DotNetSessionProcessLauncher : DotNetSessionProcessLauncherExtension {
    companion object {
        private val LOG = logger<DotNetSessionProcessLauncher>()

        private const val OTEL_EXPORTER_OTLP_ENDPOINT = "OTEL_EXPORTER_OTLP_ENDPOINT"
    }

    override suspend fun launchRunProcess(
        sessionId: String,
        launchConfiguration: SessionProcessLaunchConfiguration,
        sessionProcessEventListener: ProcessListener,
        sessionProcessLifetime: Lifetime,
        appHostFile: Path,
        project: Project
    ) {
        LOG.trace { "Starting run session for ${launchConfiguration.projectPath}" }

        val aspireRunConfig = getAspireRunConfiguration(appHostFile, project)
        val sessionExecutable = getDotNetExecutable(
            launchConfiguration,
            false,
            aspireRunConfig,
            project,
            sessionProcessLifetime
        )
        if (sessionExecutable == null) {
            LOG.warn("Unable to create a run executable for the project ${launchConfiguration.projectPath}")
            sessionProcessEventListener.processNotStarted()
            return
        }

        startRunProcess(
            sessionId,
            launchConfiguration,
            sessionExecutable,
            sessionProcessEventListener,
            sessionProcessLifetime,
            appHostFile,
            project
        )
    }

    private suspend fun startRunProcess(
        sessionId: String,
        launchConfiguration: SessionProcessLaunchConfiguration,
        sessionExecutable: SessionExecutable,
        sessionProcessEventListener: ProcessListener,
        sessionProcessLifetime: Lifetime,
        appHostFile: Path,
        project: Project
    ) {
        val executableWithDetectedType = sessionExecutable.executable.withDetectedExecutableType()
        val executableWithOTLPEndpoint = modifyDotNetExecutableToUseCustomOTLPEndpoint(executableWithDetectedType)
        val (modifiedExecutable, callback) = modifyDotNetExecutable(
            sessionExecutable.copy(executable = executableWithOTLPEndpoint),
            launchConfiguration,
            sessionProcessLifetime,
            project
        )
        val runtime = getDotNetRuntime(modifiedExecutable, project)
        if (runtime == null) {
            sessionProcessEventListener.processNotStarted()
            return
        }

        val projectPath = launchConfiguration.projectPath
        val profile = getRunProfile(
            sessionId,
            projectPath,
            modifiedExecutable,
            runtime,
            sessionProcessEventListener,
            sessionProcessLifetime,
            appHostFile
        )

        executeProfile(profile, false, callback, sessionProcessEventListener, project)
    }

    override suspend fun launchDebugProcess(
        sessionId: String,
        launchConfiguration: SessionProcessLaunchConfiguration,
        sessionProcessEventListener: ProcessListener,
        sessionProcessLifetime: Lifetime,
        appHostFile: Path,
        project: Project
    ) {
        LOG.trace { "Starting debug session for project ${launchConfiguration.projectPath}" }

        val aspireRunConfig = getAspireRunConfiguration(appHostFile, project)
        val sessionExecutable =
            getDotNetExecutable(launchConfiguration, true, aspireRunConfig, project, sessionProcessLifetime)
        if (sessionExecutable == null) {
            LOG.warn("Unable to create a debug executable for the project ${launchConfiguration.projectPath}")
            sessionProcessEventListener.processNotStarted()
            return
        }

        val (executable, browserSettings) = sessionExecutable
        if (!canRunUnderDebugger(sessionExecutable)) {
            LOG.warn("Running ${launchConfiguration.projectPath} without debugger because the executable doesn't run the project output: ${executable.exePath}")
            startRunProcess(
                sessionId,
                launchConfiguration,
                sessionExecutable,
                sessionProcessEventListener,
                sessionProcessLifetime,
                appHostFile,
                project
            )
            return
        }

        startDebugProcess(
            sessionId,
            launchConfiguration,
            executable,
            browserSettings,
            sessionProcessEventListener,
            sessionProcessLifetime,
            appHostFile,
            project
        )
    }

    private suspend fun startDebugProcess(
        sessionId: String,
        launchConfiguration: SessionProcessLaunchConfiguration,
        executable: DotNetExecutable,
        browserSettings: StartBrowserSettings?,
        sessionProcessEventListener: ProcessListener,
        sessionProcessLifetime: Lifetime,
        appHostFile: Path,
        project: Project
    ) {
        val executableWithDetectedType = executable.withDetectedExecutableType()
        val modifiedExecutable = modifyDotNetExecutableToUseCustomOTLPEndpoint(executableWithDetectedType)
        val runtime = getDotNetRuntime(modifiedExecutable, project)
        if (runtime == null) {
            sessionProcessEventListener.processNotStarted()
            return
        }

        val projectPath = launchConfiguration.projectPath
        val profile = getDebugProfile(
            sessionId,
            projectPath,
            modifiedExecutable,
            runtime,
            browserSettings,
            sessionProcessEventListener,
            sessionProcessLifetime,
            appHostFile
        )

        executeProfile(profile, true, null, sessionProcessEventListener, project)
    }

    protected suspend fun getAspireRunConfiguration(appHostFile: Path, project: Project): AspireRiderRunConfiguration? {
        val appHostId = AspireWorker.getInstance(project)
            .getAppHostByPath(appHostFile)?.id
            ?: return null
        val name = AspireRunConfigurationManager.getInstance(project)
            .getRunConfigurationNameForAppHost(appHostId)
            ?: return null

        val configurationType = ConfigurationTypeUtil.findConfigurationType(AspireConfigurationType::class.java)
        val runConfiguration = RunManager.getInstanceAsync(project)
            .getConfigurationsList(configurationType)
            .singleOrNull { it is AspireRiderRunConfiguration && it.name == name }
        if (runConfiguration == null) {
            LOG.warn("Unable to find Aspire run configuration type: $name")
        }

        return runConfiguration as? AspireRiderRunConfiguration
    }

    private suspend fun getDotNetRuntime(executable: DotNetExecutable, project: Project): DotNetCoreRuntime? {
        val runtime = DotNetRuntime.detectRuntimeForProject(
            project,
            RunnableProjectKinds.DotNetCore,
            RiderDotNetActiveRuntimeHost.getInstance(project),
            executable.runtimeType,
            executable.exePath,
            executable.projectTfm
        )?.runtime as? DotNetCoreRuntime
        if (runtime == null) {
            LOG.warn("Unable to detect runtime for executable: ${executable.exePath}")
        }

        return runtime
    }

    protected abstract suspend fun getDotNetExecutable(
        launchConfiguration: SessionProcessLaunchConfiguration,
        isDebugSession: Boolean,
        aspireRunConfiguration: AspireRiderRunConfiguration?,
        project: Project,
        sessionProcessLifetime: Lifetime,
    ): SessionExecutable?

    private fun modifyDotNetExecutableToUseCustomOTLPEndpoint(executable: DotNetExecutable): DotNetExecutable {
        val extension = OpenTelemetryProtocolServerExtension.getEnabledExtension()
        val otlpEndpoint = extension?.getOTLPServerEndpoint() ?: return executable

        LOG.trace { "Setting OTEL_EXPORTER_OTLP_ENDPOINT variable to $otlpEndpoint" }
        val envs = executable.environmentVariables.toMutableMap()
        envs[OTEL_EXPORTER_OTLP_ENDPOINT] = otlpEndpoint

        return executable.copy(environmentVariables = envs)
    }

    /**
     * Whether a debug session starts the [sessionExecutable] under the debugger.
     * Otherwise, the debug session falls back to a run session.
     */
    protected open fun canRunUnderDebugger(sessionExecutable: SessionExecutable): Boolean =
        sessionExecutable.runsProjectOutput

    protected open suspend fun modifyDotNetExecutable(
        sessionExecutable: SessionExecutable,
        launchConfiguration: SessionProcessLaunchConfiguration,
        lifetime: Lifetime,
        project: Project
    ): Pair<DotNetExecutable, ProgramRunner.Callback?> {
        return sessionExecutable.executable to null
    }

    protected abstract fun getRunProfile(
        sessionId: String,
        projectPath: Path,
        dotnetExecutable: DotNetExecutable,
        dotnetRuntime: DotNetCoreRuntime,
        sessionProcessEventListener: ProcessListener,
        sessionProcessLifetime: Lifetime,
        aspireHostProjectPath: Path?
    ): RunProfile

    protected abstract fun getDebugProfile(
        sessionId: String,
        projectPath: Path,
        dotnetExecutable: DotNetExecutable,
        dotnetRuntime: DotNetCoreRuntime,
        browserSettings: StartBrowserSettings?,
        sessionProcessEventListener: ProcessListener,
        sessionProcessLifetime: Lifetime,
        aspireHostProjectPath: Path?
    ): RunProfile

    private suspend fun executeProfile(
        profile: RunProfile,
        isDebugSession: Boolean,
        callback: ProgramRunner.Callback?,
        sessionProcessEventListener: ProcessListener,
        project: Project
    ) {
        val environment =
            if (!isDebugSession) {
                ExecutionEnvironmentBuilder
                    .createOrNull(project, DefaultRunExecutor.getRunExecutorInstance(), profile)
                    ?.build()
            } else {
                ExecutionEnvironmentBuilder
                    .createOrNull(project, DefaultDebugExecutor.getDebugExecutorInstance(), profile)
                    ?.build()
            }
        if (environment == null) {
            LOG.warn("Unable to create ${if (isDebugSession) "debug" else "run"} execution environment")
            sessionProcessEventListener.processNotStarted()
            return
        }

        environment.assignNewExecutionId()
        environment.setProgramCallbacks(callback)

        withContext(Dispatchers.EDT) {
            environment.runner.execute(environment)
        }
    }

    @Suppress("JetBrainsInternalApiUsage")
    private fun ExecutionEnvironment.setProgramCallbacks(programRunnerCallback: ProgramRunner.Callback? = null) {
        callback = object : ProgramRunner.Callback {
            override fun processStarted(runContentDescriptor: RunContentDescriptor?) {
                runContentDescriptor?.apply {
                    isActivateToolWindowWhenAdded = false
                    isAutoFocusContent = false
                }

                programRunnerCallback?.processStarted(runContentDescriptor)
            }

            override fun processNotStarted(error: Throwable?) {
                programRunnerCallback?.processNotStarted(error)
            }
        }
    }
}
