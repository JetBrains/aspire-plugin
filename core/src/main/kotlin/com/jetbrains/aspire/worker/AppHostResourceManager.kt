@file:Suppress("UnstableApiUsage")

package com.jetbrains.aspire.worker

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.EDT
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.diagnostic.trace
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.platform.util.coroutines.childScope
import com.jetbrains.aspire.resources.AspireResourceChange
import com.jetbrains.aspire.resources.AspireResourceClient
import com.jetbrains.aspire.resources.AspireResourceUpdate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jetbrains.annotations.ApiStatus
import java.nio.file.Path
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds

/**
 * Manages the resources of an Aspire AppHost.
 *
 * Handles creating, updating, and removing resources. Observes the client supplied by
 * [AspireAppHost] in its own coroutine scope, with retry logic for resource watching.
 * Replacing or removing the active client cancels resource watching and clears all resources.
 * The AppHost owns the client's lifecycle.
 *
 * Resources are published as a flat list in arrival order. Parent-child relationships are not resolved here:
 * each resource references its parent by name in [AspireResourceData.parentName], and consumers that need
 * a tree build it themselves.
 *
 * All resource mutation methods are called exclusively from the resource collection coroutine,
 * so they are inherently single-threaded and do not require additional synchronization.
 * Plain [LinkedHashMap] is used instead of [java.util.concurrent.ConcurrentHashMap].
 * State read from other threads ([resources], [projectResources]) is published as immutable snapshots.
 */
@ApiStatus.Internal
class AppHostResourceManager(
    private val project: Project,
    parentCs: CoroutineScope,
    private val parentDisposable: Disposable,
    private val resourceClient: StateFlow<AspireResourceClient?>,
    private val uiDispatcher: CoroutineContext = Dispatchers.EDT,
) {
    companion object {
        private val LOG = logger<AppHostResourceManager>()
    }

    private val cs = parentCs.childScope("Aspire Resources")
    private val resourceObservationMutex = Mutex()

    private val resourcesByName = LinkedHashMap<String, AspireResource>()

    private val _resources = MutableStateFlow<List<AspireResource>>(emptyList())
    val resources: StateFlow<List<AspireResource>> = _resources.asStateFlow()

    private val _projectResources = MutableStateFlow<Map<Path, List<AspireResource>>>(emptyMap())
    val projectResources: StateFlow<Map<Path, List<AspireResource>>> = _projectResources.asStateFlow()

    init {
        cs.launch {
            resourceClient.collectLatest { client ->
                if (client == null) return@collectLatest

                resourceObservationMutex.withLock {
                    if (resourceClient.value !== client) return@withLock

                    coroutineScope {
                        val resourceCs = this
                        try {
                            client.watchResources()
                                .retryWhen { cause, attempt ->
                                    if (cause is CancellationException) {
                                        false
                                    } else {
                                        val retryDelay = (500L * (1 shl attempt.coerceAtMost(6).toInt())).coerceAtMost(30_000L)
                                        LOG.trace { "Resource service connection failed, retrying in ${retryDelay}ms (attempt ${attempt + 1}): ${cause.message}" }
                                        delay(retryDelay.milliseconds)
                                        true
                                    }
                                }
                                .collect { update ->
                                    when (update) {
                                        is AspireResourceUpdate.InitialData -> handleInitialData(update.resources, client, resourceCs)
                                        is AspireResourceUpdate.Changes -> handleChanges(update.changes, client, resourceCs)
                                    }
                                }
                        } finally {
                            withContext(NonCancellable) {
                                clearAllResources()
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Waits for resource watching, console log subscriptions, and resource cleanup to finish.
     * The owner must remove the client from [resourceClient] before awaiting its release.
     */
    suspend fun awaitResourceObservationStopped() {
        check(resourceClient.value == null) { "Remove the resource client before awaiting observation shutdown" }
        resourceObservationMutex.withLock { }
    }

    private suspend fun handleInitialData(
        data: List<AspireResourceData>,
        client: AspireResourceClient,
        resourceCs: CoroutineScope,
    ) {
        clearAllResources()

        for (resource in data) {
            upsertResource(resource, client, resourceCs)
        }
    }

    private suspend fun handleChanges(
        changes: List<AspireResourceChange>,
        client: AspireResourceClient,
        resourceCs: CoroutineScope,
    ) {
        for (change in changes) {
            when (change) {
                is AspireResourceChange.Upsert -> upsertResource(change.data, client, resourceCs)
                is AspireResourceChange.Delete -> deleteResource(change.resourceName)
            }
        }
    }

    private suspend fun upsertResource(data: AspireResourceData, client: AspireResourceClient, resourceCs: CoroutineScope) {
        val existing = resourcesByName[data.name]

        if (existing == null) {
            val resource = AspireResource(
                data.id,
                data,
                resourceCs,
                resourceLogWatcher = client,
                resourceCommandExecutor = client,
            )
            createResource(resource)
        } else {
            updateResource(existing, data)
        }
    }

    private suspend fun deleteResource(resourceName: String) {
        val resourceToRemove = resourcesByName[resourceName] ?: return
        removeResource(resourceToRemove)
    }

    private suspend fun createResource(resource: AspireResource) {
        if (resourcesByName.containsKey(resource.resourceName)) return

        Disposer.register(parentDisposable, resource)

        resourcesByName[resource.resourceName] = resource
        publishResources()
        addProjectResource(resource, resource.data.value.projectFilePath())

        withContext(uiDispatcher) {
            project.messageBus.syncPublisher(ResourceListener.TOPIC).resourceCreated(resource)
        }
    }

    private suspend fun updateResource(resource: AspireResource, data: AspireResourceData) {
        val oldProjectFilePath = resource.data.value.projectFilePath()
        resource.update(data)
        val newProjectFilePath = data.projectFilePath()
        if (oldProjectFilePath != newProjectFilePath) {
            removeProjectResource(resource, oldProjectFilePath)
            addProjectResource(resource, newProjectFilePath)
        }

        withContext(uiDispatcher) {
            project.messageBus.syncPublisher(ResourceListener.TOPIC).resourceUpdated(resource)
        }
    }

    private suspend fun removeResource(resource: AspireResource) {
        if (resourcesByName.remove(resource.resourceName) == null) return

        publishResources()
        removeProjectResource(resource, resource.data.value.projectFilePath())

        withContext(uiDispatcher) {
            project.messageBus.syncPublisher(ResourceListener.TOPIC).resourceDeleted(resource)
        }

        Disposer.dispose(resource)
    }

    private fun publishResources() {
        _resources.value = resourcesByName.values.toList()
    }

    private fun addProjectResource(resource: AspireResource, projectFilePath: Path?) {
        if (projectFilePath == null) return

        val current = _projectResources.value
        val resourcesWithPath = current[projectFilePath].orEmpty()
        if (resource in resourcesWithPath) return

        _projectResources.value = buildMap {
            putAll(current)
            put(projectFilePath, resourcesWithPath + resource)
        }
    }

    private fun removeProjectResource(resource: AspireResource, projectFilePath: Path?) {
        if (projectFilePath == null) return

        val current = _projectResources.value
        val resourcesWithPath = current[projectFilePath] ?: return
        val remainingResources = resourcesWithPath - resource

        _projectResources.value = buildMap {
            putAll(current)
            if (remainingResources.isEmpty()) remove(projectFilePath)
            else put(projectFilePath, remainingResources)
        }
    }

    private suspend fun clearAllResources() {
        for (resource in resourcesByName.values.toList()) {
            removeResource(resource)
        }
    }
}
