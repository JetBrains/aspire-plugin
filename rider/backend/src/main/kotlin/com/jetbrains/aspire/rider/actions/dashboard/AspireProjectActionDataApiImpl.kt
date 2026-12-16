package com.jetbrains.aspire.rider.actions.dashboard

import com.intellij.openapi.project.Project
import com.jetbrains.aspire.actions.AspireProjectActionData
import com.jetbrains.aspire.actions.AspireProjectActionDataApi
import com.jetbrains.aspire.worker.AspireAppHostModel
import com.jetbrains.aspire.worker.AspireWorker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

internal class AspireProjectActionDataApiImpl : AspireProjectActionDataApi {
    override suspend fun getProjectActionData(project: Project): Flow<AspireProjectActionData> =
        AspireProjectActionDataFlows(appHosts(project)).projectActionData()

    /**
     * Returns the AppHosts of the [project]. This function does not create [AspireWorker].
     * The frontend mirror must not create a worker in a project that has no AppHosts.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun appHosts(project: Project): Flow<List<AspireAppHostModel>> =
        AspireWorker.getCreatedInstance(project)
            .flatMapLatest { worker -> worker?.appHosts ?: flowOf(emptyList()) }
}
