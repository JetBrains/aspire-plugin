package com.jetbrains.aspire.worker

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.annotations.ApiStatus

/**
 * The observable state of an Aspire AppHost, implemented by [AspireAppHost].
 */
@ApiStatus.Internal
interface AspireAppHostModel {
    val id: AspireAppHostId
    val data: StateFlow<AspireAppHostData>
    val resources: StateFlow<List<AspireResourceModel>>
    val aspireDashboardUrl: StateFlow<String?>
    val aspireOtlpUrl: StateFlow<String?>
    val logFlow: SharedFlow<AspireLogEvent>
}
