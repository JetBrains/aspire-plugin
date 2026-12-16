package com.jetbrains.aspire.rider.actions.dashboard

import com.jetbrains.aspire.actions.AspireProjectActionData
import com.jetbrains.aspire.util.AspirePathDto
import com.jetbrains.aspire.worker.AspireAppHostData
import com.jetbrains.aspire.worker.AspireAppHostModel
import com.jetbrains.aspire.worker.AspireResourceData
import com.jetbrains.aspire.worker.AspireResourceModel
import com.jetbrains.aspire.worker.projectFilePath
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.jetbrains.annotations.ApiStatus
import java.nio.file.Path

/**
 * Makes the flow of [AspireProjectActionData] from the AppHost models of a project.
 *
 * @param appHosts the AppHosts of the project; each value of the flow contains all AppHosts
 */
@ApiStatus.Internal
@OptIn(ExperimentalCoroutinesApi::class)
class AspireProjectActionDataFlows(private val appHosts: Flow<List<AspireAppHostModel>>) {
    /**
     * Returns the action data of all AppHosts.
     * The flow sends a new snapshot when one of these events occurs:
     * - An AppHost is added or removed.
     * - The data of an AppHost changes.
     * - The data of a project resource changes.
     *
     * A change of a different resource does not cause a new snapshot.
     *
     * The keys are compared as [Path]s. On a file system that ignores case, two paths that differ only in case
     * are one key. Several AppHosts or several resources can have the same project file.
     * In this case, the data contains only the first of them. An earlier AppHost is before a later AppHost.
     * In an AppHost, the resources have the order of [AspireAppHostModel.resources].
     */
    fun projectActionData(): Flow<AspireProjectActionData> =
        appHosts
            .flatMapLatest { appHosts -> appHosts.map { appHostSnapshot(it) }.combineAll() }
            .map { snapshots -> toProjectActionData(snapshots) }
            .distinctUntilChanged()

    private fun appHostSnapshot(appHost: AspireAppHostModel): Flow<AppHostSnapshot> =
        appHost.data.combine(projectResources(appHost)) { data, projectResources ->
            AppHostSnapshot(appHost.appHostPath, data, projectResources)
        }

    /**
     * Returns the project resources of the AppHost in the order of its resources.
     */
    private fun projectResources(appHost: AspireAppHostModel): Flow<List<ProjectResource>> =
        appHost.resources
            .flatMapLatest { resources -> resources.map { projectResource(it) }.combineAll() }
            .map { resources -> resources.filterNotNull() }

    /**
     * Returns the project file path and the data of the resource, or `null` if the resource is not a project.
     * A resource that is not a project always gives `null`. For this reason, the flow does not send its changes.
     */
    private fun projectResource(resource: AspireResourceModel): Flow<ProjectResource?> =
        resource.data
            .map { data -> data.projectFilePath()?.let { ProjectResource(it, data) } }
            .distinctUntilChanged()

    private fun toProjectActionData(snapshots: List<AppHostSnapshot>): AspireProjectActionData {
        val appHosts = LinkedHashMap<Path, AspireAppHostData>()
        val resources = LinkedHashMap<Path, AspireResourceData>()
        for (snapshot in snapshots) {
            appHosts.putIfAbsent(snapshot.appHostPath.toAbsolutePath(), snapshot.data)
            for (resource in snapshot.projectResources) {
                resources.putIfAbsent(resource.path.toAbsolutePath(), resource.data)
            }
        }
        return AspireProjectActionData(appHosts.toDtoKeys(), resources.toDtoKeys())
    }

    private fun <T> Map<Path, T>.toDtoKeys(): Map<AspirePathDto, T> =
        entries.associate { (path, value) -> AspirePathDto.create(path) to value }

    private inline fun <reified T> List<Flow<T>>.combineAll(): Flow<List<T>> =
        if (isEmpty()) flowOf(emptyList())
        else combine(this) { values -> values.toList() }

    private class AppHostSnapshot(
        val appHostPath: Path,
        val data: AspireAppHostData,
        val projectResources: List<ProjectResource>,
    )

    private data class ProjectResource(val path: Path, val data: AspireResourceData)
}
