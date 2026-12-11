package com.jetbrains.aspire.diagram.graph

import com.intellij.openapi.project.Project
import com.jetbrains.aspire.diagram.AspireResourceGraphApi
import com.jetbrains.aspire.worker.AspireAppHostId

internal class AspireResourceGraphApiImpl : AspireResourceGraphApi {
    override suspend fun showResourceGraph(project: Project, appHostId: AspireAppHostId) {
        ResourceGraphService.getInstance(project).showResourceGraph(appHostId)
    }
}
