package com.jetbrains.aspire.unit.services

import com.intellij.openapi.project.Project
import com.jetbrains.aspire.services.AspireServicesApi
import com.jetbrains.aspire.worker.AspireAppHostData
import com.jetbrains.aspire.worker.AspireAppHostId
import com.jetbrains.aspire.worker.AspireLogEvent
import com.jetbrains.aspire.worker.AspireResourceData
import com.jetbrains.aspire.worker.AspireResourceId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf

internal class TestAspireServicesApi : AspireServicesApi {
    override suspend fun getAppHosts(project: Project): Flow<List<AspireAppHostData>> = flowOf(emptyList())

    override suspend fun getResources(project: Project, appHostId: AspireAppHostId): Flow<List<AspireResourceData>> =
        flowOf(emptyList())

    override suspend fun getAppHostLogs(project: Project, appHostId: AspireAppHostId): Flow<AspireLogEvent> =
        emptyFlow()

    override suspend fun getResourceLogs(project: Project, resourceId: AspireResourceId): Flow<AspireLogEvent> =
        emptyFlow()
}
