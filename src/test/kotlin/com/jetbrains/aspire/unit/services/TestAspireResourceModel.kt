package com.jetbrains.aspire.unit.services

import com.jetbrains.aspire.worker.AspireAppHostId
import com.jetbrains.aspire.worker.AspireResourceData
import com.jetbrains.aspire.worker.AspireResourceId
import com.jetbrains.aspire.worker.AspireResourceLogEntry
import com.jetbrains.aspire.worker.AspireResourceModel
import com.jetbrains.aspire.worker.ResourceKind
import com.jetbrains.aspire.worker.ResourceLaunchConfigurationType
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
) : AspireResourceModel {
    override val id = AspireResourceId(appHostId, resourceName)
    override val data = MutableStateFlow(createData(id, kind, displayName, parentName, isHidden, state))
    override val logFlow = MutableSharedFlow<AspireResourceLogEntry>()

    fun setHidden(value: Boolean) {
        data.value = data.value.copy(isHidden = value)
    }
}

private fun createData(
    id: AspireResourceId,
    kind: ResourceKind,
    displayName: String,
    parentName: String?,
    isHidden: Boolean,
    state: ResourceState?,
): AspireResourceData =
    AspireResourceData(
        id = id,
        uid = "uid-${id.resourceName}",
        name = id.resourceName,
        kind = kind,
        launchConfigurationType = ResourceLaunchConfigurationType.Unknown,
        resourceType = "Project",
        resourceTypeDisplayName = "Project",
        displayName = displayName,
        state = state,
        stateStyle = null,
        isHidden = isHidden,
        healthStatus = null,
        urls = emptyList(),
        environment = emptyList(),
        volumes = emptyList(),
        relationships = emptyList(),
        parentName = parentName,
        commands = emptyList(),
        createdAt = null,
        startedAt = null,
        stoppedAt = null,
        exitCode = null,
        pid = null,
        projectPath = null,
        executablePath = null,
        executableWorkDir = null,
        args = null,
        containerImage = null,
        containerId = null,
        containerPorts = null,
        containerCommand = null,
        containerArgs = null,
        containerLifetime = null,
        connectionString = null,
        source = null,
        value = null,
        isTerminalEnabled = false,
    )
