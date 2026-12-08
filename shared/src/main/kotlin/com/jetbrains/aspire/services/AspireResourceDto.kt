package com.jetbrains.aspire.services

import com.jetbrains.aspire.worker.AspireResourceData
import com.jetbrains.aspire.worker.AspireResourceId
import kotlinx.serialization.Serializable
import org.jetbrains.annotations.ApiStatus

/**
 * A resource in the resource tree of an AppHost.
 *
 * @property parentId the parent of the resource in the tree, or `null` for a root resource
 */
@ApiStatus.Internal
@Serializable
data class AspireResourceDto(
    val data: AspireResourceData,
    val parentId: AspireResourceId?,
)
