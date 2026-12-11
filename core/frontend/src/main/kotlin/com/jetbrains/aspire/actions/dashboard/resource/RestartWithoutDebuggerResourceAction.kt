package com.jetbrains.aspire.actions.dashboard.resource

import com.jetbrains.aspire.sessions.SessionLaunchMode
import com.jetbrains.aspire.worker.AspireResourceData
import com.jetbrains.aspire.worker.ResourceKind
import com.jetbrains.aspire.worker.findRestartCommand

internal class RestartWithoutDebuggerResourceAction : ResourceCommandAction() {
    override val launchMode = SessionLaunchMode.RUN

    override fun checkResourceState(resourceData: AspireResourceData) =
        resourceData.kind == ResourceKind.Project && resourceData.projectPath?.value != null

    override fun findCommand(resourceData: AspireResourceData) = resourceData.commands.findRestartCommand()
}
