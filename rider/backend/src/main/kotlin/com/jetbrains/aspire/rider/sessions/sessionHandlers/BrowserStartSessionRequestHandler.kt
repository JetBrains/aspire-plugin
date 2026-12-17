package com.jetbrains.aspire.rider.sessions.sessionHandlers

import com.intellij.openapi.application.EDT
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.diagnostic.trace
import com.intellij.openapi.project.Project
import com.jetbrains.aspire.extensions.StartSessionRequestHandler
import com.jetbrains.aspire.rider.processLaunchers.wasmBrowser.WasmBrowserSession
import com.jetbrains.aspire.sessions.BrowserSessionLaunchConfiguration
import com.jetbrains.aspire.sessions.StartSessionRequest
import com.jetbrains.rd.util.threading.coroutines.launch
import kotlinx.coroutines.Dispatchers

/**
 * Handles Aspire session requests with the `browser` launch configuration.
 *
 * The AppHost sends these requests for the "Debug in Browser" command of a Blazor WebAssembly app.
 * The handler debugs the client of the app in a browser with a [WasmBrowserSession].
 * The session server rejects browser requests for other apps, for example JavaScript apps.
 */
internal class BrowserStartSessionRequestHandler : StartSessionRequestHandler {
    companion object {
        private val LOG = logger<BrowserStartSessionRequestHandler>()
    }

    override val sessionType: String = "browser"

    override fun isApplicable(request: StartSessionRequest) =
        request.launchConfiguration is BrowserSessionLaunchConfiguration

    override suspend fun handleRequests(requests: List<StartSessionRequest>, project: Project) {
        LOG.trace { "Received ${requests.size} browser session request(s)" }

        for (request in requests) {
            val launchConfiguration = request.launchConfiguration as? BrowserSessionLaunchConfiguration ?: continue

            LOG.info("Creating browser session ${request.sessionId}")
            val session = WasmBrowserSession(request, launchConfiguration, project)
            request.sessionLifetime.lifetime.launch(Dispatchers.EDT) {
                session.start()
            }
        }
    }
}
