package com.jetbrains.aspire.rider.actions.dashboard.resource

import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.project.Project
import com.jetbrains.aspire.actions.dashboard.resource.AspireResourceBaseAction
import com.jetbrains.aspire.debugger.AspireResourceDebuggerApi
import com.jetbrains.aspire.rider.sessions.SessionDebugModeMirror
import com.jetbrains.aspire.worker.AspireResourceData
import com.jetbrains.aspire.worker.ResourceState
import com.jetbrains.aspire.worker.ResourceKind
import com.jetbrains.aspire.worker.ResourceLaunchConfigurationType
import com.jetbrains.aspire.worker.projectFilePath
import kotlinx.coroutines.launch

private val attachableLaunchConfigurationTypes = setOf(
    ResourceLaunchConfigurationType.Project,
    ResourceLaunchConfigurationType.ProjectWithExternalBuild
)

internal class AttachToProjectResourceAction : AspireResourceBaseAction() {
    override fun performAction(event: AnActionEvent, resourceData: AspireResourceData, project: Project) {
        val pid = resourceData.pid?.value ?: return
        event.coroutineScope.launch {
            AspireResourceDebuggerApi.getInstance().attachDebugger(project, pid)
        }
    }

    override fun updateAction(event: AnActionEvent, resourceData: AspireResourceData, project: Project) {
        val pid = resourceData.pid?.value
        val projectPath = resourceData.projectFilePath()
        if (resourceData.kind != ResourceKind.Project ||
            resourceData.launchConfigurationType !in attachableLaunchConfigurationTypes ||
            resourceData.state != ResourceState.Running ||
            pid == null ||
            projectPath == null
        ) {
            event.presentation.isEnabledAndVisible = false
            return
        }

        val isUnderDebugger = SessionDebugModeMirror
            .getInstance(project)
            .isUnderDebugger(projectPath)

        if (isUnderDebugger != false) {
            event.presentation.isEnabledAndVisible = false
            return
        }

        event.presentation.isEnabledAndVisible = true
    }
}
