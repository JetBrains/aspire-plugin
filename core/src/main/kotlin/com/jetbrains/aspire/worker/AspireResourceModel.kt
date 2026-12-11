package com.jetbrains.aspire.worker

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.annotations.ApiStatus

/**
 * The observable state of an Aspire resource, implemented by [AspireResource].
 */
@ApiStatus.Internal
interface AspireResourceModel {
    val id: AspireResourceId
    val data: StateFlow<AspireResourceData>
    val logFlow: SharedFlow<AspireLogEvent>
}
