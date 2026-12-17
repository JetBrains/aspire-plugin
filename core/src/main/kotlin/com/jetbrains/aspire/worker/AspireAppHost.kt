@file:Suppress("UnstableApiUsage")

package com.jetbrains.aspire.worker

import com.intellij.openapi.Disposable
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.diagnostic.trace
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.platform.util.coroutines.childScope
import com.jetbrains.aspire.cli.AspireCliResourceClientFactory
import com.jetbrains.aspire.sessions.SessionManagerImpl
import com.jetbrains.aspire.dcp.AspireSessionServer
import com.jetbrains.aspire.dcp.AspireSessionServerEndpoint
import com.jetbrains.aspire.resources.AspireResourceClient
import com.jetbrains.aspire.grpc.GrpcResourceClientFactory
import com.jetbrains.aspire.grpc.resolveResourceServiceEndpointUrl
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.annotations.ApiStatus
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Domain object representing an Aspire AppHost project.
 *
 * This class does not start or stop the AppHost process directly, as this is handled
 * separately through run configurations. Instead, it subscribes to [AppHostListener] events
 * to track the AppHost lifecycle state ([appHostState]), including the environment of each launch,
 * exposes the process output of its runs as [logFlow],
 * and owns the resource client supplied to [AppHostResourceManager].
 *
 * @param appHostPath path to the main project file (.csproj or .cs) of the AppHost
 */
@ApiStatus.Internal
class AspireAppHost(
    override val id: AspireAppHostId,
    val name: String,
    override val appHostPath: Path,
    private val project: Project,
    parentCs: CoroutineScope
) : Disposable, AspireAppHostModel {
    companion object {
        private val LOG = logger<AspireAppHost>()
        private const val LOG_REPLAY_CAPACITY = 100
    }

    private val cs = parentCs.childScope("Aspire AppHost")

    private val sessionServerMutex = Mutex()
    private var sessionServer: AspireSessionServer? = null

    private val otlpProxyManager = AppHostOtlpProxyManager(cs)
    private val sessionManager = SessionManagerImpl(project, cs, appHostPath)
        .also { Disposer.register(this, it) }

    private val disposed = AtomicBoolean(false)

    private val runLogFlow = MutableStateFlow<SharedFlow<AspireLogEvent.Entry>?>(null)
    private val _logFlow = MutableSharedFlow<AspireLogEvent>(
        replay = LOG_REPLAY_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val logFlow: SharedFlow<AspireLogEvent> = _logFlow.asSharedFlow()

    private val mutableAppHostState = MutableStateFlow<AspireAppHostState>(AspireAppHostState.Inactive)
    val appHostState: StateFlow<AspireAppHostState> = mutableAppHostState.asStateFlow()

    private val resourceClient = MutableStateFlow<AspireResourceClient?>(null)
    private val resourceManager = AppHostResourceManager(project, cs, this, resourceClient)

    override val resources: StateFlow<List<AspireResource>>
        get() = resourceManager.resources

    @OptIn(ExperimentalCoroutinesApi::class)
    override val aspireDashboardUrl: StateFlow<String?> = resources
        .map { resources -> resources.firstOrNull { it.displayName == "aspire-dashboard" } }
        .flatMapLatest { resource ->
            resource?.data?.map { selectDashboardUrl(it.urls) } ?: flowOf(null)
        }
        .stateIn(cs, SharingStarted.Eagerly, null)

    @OptIn(ExperimentalCoroutinesApi::class)
    override val aspireOtlpUrl: StateFlow<String?> = resources
        .map { resources -> resources.firstOrNull { it.displayName == "aspire-dashboard" } }
        .flatMapLatest { resource ->
            resource?.data?.map { selectOtlpUrl(it.urls) } ?: flowOf(null)
        }
        .stateIn(cs, SharingStarted.Eagerly, null)

    override val data: StateFlow<AspireAppHostData> =
        combine(appHostState, aspireDashboardUrl) { state, dashboardUrl -> toData(state, dashboardUrl) }
            .stateIn(cs, SharingStarted.Eagerly, toData(appHostState.value, aspireDashboardUrl.value))

    init {
        project.messageBus.connect(cs)
            .subscribe(AppHostListener.TOPIC, AppHostLifecycleListener())
        otlpProxyManager.observeAppHostState(appHostState)
        launchResourceClientLifecycle()
        launchLogForwarding()
    }

    private fun launchResourceClientLifecycle() {
        cs.launch {
            appHostState.collectLatest { state ->
                if (state !is AspireAppHostState.Started) return@collectLatest

                val environment = state.environment
                val configuredEndpointUrl = environment.resourceServiceEndpointUrl
                val endpointUrl = configuredEndpointUrl?.let(::resolveResourceServiceEndpointUrl)
                if (endpointUrl == null && !configuredEndpointUrl.isNullOrBlank()) {
                    LOG.warn("Unable to connect to the resource service endpoint URL '$configuredEndpointUrl' of $appHostPath, using the Aspire CLI to observe resources")
                }
                val client: AspireResourceClient = if (endpointUrl == null) {
                    LOG.trace { "Initializing CLI resource client for $appHostPath" }
                    service<AspireCliResourceClientFactory>().create(project, id, appHostPath)
                } else {
                    LOG.trace { "Initializing gRPC dashboard client for $appHostPath" }
                    service<GrpcResourceClientFactory>().create(endpointUrl, environment.resourceServiceApiKey, id)
                }
                try {
                    resourceClient.value = client
                    awaitCancellation()
                } finally {
                    withContext(NonCancellable) {
                        resourceClient.value = null
                        try {
                            resourceManager.awaitResourceObservationStopped()
                        } finally {
                            client.shutdown()
                        }
                    }
                }
            }
        }
    }

    /**
     * Forwards the output of the current run to [logFlow], starting each run with [AspireLogEvent.Started].
     * The output of a stopped run is still forwarded until the next run starts.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun launchLogForwarding() {
        cs.launch {
            runLogFlow.filterNotNull().collectLatest { runLog ->
                _logFlow.resetReplayCache()
                _logFlow.emit(AspireLogEvent.Started)
                runLog.collect { _logFlow.emit(it) }
            }
        }
    }

    /**
     * Starts this host's embedded DCP session server (idempotent) and suspends until it is bound, so the
     * AppHost process — which connects immediately on launch — can be started only after this returns.
     * A second call while running returns the already-bound endpoint.
     */
    suspend fun startSessionServer(): AspireSessionServerEndpoint {
        sessionServerMutex.withLock {
            check(!disposed.get()) { "AspireAppHost is disposed" }

            sessionServer?.let { return checkNotNull(it.endpoint) }

            val server = AspireSessionServer(sessionManager, project)
            server.start()

            if (disposed.get()) {
                withContext(NonCancellable) { server.stop() }
                error("AspireAppHost is disposed")
            }

            sessionServer = server
            val endpoint = checkNotNull(server.endpoint)
            LOG.trace { "Started embedded DCP server for $appHostPath on port ${endpoint.port} (https=${endpoint.isHttps})" }
            return endpoint
        }
    }

    override fun dispose() {
        if (!disposed.compareAndSet(false, true)) return

        LOG.trace { "Disposing AspireAppHost for project: $appHostPath" }

        cs.launch(start = CoroutineStart.ATOMIC) {
            withContext(NonCancellable) {
                sessionServerMutex.withLock {
                    try {
                        sessionServer?.stop()
                    } finally {
                        sessionServer = null
                    }
                }
            }
        }

        cs.cancel()
    }

    private fun selectDashboardUrl(urls: List<ResourceUrl>): String? {
        val dashboardUrls = urls.filter { it.displayName.contains("dashboard", ignoreCase = true) }
        return dashboardUrls.firstOrNull { it.fullUrl.startsWith("https://", ignoreCase = true) }?.fullUrl
            ?: dashboardUrls.firstOrNull { it.fullUrl.startsWith("http://", ignoreCase = true) }?.fullUrl
    }

    private fun selectOtlpUrl(urls: List<ResourceUrl>): String? {
        return urls.firstOrNull { it.endpointName?.contains("otlp-grpc", ignoreCase = true) ?: false }?.fullUrl
    }

    private inner class AppHostLifecycleListener : AppHostListener {
        override fun appHostStarted(
            appHostId: AspireAppHostId,
            environment: AppHostEnvironment,
            logFlow: SharedFlow<AspireLogEvent.Entry>
        ) {
            if (id != appHostId) return

            LOG.trace { "Aspire AppHost $id was started" }
            runLogFlow.value = logFlow
            mutableAppHostState.value = AspireAppHostState.Started(environment)
        }

        override fun appHostStopped(appHostId: AspireAppHostId) {
            if (id != appHostId) return

            LOG.trace { "Aspire AppHost $id was stopped" }
            mutableAppHostState.value = AspireAppHostState.Stopped
        }
    }

    data class AppHostEnvironment(
        val resourceServiceEndpointUrl: String?,
        val resourceServiceApiKey: String?,
        val otlpEndpointUrl: String?
    ) {
        companion object {
            val EMPTY = AppHostEnvironment(null, null, null)
        }
    }

    sealed interface AspireAppHostState {
        data object Inactive : AspireAppHostState
        class Started(val environment: AppHostEnvironment) : AspireAppHostState
        data object Stopped : AspireAppHostState
    }
}
