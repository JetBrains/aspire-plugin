package com.jetbrains.aspire.debugger

import com.intellij.openapi.components.serviceAsync
import com.intellij.openapi.project.Project
import com.intellij.util.application
import kotlinx.coroutines.flow.Flow
import org.jetbrains.annotations.ApiStatus

/**
 * Attaches the debugger to the processes of Aspire resources and reports which resource projects run under the debugger.
 */
@ApiStatus.Internal
interface AspireResourceDebuggerApi {
    companion object {
        suspend fun getInstance(): AspireResourceDebuggerApi = application.serviceAsync()
    }

    /**
     * Attaches the debugger to the process with the [pid].
     */
    suspend fun attachDebugger(project: Project, pid: Int)

    /**
     * Returns the debug modes of the projects that the IDE started for Aspire sessions.
     * Each emission maps the absolute path of every running project file to `true` if the project runs under the debugger,
     * and to `false` otherwise.
     */
    suspend fun getSessionDebugModes(project: Project): Flow<Map<String, Boolean>>
}
