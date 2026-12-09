package com.jetbrains.aspire.services

import com.jetbrains.aspire.worker.AspireResourceData
import com.jetbrains.aspire.worker.AspireResourceModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.jetbrains.annotations.ApiStatus

/**
 * Builds one level of the resource tree from the flat list of all AppHost resources.
 *
 * Returns the resources whose [AspireResourceData.parentName] is [parentName]. When [parentName] is `null`, returns
 * the top-level resources: those without a parent and those whose parent is not known yet, so they stay displayed
 * until the parent arrives. The parent of a resource never changes, so it is read from the current data.
 * Emits only when the resources at this level change.
 */
@ApiStatus.Internal
fun Flow<List<AspireResourceModel>>.childResources(parentName: String?): Flow<List<AspireResourceModel>> =
    map { resources -> resources.filterChildrenOf(parentName) }
        .distinctUntilChanged()

private fun List<AspireResourceModel>.filterChildrenOf(parentName: String?): List<AspireResourceModel> {
    if (parentName != null) {
        return filter { it.data.value.parentName == parentName }
    }

    val resourceNames = mapTo(HashSet()) { it.id.resourceName }
    return filter { resource ->
        val resourceParentName = resource.data.value.parentName
        resourceParentName == null || resourceParentName !in resourceNames
    }
}
