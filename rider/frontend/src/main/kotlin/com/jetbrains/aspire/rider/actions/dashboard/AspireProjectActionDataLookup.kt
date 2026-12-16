package com.jetbrains.aspire.rider.actions.dashboard

import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.DataMap
import com.intellij.openapi.actionSystem.PlatformCoreDataKeys
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.toNioPathOrNull
import com.intellij.platform.eel.EelDescriptor
import com.intellij.platform.eel.path.EelPath
import com.intellij.platform.eel.path.EelPathException
import com.intellij.platform.eel.provider.asNioPath
import com.jetbrains.aspire.actions.AspireProjectActionData
import com.jetbrains.aspire.actions.AspireProjectFileResolver
import com.jetbrains.aspire.util.AspirePathDto
import com.jetbrains.aspire.worker.AspireAppHostData
import com.jetbrains.aspire.worker.AspireResourceData
import org.jetbrains.annotations.ApiStatus
import java.nio.file.Path

/**
 * Finds the action data of the Rider project in a data context.
 *
 * The lookup converts the paths of the [actionData] to NIO paths with the [eelDescriptor] of the project.
 * Then the file system of the project environment compares these paths.
 *
 * In the monolith, the [projectFileResolver] finds the project file.
 * In Split Mode, the resolver is not available. The project file is then the path of the single selected file.
 * The Solution Explorer of JetBrains Client has no Rider project model.
 * For a selected project node, it gives a file with the path of the project file.
 * The resolver also finds the project of a file in an editor. The selected file cannot give this project.
 *
 * @param actionData the current action data of the AppHosts and project resources
 * @param eelDescriptor the descriptor of the environment of the project
 * @param projectFileResolver the resolver with the Rider project model, or `null` if it is not available
 */
@ApiStatus.Internal
@Suppress("UnstableApiUsage")
class AspireProjectActionDataLookup(
    actionData: AspireProjectActionData,
    private val eelDescriptor: EelDescriptor,
    private val projectFileResolver: AspireProjectFileResolver?,
) {
    private val appHosts = actionData.appHosts.toNioPathKeys()
    private val resources = actionData.resources.toNioPathKeys()

    val hasAppHosts: Boolean
        get() = appHosts.isNotEmpty()

    val hasResources: Boolean
        get() = resources.isNotEmpty()

    /**
     * Returns the data of the AppHost if the [dataMap] contains its project.
     */
    fun findAppHost(dataMap: DataMap): AspireAppHostData? {
        if (appHosts.isEmpty()) return null
        val projectFilePath = getProjectFilePath(dataMap, appHosts.keys) ?: return null
        return appHosts[projectFilePath]
    }

    /**
     * Returns the data of the project resource if the [dataMap] contains its project.
     */
    fun findResource(dataMap: DataMap): AspireResourceData? {
        if (resources.isEmpty()) return null
        val projectFilePath = getProjectFilePath(dataMap, resources.keys) ?: return null
        return resources[projectFilePath]
    }

    private fun getProjectFilePath(dataMap: DataMap, projectFilePaths: Collection<Path>): Path? =
        if (projectFileResolver != null) projectFileResolver.getProjectFilePath(dataMap, projectFilePaths)
        else getSelectedFilePath(dataMap)

    /**
     * Returns the path of the single selected file, or `null` if this file is a directory.
     * The function also examines the selected items, because the file array contains only the items that have files.
     */
    private fun getSelectedFilePath(dataMap: DataMap): Path? {
        val selectedItems = dataMap[PlatformCoreDataKeys.SELECTED_ITEMS]
        if (selectedItems != null && selectedItems.size > 1) return null

        val files = dataMap[CommonDataKeys.VIRTUAL_FILE_ARRAY]
        val file = if (files != null) files.singleOrNull() else dataMap[CommonDataKeys.VIRTUAL_FILE]
        if (file == null || file.isDirectory) return null
        return file.toNioPathInProject()
    }

    /**
     * Returns the NIO path of the file.
     * The file of a project node in JetBrains Client has no NIO path.
     * For this file, the function parses its path as a path in the environment of the project.
     */
    private fun VirtualFile.toNioPathInProject(): Path? =
        toNioPathOrNull() ?: nioPathOrNull { EelPath.parse(path, eelDescriptor).asNioPath() }

    /**
     * Converts the keys to NIO paths.
     * If a key is not a valid path in the environment of the project, the function ignores this key.
     * If several keys give one NIO path, the function uses the first key.
     */
    private fun <T> Map<AspirePathDto, T>.toNioPathKeys(): Map<Path, T> =
        buildMap {
            for ((path, value) in this@toNioPathKeys) {
                val nioPath = nioPathOrNull { path.toNioPath(eelDescriptor) } ?: continue
                putIfAbsent(nioPath, value)
            }
        }

    private inline fun nioPathOrNull(convert: () -> Path): Path? =
        try {
            convert()
        } catch (_: EelPathException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
}
