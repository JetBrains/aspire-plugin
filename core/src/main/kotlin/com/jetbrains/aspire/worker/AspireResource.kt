@file:Suppress("UnstableApiUsage")

package com.jetbrains.aspire.worker

import com.intellij.diagnostic.rethrowControlFlowException
import com.intellij.openapi.Disposable
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.diagnostic.trace
import com.intellij.platform.util.coroutines.childScope
import com.jetbrains.aspire.resources.AspireResourceCommandExecutor
import com.jetbrains.aspire.resources.AspireResourceCommandRequest
import com.jetbrains.aspire.resources.AspireResourceCommandResponse
import com.jetbrains.aspire.resources.AspireResourceCommandResponseKind
import com.jetbrains.aspire.resources.AspireResourceLogWatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.jetbrains.annotations.ApiStatus

/**
 * Represents a single resource running within an Aspire AppHost.
 *
 * Key responsibilities:
 * - Tracking the resource's current state via [data] (type, status, properties, endpoints, etc.)
 * - Collecting resource console logs into a bounded in-memory buffer exposed as [logFlow]
 * - Executing resource commands (start, stop, restart) via the dashboard gRPC client
 *
 * The parent resource is referenced by name in [AspireResourceData.parentName]; the resource tree is built by consumers.
 *
 * The log starts with [AspireLogEvent.Started], followed by the log entries.
 * Log events are kept in a [MutableSharedFlow] with a fixed replay capacity, so a lazily created
 * UI consumer receives the most recent history immediately, then continues to receive live emissions.
 * Older entries are dropped once the replay capacity is exceeded to bound memory.
 *
 * Instances are created and managed exclusively by [AppHostResourceManager]. The [update] method
 * is internal and should only be called by the owning resource manager to apply state changes
 * received from the dashboard.
 *
 * @param id the unique identifier of this resource within the AppHost
 * @param initialData the initial state data for this resource
 *
 * @see AppHostResourceManager for resource lifecycle management
 * @see AspireAppHost for the parent AppHost
 */
@ApiStatus.Internal
class AspireResource(
    override val id: AspireResourceId,
    initialData: AspireResourceData,
    parentCs: CoroutineScope,
    private val resourceLogWatcher: AspireResourceLogWatcher,
    private val resourceCommandExecutor: AspireResourceCommandExecutor,
) : Disposable, AspireResourceModel {
    companion object {
        private val LOG = logger<AspireResource>()
        private const val LOG_REPLAY_CAPACITY = 500
    }

    private val cs = parentCs.childScope("Aspire Resource")

    val resourceName: String = id.resourceName

    private val _data = MutableStateFlow(initialData)
    override val data: StateFlow<AspireResourceData> = _data.asStateFlow()

    val displayName: String
        get() = _data.value.displayName


    private val _logFlow = MutableSharedFlow<AspireLogEvent>(
        replay = LOG_REPLAY_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val logFlow: SharedFlow<AspireLogEvent> = _logFlow.asSharedFlow()

    init {
        _logFlow.tryEmit(AspireLogEvent.Started)
        cs.launch {
            resourceLogWatcher.watchResourceConsoleLogs(resourceName)
                .catch { cause ->
                    rethrowControlFlowException(cause)
                    LOG.trace { "Console log stream for $resourceName ended: ${cause.message}" }
                }
                .collect { logEntries ->
                    for (entry in logEntries) {
                        LOG.trace { "Received log: $entry for the resource $resourceName" }
                        _logFlow.tryEmit(entry)
                    }
                }
        }
    }

    /**
     * Updates the resource state with new data from the dashboard.
     *
     * This method is internal and should only be called by [AppHostResourceManager]
     * when processing resource upsert events from the gRPC stream.
     */
    internal fun update(data: AspireResourceData) {
        _data.value = data
    }

    suspend fun executeCommand(commandName: String): AspireResourceCommandResponse {
        val request = AspireResourceCommandRequest(resourceName, _data.value.resourceType, commandName)
        val response = resourceCommandExecutor.executeResourceCommand(request)
        if (response.kind == AspireResourceCommandResponseKind.Failed) {
            LOG.warn("Command $commandName on $resourceName failed: ${response.message.orEmpty()}")
        }

        return response
    }

    override fun dispose() {
        LOG.trace { "Disposing AspireResource for $resourceName" }
        cs.cancel()
    }
}
