package com.jetbrains.aspire.services

import com.intellij.openapi.components.serviceAsync
import com.intellij.openapi.project.Project
import com.intellij.util.application
import com.jetbrains.aspire.worker.AspireAppHostData
import com.jetbrains.aspire.worker.AspireAppHostId
import com.jetbrains.aspire.worker.AspireLogEvent
import com.jetbrains.aspire.worker.AspireResourceData
import com.jetbrains.aspire.worker.AspireResourceId
import kotlinx.coroutines.flow.Flow
import org.jetbrains.annotations.ApiStatus

/**
 * Provides the Aspire Services View with the state of the AppHosts and their resources.
 *
 * The frontend calls this API, and the backend implements it.
 * The API obeys the RPC rules: it has suspend functions, serializable results, and flows.
 * One difference is the [Project] parameter. An `@Rpc` interface uses a `ProjectId` in its place.
 * Until this change, the API is an application service, and the frontend calls it directly.
 */
@ApiStatus.Internal
interface AspireServicesApi {
    companion object {
        suspend fun getInstance(): AspireServicesApi = application.serviceAsync()
    }

    /**
     * Returns the AppHosts of the [project]. Each emission contains all AppHosts.
     */
    suspend fun getAppHosts(project: Project): Flow<List<AspireAppHostData>>

    /**
     * Returns the resources of the AppHost. Each emission contains all resources of the AppHost,
     * or no resources if the AppHost is missing.
     * The resource tree is built from [AspireResourceData.parentName]: a resource whose parent is not known yet
     * belongs to the top level until the parent arrives.
     */
    suspend fun getResources(project: Project, appHostId: AspireAppHostId): Flow<List<AspireResourceData>>

    /**
     * Returns the log of the AppHost. Each run of the AppHost starts with [AspireLogEvent.Started],
     * followed by the recent log entries of that run and then the new ones.
     */
    suspend fun getAppHostLogs(project: Project, appHostId: AspireAppHostId): Flow<AspireLogEvent>

    /**
     * Returns the log of the resource. Each resource with the [resourceId] starts with [AspireLogEvent.Started],
     * followed by the recent log entries of that resource and then the new ones.
     * The flow waits while the resource is missing and starts again when a new resource with the same id appears.
     */
    suspend fun getResourceLogs(project: Project, resourceId: AspireResourceId): Flow<AspireLogEvent>
}
