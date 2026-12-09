package com.jetbrains.aspire.actions.dashboard.resource

import com.intellij.openapi.project.Project
import com.jetbrains.aspire.worker.findRestartCommand
import com.jetbrains.aspire.worker.ResourceKind
import com.jetbrains.aspire.sessions.SessionLaunchMode
import com.jetbrains.aspire.sessions.SessionLaunchPreferenceService
import com.jetbrains.aspire.worker.AspireResourceData
import com.jetbrains.aspire.worker.projectFilePath

internal class RestartWithoutDebuggerResourceAction : ResourceCommandAction() {
    override fun beforeExecute(resourceData: AspireResourceData, project: Project) {
        val projectPath = resourceData.projectFilePath() ?: return

        SessionLaunchPreferenceService
            .getInstance(project)
            .setPreferredLaunchMode(projectPath, SessionLaunchMode.RUN)
    }

    override fun checkResourceState(resourceData: AspireResourceData) =
        resourceData.kind == ResourceKind.Project && resourceData.projectPath?.value != null

    override fun findCommand(resourceData: AspireResourceData) = resourceData.commands.findRestartCommand()
}
