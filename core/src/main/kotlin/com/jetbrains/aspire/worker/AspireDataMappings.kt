package com.jetbrains.aspire.worker

import com.intellij.openapi.diagnostic.fileLogger
import com.intellij.openapi.diagnostic.trace
import org.jetbrains.annotations.ApiStatus
import java.nio.file.InvalidPathException
import java.nio.file.Path
import kotlin.io.path.Path

private val LOG = fileLogger()

/**
 * Returns the project file path of a project resource, or `null` if the resource is not a project
 * or its project path is not a valid path.
 */
@ApiStatus.Internal
fun AspireResourceData.projectFilePath(): Path? {
    if (kind != ResourceKind.Project) return null
    val path = projectPath?.value ?: return null

    return try {
        Path(path)
    } catch (e: InvalidPathException) {
        LOG.trace { "Unable to parse the project path $path of the resource $name: ${e.message}" }
        null
    }
}

@ApiStatus.Internal
fun AspireAppHost.toData(state: AspireAppHost.AspireAppHostState, dashboardUrl: String?): AspireAppHostData {
    val status = when (state) {
        AspireAppHost.AspireAppHostState.Inactive -> AspireAppHostStatus.Inactive
        is AspireAppHost.AspireAppHostState.Started -> AspireAppHostStatus.Started
        AspireAppHost.AspireAppHostState.Stopped -> AspireAppHostStatus.Stopped
    }

    return AspireAppHostData(id, name, status, dashboardUrl)
}
