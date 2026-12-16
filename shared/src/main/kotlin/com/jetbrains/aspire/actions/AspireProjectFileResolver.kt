package com.jetbrains.aspire.actions

import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.DataMap
import com.intellij.openapi.components.serviceOrNull
import com.intellij.util.application
import org.jetbrains.annotations.ApiStatus
import java.nio.file.Path

/**
 * Finds the project file of the single Rider project in a data context. It uses the Rider project model.
 *
 * Only the backend has the project model. For this reason, a backend module registers the service.
 * In the monolith, the frontend uses the service to find the project of a selected project entity or an editor.
 * In Split Mode, the frontend does not have the service, see [getInstanceOrNull].
 */
@ApiStatus.Internal
interface AspireProjectFileResolver {
    companion object {
        /**
         * Returns the resolver if the backend modules are in the same process. This is true only in the monolith.
         */
        fun getInstanceOrNull(): AspireProjectFileResolver? = application.serviceOrNull()
    }

    /**
     * Returns the absolute path of the project file of the single project in the [dataMap].
     * The [dataMap] must contain [CommonDataKeys.PROJECT].
     *
     * @param projectFilePaths the project files that the caller needs.
     * A file in a file editor must be in the directory of one of these project files.
     * If not, the resolver does not find the project of this file.
     */
    fun getProjectFilePath(dataMap: DataMap, projectFilePaths: Collection<Path>): Path?
}
