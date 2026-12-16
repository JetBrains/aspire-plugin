@file:Suppress("UnstableApiUsage")

package com.jetbrains.aspire.rider.actions.dashboard

import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.DataMap
import com.intellij.platform.workspace.jps.serialization.impl.toPath
import com.jetbrains.aspire.actions.AspireProjectFileResolver
import org.jetbrains.annotations.ApiStatus
import java.nio.file.Path

/**
 * Finds the project file with the Rider project model. It uses one of these sources:
 * the selected project model entity, the project of the editor, or the project of the file in the file editor.
 */
@ApiStatus.Internal
@Suppress("JetBrainsInternalApiUsage")
class RiderProjectFileResolver : AspireProjectFileResolver {
    override fun getProjectFilePath(dataMap: DataMap, projectFilePaths: Collection<Path>): Path? {
        val project = dataMap[CommonDataKeys.PROJECT] ?: return null
        val projectEntity = getSingleProjectModelEntity(dataMap, project) { file ->
            file.isInsideDirectoryOfAny(projectFilePaths.asSequence())
        } ?: return null
        val projectPath = projectEntity.url?.toPath() ?: return null
        return projectPath.toAbsolutePath()
    }
}
