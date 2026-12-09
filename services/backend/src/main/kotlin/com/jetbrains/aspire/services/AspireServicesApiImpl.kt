package com.jetbrains.aspire.services

import com.intellij.openapi.components.serviceAsync
import com.intellij.openapi.project.Project
import com.jetbrains.aspire.worker.AspireAppHostData
import com.jetbrains.aspire.worker.AspireAppHostId
import com.jetbrains.aspire.worker.AspireLogEvent
import com.jetbrains.aspire.worker.AspireResourceData
import com.jetbrains.aspire.worker.AspireResourceId
import com.jetbrains.aspire.worker.AspireServicesModelProvider
import kotlinx.coroutines.flow.Flow

internal class AspireServicesApiImpl : AspireServicesApi {
    override suspend fun getAppHosts(project: Project): Flow<List<AspireAppHostData>> =
        flows(project).appHosts()

    override suspend fun getResources(project: Project, appHostId: AspireAppHostId): Flow<List<AspireResourceData>> =
        flows(project).resources(appHostId)

    override suspend fun getAppHostLogs(project: Project, appHostId: AspireAppHostId): Flow<AspireLogEvent> =
        flows(project).appHostLogs(appHostId)

    override suspend fun getResourceLogs(project: Project, resourceId: AspireResourceId): Flow<AspireLogEvent> =
        flows(project).resourceLogs(resourceId)

    private suspend fun flows(project: Project): AspireServicesFlows =
        AspireServicesFlows(project.serviceAsync<AspireServicesModelProvider>().appHosts)
}
