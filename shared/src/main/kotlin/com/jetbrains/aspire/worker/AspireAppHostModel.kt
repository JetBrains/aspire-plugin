package com.jetbrains.aspire.worker

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import org.jetbrains.annotations.ApiStatus

@ApiStatus.Internal
interface AspireAppHostModel {
    val id: AspireAppHostId
    val data: StateFlow<AspireAppHostData>
    val resources: StateFlow<List<AspireResourceModel>>
    val aspireDashboardUrl: StateFlow<String?>
    val aspireOtlpUrl: StateFlow<String?>
    val logFlow: SharedFlow<AspireLogEvent>
}

@ApiStatus.Internal
@Serializable
data class AspireAppHostData(
    val id: AspireAppHostId,
    val name: String,
    val status: AspireAppHostStatus,
    val dashboardUrl: String?,
)

@ApiStatus.Internal
@Serializable
enum class AspireAppHostStatus {
    Inactive,
    Started,
    Stopped,
}
