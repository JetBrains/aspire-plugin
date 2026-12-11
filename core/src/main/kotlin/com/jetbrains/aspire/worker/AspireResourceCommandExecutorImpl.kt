package com.jetbrains.aspire.worker

import com.intellij.openapi.project.Project
import com.jetbrains.aspire.sessions.SessionLaunchMode
import com.jetbrains.aspire.sessions.SessionLaunchPreferenceService

internal class AspireResourceCommandExecutorImpl(private val project: Project) : AspireResourceCommandExecutor {
    override suspend fun executeCommand(
        resourceId: AspireResourceId,
        commandName: String,
        launchMode: SessionLaunchMode?,
    ) {
        val resource = findResource(resourceId) ?: return

        if (launchMode != null) {
            val projectPath = resource.data.value.projectFilePath()
            if (projectPath != null) {
                SessionLaunchPreferenceService
                    .getInstance(project)
                    .setPreferredLaunchMode(projectPath, launchMode)
            }
        }

        resource.executeCommand(commandName)
    }

    private fun findResource(resourceId: AspireResourceId): AspireResource? =
        AspireWorker
            .getInstance(project)
            .getAppHostById(resourceId.appHostId)
            ?.resources
            ?.value
            ?.firstOrNull { it.resourceName == resourceId.resourceName }
}
