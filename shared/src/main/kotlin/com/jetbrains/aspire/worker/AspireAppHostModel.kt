package com.jetbrains.aspire.worker

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import org.jetbrains.annotations.ApiStatus

@ApiStatus.Internal
interface AspireAppHostModel {
    val id: AspireAppHostId
    val data: StateFlow<AspireAppHostData>
    val rootResources: StateFlow<List<AspireResourceModel>>
    val aspireDashboardUrl: StateFlow<String?>
    val aspireOtlpUrl: StateFlow<String?>
    val logFlow: StateFlow<SharedFlow<AppHostLogEntry>?>
}

@ApiStatus.Internal
@Serializable
data class AspireAppHostData(
    val id: AspireAppHostId,
    val name: String,
    val status: AspireAppHostStatus,
)

@ApiStatus.Internal
@Serializable
enum class AspireAppHostStatus {
    Inactive,
    Started,
    Stopped,
}

@ApiStatus.Internal
@Serializable
data class AppHostLogEntry(val text: String, val isStdErr: Boolean)
