package com.jetbrains.aspire.diagram

import com.intellij.openapi.components.serviceAsync
import com.intellij.openapi.project.Project
import com.intellij.util.application
import com.jetbrains.aspire.worker.AspireAppHostId
import org.jetbrains.annotations.ApiStatus

/**
 * Shows the graph of the resources of an AppHost.
 */
@ApiStatus.Internal
interface AspireResourceGraphApi {
    companion object {
        suspend fun getInstance(): AspireResourceGraphApi = application.serviceAsync()
    }

    /**
     * Opens an editor with the graph of the resources of the AppHost and their relationships.
     */
    suspend fun showResourceGraph(project: Project, appHostId: AspireAppHostId)
}
