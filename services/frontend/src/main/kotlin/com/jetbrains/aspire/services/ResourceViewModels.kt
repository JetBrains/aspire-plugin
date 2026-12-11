package com.jetbrains.aspire.services

import com.intellij.openapi.Disposable
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.diagnostic.trace
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.jetbrains.aspire.settings.AspireSettings
import com.jetbrains.aspire.worker.AspireResourceData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import org.jetbrains.annotations.ApiStatus

private val LOG = logger<AspireResourceViewModel>()

/**
 * Creates view models for the resources displayed directly under the resource named [parentName],
 * or at the top level when [parentName] is `null`. The receiver is the flat list of all AppHost resources.
 *
 * The view models are kept while their resources stay at this level; the list is updated only when
 * the resources at this level change. See [visibleChildResources].
 */
@ApiStatus.Internal
fun StateFlow<List<AspireResourceData>>.childResourceViewModels(
    parentName: String?,
    project: Project,
    cs: CoroutineScope,
    parent: Disposable,
    api: AspireServicesApi,
): StateFlow<List<AspireResourceViewModel>> {
    val allResources = this
    return combine(allResources, AspireSettings.getInstance().showHiddenResourcesFlow) { resources, showHidden ->
        resources.visibleChildResources(parentName, showHidden)
    }
        .distinctUntilChanged()
        .runningFold(emptyList<AspireResourceViewModel>()) { currentViewModels, newResources ->
            val newIds = newResources.mapTo(HashSet()) { it.id }
            for (viewModel in currentViewModels) {
                if (viewModel.id !in newIds) {
                    LOG.trace { "Disposing Resource ViewModel for ${viewModel.resourceName}" }
                    Disposer.dispose(viewModel)
                }
            }

            val currentViewModelsById = currentViewModels.associateBy { it.id }
            newResources
                .sortedWith(compareBy({ it.kind }, { it.name }))
                .mapNotNull { resource ->
                    currentViewModelsById[resource.id]
                        ?: createResourceViewModel(resource, allResources, project, cs, parent, api)
                }
        }
        .stateIn(cs, SharingStarted.Eagerly, emptyList())
}

private fun createResourceViewModel(
    resource: AspireResourceData,
    allResources: StateFlow<List<AspireResourceData>>,
    project: Project,
    cs: CoroutineScope,
    parent: Disposable,
    api: AspireServicesApi,
): AspireResourceViewModel? {
    LOG.trace { "Creating new Resource ViewModel for ${resource.id.resourceName}" }
    val resourceVM = AspireResourceViewModel(project, cs, api, resource, allResources)
    return if (Disposer.tryRegister(parent, resourceVM)) resourceVM else null
}
