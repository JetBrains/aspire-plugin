package com.jetbrains.aspire.rider.processLaunchers.wasmBrowser

import com.intellij.execution.process.ProcessEvent
import com.intellij.execution.process.ProcessListener
import com.intellij.ide.browsers.BrowserFamily
import com.intellij.ide.browsers.WebBrowser
import com.intellij.ide.browsers.WebBrowserManager
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.diagnostic.trace
import com.intellij.openapi.project.Project
import com.intellij.openapi.rd.createNestedDisposable
import com.intellij.util.application
import com.jetbrains.aspire.AspireService
import com.jetbrains.aspire.rider.processLaunchers.wasmHost.WasmHostBrowser
import com.jetbrains.aspire.rider.processLaunchers.wasmHost.WasmHostBrowserRegistry
import com.jetbrains.aspire.rider.processLaunchers.wasmHost.executeClient
import com.jetbrains.aspire.rider.processLaunchers.wasmHost.startBrowserAndAttach
import com.jetbrains.aspire.sessions.BrowserSessionLaunchConfiguration
import com.jetbrains.aspire.sessions.MessageLevel
import com.jetbrains.aspire.sessions.SessionLogReceived
import com.jetbrains.aspire.sessions.SessionMessageReceived
import com.jetbrains.aspire.sessions.SessionProcessStarted
import com.jetbrains.aspire.sessions.SessionProcessTerminated
import com.jetbrains.aspire.sessions.StartSessionRequest
import com.jetbrains.rd.util.lifetime.intersect
import com.jetbrains.rd.util.lifetime.isAlive
import com.jetbrains.rd.util.lifetime.isNotAlive
import com.jetbrains.rider.debugger.wasm.BrowserHub
import com.jetbrains.rider.debugger.wasm.BrowserHubManager
import com.jetbrains.rider.debugger.wasm.ConnectedChromiumBrowser
import com.jetbrains.rider.run.pid
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.cancellation.CancellationException
import kotlin.io.path.absolutePathString

/**
 * Debugs the Blazor WebAssembly client of an Aspire browser session.
 *
 * If a debug session of the Blazor WebAssembly host already debugs the client in a browser,
 * the session uses that browser and does not start a new one.
 * Otherwise, the session starts a debuggable browser and attaches the debugger to the client in it.
 *
 * The session always debugs the client, because the AppHost sends a browser session only for a debug command.
 * The session terminates when the browser closes all its pages, when the host session terminates,
 * or when the AppHost stops the session.
 */
internal class WasmBrowserSession(
    private val request: StartSessionRequest,
    private val launchConfiguration: BrowserSessionLaunchConfiguration,
    private val project: Project,
) {
    companion object {
        private val LOG = logger<WasmBrowserSession>()

        private const val SUCCESSFUL_EXIT_CODE = 0
        private const val UNSUCCESSFUL_EXIT_CODE = -1

        private const val EDGE_BROWSER_NAME = "msedge"
        private const val EDGE_BROWSER_ALIAS = "edge"
        private const val CHROME_BROWSER_NAME = "chrome"
    }

    private val sessionId = request.sessionId
    private val sessionLifetimeDefinition = request.sessionLifetime
    private val sessionLifetime = sessionLifetimeDefinition.lifetime

    private val exitCode = AtomicInteger(SUCCESSFUL_EXIT_CODE)
    private val isTerminationSent = AtomicBoolean(false)

    /**
     * Starts the session. Call the function on the EDT.
     */
    suspend fun start() {
        if (sessionLifetime.isNotAlive) {
            LOG.warn("Unable to start browser session $sessionId because its lifetime is not alive")
            return
        }

        sessionLifetime.onTermination { sendTermination() }

        LOG.trace {
            "Browser session $sessionId: client project ${launchConfiguration.projectPath}, URL ${launchConfiguration.url}, browser ${launchConfiguration.browser}"
        }

        try {
            val hostBrowser = WasmHostBrowserRegistry.getInstance(project).findBrowser(
                request.appHostFile,
                launchConfiguration.projectPath,
                launchConfiguration.url,
                project
            )
            if (hostBrowser != null) {
                useHostBrowser(hostBrowser)
            } else {
                startBrowser()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LOG.warn("Unable to start browser session $sessionId", e)
            failSession(e.message ?: "Unable to start a browser to debug ${launchConfiguration.projectPath}")
        }
    }

    private fun useHostBrowser(hostBrowser: WasmHostBrowser) {
        LOG.info("Browser session $sessionId uses the browser of the host ${hostBrowser.hostProjectPath}")

        val message = "The browser of the '${hostBrowser.hostProjectPath.fileName}' debug session already debugs the client.\n"
        request.sessionEvents.trySend(SessionLogReceived(sessionId, false, message))

        val pid = hostBrowser.connectedBrowser.browserInfo.handler.pid()
            ?: hostBrowser.browserHub.processHandler.pid()
        if (pid == null) {
            failSession("Unable to determine the process id of the browser")
            return
        }
        request.sessionEvents.trySend(SessionProcessStarted(sessionId, pid))

        sessionLifetime.intersect(hostBrowser.lifetime).onTermination {
            LOG.trace { "Host session of the browser session $sessionId terminated" }
            terminateSession()
        }
        terminateWhenBrowserCloses(hostBrowser.connectedBrowser)
    }

    private suspend fun startBrowser() {
        LOG.info("Browser session $sessionId starts a browser for ${launchConfiguration.url}")

        val environment = launchConfiguration.envs.orEmpty().toMap()
        val browserHubLifetimeDefinition = AspireService.getInstance(project).lifetime.createNested()
        val browserHub = BrowserHubManager.getInstance(project).start(environment, browserHubLifetimeDefinition)

        val connectedBrowser = try {
            startBrowserAndAttach(
                browserHub,
                browserHubLifetimeDefinition,
                findWebBrowser(launchConfiguration.browser),
                launchConfiguration.url,
                sessionLifetime,
                project
            )
        } catch (e: Throwable) {
            browserHubLifetimeDefinition.terminate()
            throw e
        }
        if (connectedBrowser == null) {
            browserHubLifetimeDefinition.terminate()
            failSession("Unable to start a browser to debug ${launchConfiguration.projectPath}")
            return
        }

        executeClient(
            launchConfiguration.projectPath.absolutePathString(),
            launchConfiguration.url,
            browserHub,
            null,
            connectedBrowser,
            sessionLifetime,
            project
        )

        val pid = connectedBrowser.browserInfo.handler.pid() ?: browserHub.processHandler.pid()
        if (pid == null) {
            failSession("Unable to determine the process id of the browser")
            return
        }
        request.sessionEvents.trySend(SessionProcessStarted(sessionId, pid))

        terminateWhenBrowserHubTerminates(browserHub)
        terminateWhenBrowserCloses(connectedBrowser)
    }

    /**
     * Finds the browser that the AppHost requests.
     *
     * The session always uses the browser from the AppHost and ignores the browser of the run configuration.
     *
     * @return the browser, or `null` to use the browser from the IDE settings if the IDE does not know the requested browser
     */
    private fun findWebBrowser(browserName: String?): WebBrowser? {
        val chromiumBrowsers = WebBrowserManager.getInstance().getBrowsers({ it.family == BrowserFamily.CHROME }, true)
        val browser = when (browserName?.lowercase()) {
            EDGE_BROWSER_NAME, EDGE_BROWSER_ALIAS -> chromiumBrowsers.firstOrNull { WebBrowserManager.isEdge(it) }
            CHROME_BROWSER_NAME -> chromiumBrowsers.firstOrNull { it.name.contains(CHROME_BROWSER_NAME, ignoreCase = true) }
                ?: chromiumBrowsers.firstOrNull {
                    !WebBrowserManager.isEdge(it) && !WebBrowserManager.isOpera(it) && !WebBrowserManager.isYandexBrowser(it)
                }

            else -> null
        }
        if (browser == null) {
            LOG.info("Unable to find the browser '$browserName'. The browser from the IDE settings is used")
        }

        return browser
    }

    /**
     * Terminates the session when the browser closes all its pages.
     * The browser has no pages before it opens the first page, so the function waits for the first page.
     */
    private fun terminateWhenBrowserCloses(connectedBrowser: ConnectedChromiumBrowser) {
        val availablePages = connectedBrowser.availablePages
        var hasOpenedPages = false
        availablePages.advise(sessionLifetime) {
            if (availablePages.isNotEmpty()) {
                hasOpenedPages = true
            } else if (hasOpenedPages) {
                LOG.trace { "Browser of the session $sessionId closed all its pages" }
                terminateSession()
            }
        }

        sessionLifetime.intersect(connectedBrowser.lifetime).onTermination {
            LOG.trace { "Browser of the session $sessionId was closed" }
            terminateSession()
        }
    }

    private fun terminateWhenBrowserHubTerminates(browserHub: BrowserHub) {
        val listener = object : ProcessListener {
            override fun processTerminated(event: ProcessEvent) {
                LOG.trace { "Browser hub of the session $sessionId terminated" }
                terminateSession()
            }
        }
        browserHub.processHandler.addProcessListener(listener, sessionLifetime.createNestedDisposable())
        if (browserHub.processHandler.isProcessTerminated) {
            terminateSession()
        }
    }

    private fun failSession(message: String) {
        request.sessionEvents.trySend(SessionMessageReceived(sessionId, MessageLevel.Error, message, null))
        exitCode.set(UNSUCCESSFUL_EXIT_CODE)
        terminateSession()
    }

    private fun terminateSession() {
        if (sessionLifetimeDefinition.isAlive) {
            application.invokeLater {
                LOG.trace { "Terminating browser session $sessionId lifetime" }
                sessionLifetimeDefinition.terminate()
            }
        }
    }

    private fun sendTermination() {
        if (!isTerminationSent.compareAndSet(false, true)) return

        LOG.info("Browser session $sessionId terminated")
        val result = request.sessionEvents.trySend(SessionProcessTerminated(sessionId, exitCode.get()))
        if (!result.isSuccess) {
            LOG.warn("Unable to send an event for browser session $sessionId termination")
        }
    }
}
