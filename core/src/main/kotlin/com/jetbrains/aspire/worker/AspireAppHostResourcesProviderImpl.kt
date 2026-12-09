package com.jetbrains.aspire.worker

import com.intellij.openapi.project.Project

internal class AspireAppHostResourcesProviderImpl(private val project: Project) : AspireAppHostResourcesProvider {
    override suspend fun getResources(appHostId: AspireAppHostId): List<AspireResourceData> {
        val appHost = AspireWorker.getInstance(project).getAppHostById(appHostId) ?: return emptyList()
        return appHost.resources.value.map { it.data.value }
    }
}
