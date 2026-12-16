package com.jetbrains.aspire.unit.services

import com.jetbrains.aspire.worker.AspireAppHostId
import com.jetbrains.aspire.worker.AspireLogEvent
import com.jetbrains.aspire.worker.AspireResourceId
import com.jetbrains.aspire.worker.AspireResourceModel
import com.jetbrains.aspire.worker.AspireResourceProperty
import com.jetbrains.aspire.worker.ResourceKind
import com.jetbrains.aspire.worker.ResourceState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

internal class TestAspireResourceModel(
    resourceName: String,
    appHostId: AspireAppHostId = AspireAppHostId("app-host"),
    kind: ResourceKind = ResourceKind.Unknown,
    displayName: String = resourceName,
    parentName: String? = null,
    isHidden: Boolean = false,
    state: ResourceState? = null,
    projectPath: String? = null,
) : AspireResourceModel {
    override val id = AspireResourceId(appHostId, resourceName)
    override val data = MutableStateFlow(
        testAspireResourceData(resourceName, appHostId, kind, displayName, parentName, isHidden, state, projectPath)
    )
    override val logFlow = MutableSharedFlow<AspireLogEvent>()

    fun setHidden(value: Boolean) {
        data.value = data.value.copy(isHidden = value)
    }

    fun setProjectPath(value: String) {
        data.value = data.value.copy(projectPath = AspireResourceProperty(value, false))
    }
}
