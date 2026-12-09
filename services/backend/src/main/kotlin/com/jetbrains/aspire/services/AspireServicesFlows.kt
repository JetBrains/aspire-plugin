package com.jetbrains.aspire.services

import com.jetbrains.aspire.worker.AspireAppHostData
import com.jetbrains.aspire.worker.AspireAppHostId
import com.jetbrains.aspire.worker.AspireAppHostModel
import com.jetbrains.aspire.worker.AspireLogEvent
import com.jetbrains.aspire.worker.AspireResourceData
import com.jetbrains.aspire.worker.AspireResourceId
import com.jetbrains.aspire.worker.AspireResourceModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.jetbrains.annotations.ApiStatus

/**
 * Builds the flows of [AspireServicesApi] from the AppHost models of a project.
 *
 * @param appHosts the AppHosts of the project; each emission contains all AppHosts
 */
@ApiStatus.Internal
@OptIn(ExperimentalCoroutinesApi::class)
class AspireServicesFlows(private val appHosts: Flow<List<AspireAppHostModel>>) {
    /** See [AspireServicesApi.getAppHosts]. */
    fun appHosts(): Flow<List<AspireAppHostData>> =
        appHosts
            .flatMapLatest { appHosts -> appHosts.map { it.data }.combineAll() }
            .distinctUntilChanged()

    /** See [AspireServicesApi.getResources]. */
    fun resources(appHostId: AspireAppHostId): Flow<List<AspireResourceData>> =
        appHost(appHostId)
            .flatMapLatest { appHost -> appHost?.resources ?: flowOf(emptyList()) }
            .flatMapLatest { resources -> resources.map { it.data }.combineAll() }
            .distinctUntilChanged()

    /** See [AspireServicesApi.getAppHostLogs]. */
    fun appHostLogs(appHostId: AspireAppHostId): Flow<AspireLogEvent> =
        appHost(appHostId)
            .flatMapLatest { appHost -> appHost?.logFlow ?: emptyFlow() }

    /** See [AspireServicesApi.getResourceLogs]. */
    fun resourceLogs(resourceId: AspireResourceId): Flow<AspireLogEvent> =
        resource(resourceId)
            .flatMapLatest { resource -> resource?.logFlow ?: emptyFlow() }

    private fun appHost(appHostId: AspireAppHostId): Flow<AspireAppHostModel?> =
        appHosts
            .map { appHosts -> appHosts.firstOrNull { it.id == appHostId } }
            .distinctUntilChanged()

    private fun resource(resourceId: AspireResourceId): Flow<AspireResourceModel?> =
        appHost(resourceId.appHostId)
            .flatMapLatest { appHost -> appHost?.resources ?: flowOf(emptyList()) }
            .map { resources -> resources.firstOrNull { it.id == resourceId } }
            .distinctUntilChanged()

    private inline fun <reified T> List<Flow<T>>.combineAll(): Flow<List<T>> =
        if (isEmpty()) flowOf(emptyList())
        else combine(this) { values -> values.toList() }
}
