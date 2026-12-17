package com.jetbrains.aspire.rider.processLaunchers.wasmHost

import com.intellij.execution.CantRunException
import com.intellij.execution.executors.DefaultDebugExecutor
import com.intellij.execution.runners.ExecutionEnvironmentBuilder
import com.intellij.execution.runners.ProgramRunner
import com.intellij.ide.browsers.StartBrowserSettings
import com.intellij.ide.browsers.WebBrowser
import com.intellij.notification.Notification
import com.intellij.notification.NotificationType
import com.intellij.openapi.application.EDT
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import com.jetbrains.rd.util.lifetime.Lifetime
import com.jetbrains.rd.util.lifetime.LifetimeDefinition
import com.jetbrains.aspire.AspireService
import com.jetbrains.aspire.rider.AspireRiderBundle
import com.jetbrains.rider.debugger.RiderDebugRunner
import com.jetbrains.rider.debugger.editAndContinue.web.BrowserRefreshAgentHost
import com.jetbrains.rider.debugger.wasm.BrowserHub
import com.jetbrains.rider.debugger.wasm.ConnectedChromiumBrowser
import com.jetbrains.rider.debugger.wasm.browser.ChromiumDebuggableBrowser
import com.jetbrains.rider.debugger.wasm.client.WasmAppEnvironmentInfo
import com.jetbrains.rider.debugger.wasm.client.WasmClientRunProfile
import com.jetbrains.rider.debugger.wasm.util.BlazorWasmBrowserUtil
import com.jetbrains.rider.debugger.wasm.util.BlazorWasmCliOptionsProvider
import com.jetbrains.rider.ijent.extensions.toNioPathOrNull
import com.jetbrains.rider.model.Key
import com.jetbrains.rider.model.runnableProjectsModel
import com.jetbrains.rider.projectView.solution
import com.jetbrains.rider.run.configurations.RunnableProjectKinds
import com.jetbrains.rider.run.configurations.project.getCustomPathsAttribute
import com.jetbrains.rider.run.environment.MSBuildEvaluator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.net.URI
import kotlin.collections.orEmpty
import kotlin.collections.singleOrNull
import kotlin.io.path.pathString

private val LOG = Logger.getInstance("#com.jetbrains.aspire.sessionHost.projectLaunchers.WasmHostUtils")

internal suspend fun startBrowserAndAttach(
    browserHub: BrowserHub,
    browserHubLifetimeDef: LifetimeDefinition,
    browserStartSettings: StartBrowserSettings?,
    lifetime: Lifetime,
    project: Project
): ConnectedChromiumBrowser? {
    val appUrl = browserStartSettings?.url
    if (appUrl == null) {
        LOG.warn("Unable to find the application URL to open in the browser")
        return null
    }

    return startBrowserAndAttach(browserHub, browserHubLifetimeDef, browserStartSettings.browser, appUrl, lifetime, project)
}

/**
 * Starts a debuggable Chromium browser with the [appUrl] and attaches the [browserHub] to it.
 * When the [lifetime] terminates, the function closes the browser and terminates the [browserHubLifetimeDef].
 *
 * @param webBrowser the browser to start, or `null` to use the default browser
 * @return the connected browser, or `null` if the browser cannot start
 */
internal suspend fun startBrowserAndAttach(
    browserHub: BrowserHub,
    browserHubLifetimeDef: LifetimeDefinition,
    webBrowser: WebBrowser?,
    appUrl: String,
    lifetime: Lifetime,
    project: Project
): ConnectedChromiumBrowser? {
    val browserInfo = startBrowser(webBrowser, appUrl, project)
    if (browserInfo == null) {
        LOG.warn("Unable to obtain browser info")
        return null
    }

    val connectedBrowser = browserHub.attachToChrome(browserInfo)
    lifetime.onTermination {
        AspireService.getInstance(project).scope.launch(Dispatchers.EDT) {
            connectedBrowser.closeBrowser()
            browserHubLifetimeDef.terminate()
        }
    }

    return connectedBrowser
}

private suspend fun startBrowser(
    selectedBrowser: WebBrowser?,
    appUrl: String,
    project: Project
): ChromiumDebuggableBrowser? {
    try {
        val webBrowser = BlazorWasmCliOptionsProvider.resolveBrowser(selectedBrowser)
        BlazorWasmBrowserUtil.checkBrowserSupported(webBrowser)

        return ChromiumDebuggableBrowser.launch(webBrowser, URI.create(appUrl), project)
    } catch (e: CantRunException) {
        Notification(
            "Aspire",
            AspireRiderBundle.message("notification.unable.to.launch.browser"),
            e.message ?: "",
            NotificationType.WARNING
        )
            .notify(project)
        return null
    }
}

/**
 * Starts a debug session of the Blazor WebAssembly client for each runtime in each page of the [connectedBrowser].
 *
 * @param projectFilePath the path to the project that produces the client output assembly
 * @param browserRefreshHost the host for hot reload in the browser, or `null` if hot reload is not available
 */
internal suspend fun executeClient(
    projectFilePath: String,
    appUrl: String?,
    browserHub: BrowserHub,
    browserRefreshHost: BrowserRefreshAgentHost?,
    connectedBrowser: ConnectedChromiumBrowser,
    lifetime: Lifetime,
    project: Project
) {
    val outputAssemblyPath = extractProjectOutputAssemblyPath(projectFilePath, project)
    if (appUrl == null || outputAssemblyPath == null) {
        LOG.warn("Unable to create wasp app environment info")
        return
    }
    val appEnvInfo = WasmAppEnvironmentInfo(
        appUrl,
        outputAssemblyPath,
        getClientOutputAssemblyPaths(project, projectFilePath), //TODO this parameter does not exist in 2027.1 builds
        projectFilePath)

    connectedBrowser.availablePages.view(lifetime) { pageLifetime, _, page ->
        lifetime.coroutineScope.launch(Dispatchers.EDT) {
            val connectedPage = connectedBrowser.attachToPage(page.pageId)
            connectedPage.availableMonoRuntimes.view(pageLifetime) { runtimeLifetime, _, runtime ->
                runtimeLifetime.coroutineScope.launch(Dispatchers.EDT) {
                    val port = browserHub.startWorkerServer()
                    val clientProfile = WasmClientRunProfile(
                        page.title,
                        connectedBrowser.browserInfo.webBrowser,
                        connectedBrowser,
                        port,
                        page.pageId,
                        runtime,
                        appEnvInfo,
                        runtimeLifetime,
                        browserRefreshHost,
                        false
                    )

                    val environment = ExecutionEnvironmentBuilder.create(
                        project,
                        DefaultDebugExecutor.getDebugExecutorInstance(),
                        clientProfile
                    ).build()
                    environment.assignNewExecutionId()
                    val clientRunner =
                        ProgramRunner.getRunner(DefaultDebugExecutor.EXECUTOR_ID, clientProfile) as? RiderDebugRunner
                    clientRunner?.execute(environment)
                }
            }
        }
    }
}

private suspend fun extractProjectOutputAssemblyPath(
    projectFilePath: String,
    project: Project
): String? {
    val outputAssemblyProperty = "TargetPath"
    val request = MSBuildEvaluator.PropertyRequest(projectFilePath, null, listOf(outputAssemblyProperty))
    val msBuildEvaluator = MSBuildEvaluator.getInstance(project)
    val properties = msBuildEvaluator.evaluatePropertiesSuspending(request)
    return properties[outputAssemblyProperty]
}

/**
 * Returns the output assembly paths for the given project.
 * A copy of the com.jetbrains.rider.debugger.wasm.host.WasmHostDebugProfileState#getClientOutputAssemblyPaths.
 * Should be removed in 2027.1 alongside with its usage.
 */
private fun getClientOutputAssemblyPaths(project: Project, projectFilePath: String): List<String> =
    project.solution.runnableProjectsModel.projects.valueOrNull.orEmpty()
        .singleOrNull { it.projectFilePath == projectFilePath && it.kind == RunnableProjectKinds.LaunchSettings }
        ?.getCustomPathsAttribute(Key.BlazorWasmOutputAssemblies)
        ?.mapNotNull { it.toNioPathOrNull()?.pathString }
        .orEmpty()