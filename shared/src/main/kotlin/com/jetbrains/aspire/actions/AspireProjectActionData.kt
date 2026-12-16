package com.jetbrains.aspire.actions

import com.jetbrains.aspire.util.AspirePathDto
import com.jetbrains.aspire.worker.AspireAppHostData
import com.jetbrains.aspire.worker.AspireResourceData
import kotlinx.serialization.Serializable
import org.jetbrains.annotations.ApiStatus

/**
 * The data that the actions on Rider projects read from [ASPIRE_APP_HOST_DATA] and [ASPIRE_RESOURCE_DATA].
 *
 * The keys are the absolute paths of the project files in the environment of the backend.
 * The frontend converts the keys with [AspirePathDto.toNioPath] and compares them as NIO paths.
 *
 * @property appHosts the data of each AppHost by the path of its project file
 * @property resources the data of the first project resource by the path of its project file
 */
@ApiStatus.Internal
@Serializable
data class AspireProjectActionData(
    val appHosts: Map<AspirePathDto, AspireAppHostData>,
    val resources: Map<AspirePathDto, AspireResourceData>,
) {
    companion object {
        val EMPTY: AspireProjectActionData = AspireProjectActionData(emptyMap(), emptyMap())
    }
}
