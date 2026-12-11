package com.jetbrains.aspire.services

import com.jetbrains.aspire.worker.AspireResourceData
import com.jetbrains.aspire.worker.ResourceState
import org.jetbrains.annotations.ApiStatus

/**
 * Returns the resources to display directly under the resource named [parentName] (or at the top level when
 * [parentName] is `null`). The receiver is the flat list of all AppHost resources.
 *
 * A visible resource is returned as a single item: its children are displayed separately beneath it. When a resource
 * is hidden, its visible descendants take its place at this level, even if multiple hidden ancestors need to be skipped.
 * Hidden resources are displayed like visible ones when [showHidden] is `true`.
 */
@ApiStatus.Internal
fun List<AspireResourceData>.visibleChildResources(parentName: String?, showHidden: Boolean): List<AspireResourceData> =
    childResources(parentName).flatMap { resource ->
        if (showHidden || resource.isVisible()) listOf(resource)
        else visibleChildResources(resource.id.resourceName, false)
    }

/**
 * Builds one level of the resource tree from the flat list of all AppHost resources.
 *
 * Returns the resources whose [AspireResourceData.parentName] is [parentName]. When [parentName] is `null`, returns
 * the top-level resources: those without a parent and those whose parent is not known yet, so they stay displayed
 * until the parent arrives.
 */
@ApiStatus.Internal
fun List<AspireResourceData>.childResources(parentName: String?): List<AspireResourceData> {
    if (parentName != null) {
        return filter { it.parentName == parentName }
    }

    val resourceNames = mapTo(HashSet()) { it.id.resourceName }
    return filter { resource ->
        val resourceParentName = resource.parentName
        resourceParentName == null || resourceParentName !in resourceNames
    }
}

private fun AspireResourceData.isVisible(): Boolean = !isHidden && state != ResourceState.Hidden
