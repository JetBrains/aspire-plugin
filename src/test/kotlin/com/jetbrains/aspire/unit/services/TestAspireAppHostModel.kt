package com.jetbrains.aspire.unit.services

import com.jetbrains.aspire.worker.AspireAppHostData
import com.jetbrains.aspire.worker.AspireAppHostId
import com.jetbrains.aspire.worker.AspireAppHostModel
import com.jetbrains.aspire.worker.AspireAppHostStatus
import com.jetbrains.aspire.worker.AspireLogEvent
import com.jetbrains.aspire.worker.AspireResourceModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import java.nio.file.Path
import kotlin.io.path.Path

internal class TestAspireAppHostModel(
    appHostId: String = "app-host",
    name: String = appHostId,
    resources: List<AspireResourceModel> = emptyList(),
    override val appHostPath: Path = Path("$appHostId.csproj"),
) : AspireAppHostModel {
    override val id = AspireAppHostId(appHostId)
    override val data = MutableStateFlow(AspireAppHostData(id, name, AspireAppHostStatus.Inactive, null))
    override val resources = MutableStateFlow(resources)
    override val aspireDashboardUrl = MutableStateFlow<String?>(null)
    override val aspireOtlpUrl = MutableStateFlow<String?>(null)
    override val logFlow = MutableSharedFlow<AspireLogEvent>()

    fun setStatus(value: AspireAppHostStatus) {
        data.value = data.value.copy(status = value)
    }
}
