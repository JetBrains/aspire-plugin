package com.jetbrains.aspire.rider.processLaunchers.wasmHost

import com.intellij.openapi.application.EDT
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.diagnostic.trace
import com.intellij.openapi.project.Project
import com.jetbrains.aspire.rider.generated.GetReferencedProjectsFromAppHostRequest
import com.jetbrains.aspire.rider.generated.aspirePluginModel
import com.jetbrains.rd.util.lifetime.Lifetime
import com.jetbrains.rd.util.lifetime.isAlive
import com.jetbrains.rider.debugger.wasm.BrowserHub
import com.jetbrains.rider.debugger.wasm.ConnectedChromiumBrowser
import com.jetbrains.rider.ijent.extensions.toNioPath
import com.jetbrains.rider.ijent.extensions.toRd
import com.jetbrains.rider.projectView.solution
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URI
import java.net.URISyntaxException
import java.nio.file.Path

/**
 * A debuggable browser that the debug session of a Blazor WebAssembly host started.
 *
 * @property appHostFile the AppHost that started the host session
 * @property hostProjectPath the project of the host
 * @property appUrl the URL that the browser opened
 * @property lifetime the lifetime of the host session
 */
internal data class WasmHostBrowser(
    val appHostFile: Path?,
    val hostProjectPath: Path,
    val appUrl: String?,
    val browserHub: BrowserHub,
    val connectedBrowser: ConnectedChromiumBrowser,
    val lifetime: Lifetime,
)

/**
 * Keeps the debuggable browsers of the running Blazor WebAssembly host sessions.
 *
 * A browser session of the AppHost can use the browser of a host session instead of a new browser.
 * The host session already debugs all the pages of its browser.
 */
@Service(Service.Level.PROJECT)
internal class WasmHostBrowserRegistry {
    companion object {
        private val LOG = logger<WasmHostBrowserRegistry>()

        fun getInstance(project: Project): WasmHostBrowserRegistry = project.service()
    }

    private val browsers = mutableListOf<WasmHostBrowser>()
    private val lock = Any()

    /**
     * Registers the [browser] until its lifetime terminates.
     */
    fun register(browser: WasmHostBrowser) {
        browser.lifetime.bracketIfAlive(
            { synchronized(lock) { browsers.add(browser) } },
            { synchronized(lock) { browsers.remove(browser) } }
        )
    }

    /**
     * Finds the browser of a host session that hosts the Blazor WebAssembly client.
     *
     * The function examines only the host sessions of the same AppHost.
     * A host matches if it is the client project or if it references the client project.
     * If more than one host matches, the function selects the host with the same URL origin.
     * If no host matches, the function selects a host with the same URL origin.
     *
     * @return the browser of the host session, or `null` if no host session matches
     */
    suspend fun findBrowser(appHostFile: Path, clientProjectPath: Path, appUrl: String, project: Project): WasmHostBrowser? {
        val candidates = synchronized(lock) {
            browsers.filter { it.appHostFile == appHostFile && it.lifetime.isAlive && it.connectedBrowser.lifetime.isAlive }
        }
        if (candidates.isEmpty()) return null

        val normalizedClientProjectPath = clientProjectPath.normalize()
        val referencingHosts = findHostsThatReferenceProject(
            candidates.map { it.hostProjectPath.normalize() }.distinct(),
            normalizedClientProjectPath,
            project
        )
        val hosts = candidates.filter {
            val hostProjectPath = it.hostProjectPath.normalize()
            hostProjectPath == normalizedClientProjectPath || hostProjectPath in referencingHosts
        }
        LOG.trace { "Found ${hosts.size} host session(s) of the client $clientProjectPath" }

        return if (hosts.isNotEmpty()) {
            hosts.firstOrNull { hasSameOrigin(it.appUrl, appUrl) } ?: hosts.first()
        } else {
            candidates.firstOrNull { hasSameOrigin(it.appUrl, appUrl) }
        }
    }

    private suspend fun findHostsThatReferenceProject(
        hostProjectPaths: List<Path>,
        projectPath: Path,
        project: Project
    ): Set<Path> = buildSet {
        for (hostProjectPath in hostProjectPaths) {
            val request = GetReferencedProjectsFromAppHostRequest(hostProjectPath.toRd(), listOf(projectPath.toRd()))
            val response = withContext(Dispatchers.EDT) {
                project.solution.aspirePluginModel.getReferencedProjectsFromAppHost.startSuspending(request)
            }
            val referencesProject = response?.referencedProjectFilePaths.orEmpty().any {
                it.toNioPath().normalize() == projectPath
            }
            if (referencesProject) {
                add(hostProjectPath)
            }
        }
    }

    private fun hasSameOrigin(firstUrl: String?, secondUrl: String): Boolean {
        val firstOrigin = firstUrl?.let(::getOrigin) ?: return false
        val secondOrigin = getOrigin(secondUrl) ?: return false
        return firstOrigin == secondOrigin
    }

    private fun getOrigin(url: String): Triple<String, String, Int>? {
        val uri = try {
            URI(url)
        } catch (_: URISyntaxException) {
            return null
        }
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase() ?: return null
        val port = when {
            uri.port != -1 -> uri.port
            scheme == "https" -> 443
            scheme == "http" -> 80
            else -> return null
        }
        return Triple(scheme, host, port)
    }
}
