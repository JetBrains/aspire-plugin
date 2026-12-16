package com.jetbrains.aspire.services

import com.intellij.openapi.project.Project
import com.jetbrains.aspire.worker.AspireAppHostData
import com.jetbrains.aspire.worker.AspireAppHostId
import com.jetbrains.aspire.worker.AspireAppHostModel
import com.jetbrains.aspire.worker.AspireLogEvent
import com.jetbrains.aspire.worker.AspireResourceData
import com.jetbrains.aspire.worker.AspireResourceId
import com.jetbrains.aspire.worker.AspireWorker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

internal class AspireServicesApiImpl : AspireServicesApi {
    override suspend fun getAppHosts(project: Project): Flow<List<AspireAppHostData>> =
        flows(project).appHosts()

    override suspend fun getResources(project: Project, appHostId: AspireAppHostId): Flow<List<AspireResourceData>> =
        flows(project).resources(appHostId)

    override suspend fun getAppHostLogs(project: Project, appHostId: AspireAppHostId): Flow<AspireLogEvent> =
        flows(project).appHostLogs(appHostId)

    override suspend fun getResourceLogs(project: Project, resourceId: AspireResourceId): Flow<AspireLogEvent> =
        flows(project).resourceLogs(resourceId)

    private fun flows(project: Project): AspireServicesFlows =
        AspireServicesFlows(appHosts(project))

    /**
     * Returns the AppHosts of the [project]. This function does not create [AspireWorker].
     * The Services View must not create a worker in a project that has no AppHosts.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun appHosts(project: Project): Flow<List<AspireAppHostModel>> =
        AspireWorker.getCreatedInstance(project)
            .flatMapLatest { worker -> worker?.appHosts ?: flowOf(emptyList()) }
}
