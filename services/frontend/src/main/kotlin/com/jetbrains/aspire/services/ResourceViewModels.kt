package com.jetbrains.aspire.services

import com.intellij.openapi.Disposable
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.diagnostic.trace
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.jetbrains.aspire.settings.AspireSettings
import com.jetbrains.aspire.worker.AspireResourceData
import com.jetbrains.aspire.worker.AspireResourceModel
import com.jetbrains.aspire.worker.ResourceState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import org.jetbrains.annotations.ApiStatus

private val LOG = logger<AspireResourceViewModel>()

/**
 * Creates view models for the resources displayed directly under the resource named [parentName],
 * or at the top level when [parentName] is `null`. The receiver is the flat list of all AppHost resources.
 */
@ApiStatus.Internal
fun Flow<List<AspireResourceModel>>.toResourceViewModels(
    parentName: String?,
    project: Project,
    cs: CoroutineScope,
    parent: Disposable
): StateFlow<List<AspireResourceViewModel>> {
    val allResources = this
    return visibleResources(parentName, AspireSettings.getInstance().showHiddenResourcesFlow)
        .runningFold(emptyList<AspireResourceViewModel>()) { currentViewModels, newResources ->
            val currentViewModelsById = currentViewModels.associateBy { it.id }
            val newIds = newResources.map { it.id }.toSet()

            buildList {
                for (viewModel in currentViewModels) {
                    if (viewModel.id in newIds) {
                        LOG.trace { "Resource ViewModel for ${viewModel.resourceName} already exists" }
                        add(viewModel)
                    } else {
                        LOG.trace { "Disposing Resource ViewModel for ${viewModel.resourceName}" }
                        Disposer.dispose(viewModel)
                    }
                }

                for (newResource in newResources) {
                    if (newResource.id !in currentViewModelsById) {
                        LOG.trace { "Creating new Resource ViewModel for ${newResource.id.resourceName}" }
                        val resourceVM = AspireResourceViewModel(project, cs, newResource, allResources)
                        if (Disposer.tryRegister(parent, resourceVM)) {
                            add(resourceVM)
                        }
                    }
                }
            }.sortedWith(
                compareBy({ it.resourceData.value.kind }, { it.resourceData.value.name })
            )
        }
        .stateIn(cs, SharingStarted.Eagerly, emptyList())
}

/**
 * Returns the resources to display directly under the resource named [parentName] (or at the top level when
 * [parentName] is `null`), updating when resources, their visibility, or [showHiddenResources] change.
 * The receiver is the flat list of all AppHost resources; the tree is built from [AspireResourceData.parentName].
 *
 * A visible resource is returned as a single item: its children are displayed separately beneath it. When a resource
 * is hidden, its visible descendants take its place at this level, even if multiple hidden ancestors need to be skipped.
 *
 * The setting is collected once per invocation and its current value is passed through the tree.
 * Changing it restarts the traversal; changes to resource data that do not affect visibility do not
 * restart the child traversal.
 */
@ApiStatus.Internal
@OptIn(ExperimentalCoroutinesApi::class)
fun Flow<List<AspireResourceModel>>.visibleResources(
    parentName: String?,
    showHiddenResources: Flow<Boolean>
): Flow<List<AspireResourceModel>> {
    val allResources = this
    return showHiddenResources
        .distinctUntilChanged()
        .flatMapLatest { showHidden -> allResources.visibleChildResources(parentName, showHidden) }
}

@OptIn(ExperimentalCoroutinesApi::class)
private fun Flow<List<AspireResourceModel>>.visibleChildResources(
    parentName: String?,
    showHidden: Boolean
): Flow<List<AspireResourceModel>> {
    val allResources = this
    return childResources(parentName).flatMapLatest { children ->
        if (children.isEmpty()) {
            flowOf(emptyList())
        } else {
            combine(children.map { resource ->
                resource.data
                    .map { data -> showHidden || (!data.isHidden && data.state != ResourceState.Hidden) }
                    .distinctUntilChanged()
                    .flatMapLatest { visible ->
                        if (visible) flowOf(listOf(resource))
                        else allResources.visibleChildResources(resource.id.resourceName, showHidden)
                    }
            }) { visibleResources -> visibleResources.flatMap { it } }
        }
    }
}
