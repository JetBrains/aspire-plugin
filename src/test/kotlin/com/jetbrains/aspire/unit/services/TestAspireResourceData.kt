package com.jetbrains.aspire.unit.services

import com.jetbrains.aspire.worker.AspireAppHostId
import com.jetbrains.aspire.worker.AspireResourceData
import com.jetbrains.aspire.worker.AspireResourceId
import com.jetbrains.aspire.worker.AspireResourceProperty
import com.jetbrains.aspire.worker.ResourceKind
import com.jetbrains.aspire.worker.ResourceLaunchConfigurationType
import com.jetbrains.aspire.worker.ResourceState

internal fun testAspireResourceData(
    resourceName: String,
    appHostId: AspireAppHostId = AspireAppHostId("app-host"),
    kind: ResourceKind = ResourceKind.Unknown,
    displayName: String = resourceName,
    parentName: String? = null,
    isHidden: Boolean = false,
    state: ResourceState? = null,
    projectPath: String? = null,
): AspireResourceData =
    AspireResourceData(
        id = AspireResourceId(appHostId, resourceName),
        uid = "uid-$resourceName",
        name = resourceName,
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
        projectPath = projectPath?.let { AspireResourceProperty(it, false) },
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
