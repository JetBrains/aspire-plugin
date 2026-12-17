package com.jetbrains.aspire.rider.processLaunchers.wasmHost

import com.intellij.execution.process.ProcessListener
import com.intellij.ide.browsers.StartBrowserSettings
import com.intellij.openapi.components.serviceAsync
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.diagnostic.trace
import com.intellij.openapi.project.Project
import com.intellij.platform.backend.workspace.WorkspaceModel
import com.jetbrains.aspire.rider.processLaunchers.DotNetProjectSessionExecutableFactory
import com.jetbrains.aspire.rider.processLaunchers.DotNetSessionWithHotReloadProcessLauncher
import com.jetbrains.aspire.rider.processLaunchers.SessionExecutable
import com.jetbrains.aspire.rider.processLaunchers.SessionProcessLaunchConfiguration
import com.jetbrains.aspire.rider.run.AspireRiderRunConfiguration
import com.jetbrains.aspire.rider.util.findRunnableProjectByPath
import com.jetbrains.aspire.rider.util.getProjectType
import com.jetbrains.rd.util.lifetime.Lifetime
import com.jetbrains.rider.model.RdProjectType
import com.jetbrains.rider.model.RunnableProjectKind
import com.jetbrains.rider.nuget.PackageVersionResolution
import com.jetbrains.rider.nuget.RiderNuGetInstalledPackageCheckerHost
import com.jetbrains.rider.projectView.workspace.getProjectModelEntities
import com.jetbrains.rider.run.aspire.WasmHostHotReloadConfigurationExtension
import com.jetbrains.rider.run.configurations.RunnableProjectKinds
import com.jetbrains.rider.runtime.DotNetExecutable
import com.jetbrains.rider.runtime.dotNetCore.DotNetCoreRuntime
import java.nio.file.Path
import kotlin.io.path.absolutePathString

/**
 * Launches a Blazor WASM host project from an Aspire session request.
 */
internal class WasmHostProjectSessionProcessLauncher : DotNetSessionWithHotReloadProcessLauncher() {
    companion object {
        private const val SERVER_NUGET = "Microsoft.AspNetCore.Components.WebAssembly.Server"

        private val LOG = logger<WasmHostProjectSessionProcessLauncher>()
    }

    override val priority = 3

    override val supportsExternalBuild = true

    @Suppress("JetBrainsInternalApiUsage")
    override val hotReloadExtension = WasmHostHotReloadConfigurationExtension()
    override val supportedRunnableProjectKinds: List<RunnableProjectKind> = listOf(RunnableProjectKinds.DotNetCore)

    override suspend fun isApplicable(projectPath: Path, project: Project): Boolean {
        val runnableProject = findRunnableProjectByPath(projectPath, project)
        if (runnableProject == null) {
            LOG.trace { "Can't find runnable project with path: $projectPath. Skip launcher" }
            return false
        }

        return isBlazorWasmProject(projectPath, project) || hostsBlazorWasmClient(projectPath, project)
    }

    /**
     * Checks whether the project is a standalone Blazor WebAssembly app.
     *
     * Rider sets the [RdProjectType.BlazorWasm] type for a project that uses the `Microsoft.NET.Sdk.BlazorWebAssembly` SDK.
     * The SDK is the same in all .NET versions.
     * The development server package is not the same: .NET 10 and earlier use `WebAssembly.DevServer`, and .NET 11 uses `Components.Gateway`.
     */
    private suspend fun isBlazorWasmProject(projectPath: Path, project: Project): Boolean {
        val projectEntities = project.serviceAsync<WorkspaceModel>().getProjectModelEntities(projectPath, project)
        return projectEntities.any { it.getProjectType() == RdProjectType.BlazorWasm }
    }

    /**
     * Checks whether the project is the server of a Blazor Web App that hosts a WebAssembly client.
     *
     * The server needs the [SERVER_NUGET] package for the WebAssembly render mode.
     */
    private suspend fun hostsBlazorWasmClient(projectPath: Path, project: Project): Boolean {
        val nugetChecker = RiderNuGetInstalledPackageCheckerHost.getInstance(project)
        return nugetChecker.isPackageInstalled(PackageVersionResolution.EXACT, projectPath.absolutePathString(), SERVER_NUGET)
    }

    override fun getRunProfile(
        sessionId: String,
        projectPath: Path,
        dotnetExecutable: DotNetExecutable,
        dotnetRuntime: DotNetCoreRuntime,
        sessionProcessEventListener: ProcessListener,
        sessionProcessLifetime: Lifetime,
        aspireHostProjectPath: Path?
    ) = WasmHostProjectSessionRunProfile(
        sessionId,
        projectPath,
        dotnetExecutable,
        dotnetRuntime,
        sessionProcessEventListener,
        sessionProcessLifetime,
        aspireHostProjectPath
    )

    override fun getDebugProfile(
        sessionId: String,
        projectPath: Path,
        dotnetExecutable: DotNetExecutable,
        dotnetRuntime: DotNetCoreRuntime,
        browserSettings: StartBrowserSettings?,
        sessionProcessEventListener: ProcessListener,
        sessionProcessLifetime: Lifetime,
        aspireHostProjectPath: Path?
    ) = WasmHostProjectSessionDebugProfile(
        sessionId,
        projectPath,
        dotnetExecutable,
        dotnetRuntime,
        browserSettings,
        sessionProcessEventListener,
        sessionProcessLifetime,
        aspireHostProjectPath
    )

    // A debug session debugs the WebAssembly client in the browser, so it is started even if the process
    // doesn't run the project output (e.g., a dev server of a standalone Blazor WebAssembly app)
    override fun canRunUnderDebugger(sessionExecutable: SessionExecutable) = true

    override suspend fun getDotNetExecutable(
        launchConfiguration: SessionProcessLaunchConfiguration,
        isDebugSession: Boolean,
        aspireRunConfiguration: AspireRiderRunConfiguration?,
        project: Project,
        sessionProcessLifetime: Lifetime
    ): SessionExecutable? {
        val factory = DotNetProjectSessionExecutableFactory.getInstance(project)
        val executable = factory.createExecutable(
            launchConfiguration,
            aspireRunConfiguration,
            // The debug profile launches its own debuggable browser
            !isDebugSession,
            supportedRunnableProjectKinds
        )
        if (executable == null) {
            LOG.warn("Unable to create executable for project: ${launchConfiguration.projectPath}")
        }

        return executable
    }
}