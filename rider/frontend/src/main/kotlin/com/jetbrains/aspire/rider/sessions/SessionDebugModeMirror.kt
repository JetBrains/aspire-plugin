package com.jetbrains.aspire.rider.sessions

import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.jetbrains.aspire.debugger.AspireResourceDebuggerApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.nio.file.Path

/**
 * Keeps the debug modes of the projects that the IDE started for Aspire sessions on the frontend.
 *
 * Action updates are synchronous and can't call the suspending [AspireResourceDebuggerApi],
 * so this service collects [AspireResourceDebuggerApi.getSessionDebugModes] and returns the last emission.
 * The collection starts when the service is created, so the modes are unknown until the first emission arrives.
 */
@Service(Service.Level.PROJECT)
internal class SessionDebugModeMirror(private val project: Project, cs: CoroutineScope) {
    companion object {
        fun getInstance(project: Project): SessionDebugModeMirror = project.service()
    }

    private val sessionDebugModes = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    init {
        cs.launch {
            AspireResourceDebuggerApi.getInstance()
                .getSessionDebugModes(project)
                .collect { sessionDebugModes.value = it }
        }
    }

    /**
     * Returns `true` if the project with the [projectPath] runs under the debugger, `false` if it runs without it,
     * and `null` if the IDE didn't start the project for an Aspire session.
     */
    fun isUnderDebugger(projectPath: Path): Boolean? =
        sessionDebugModes.value[projectPath.toAbsolutePath().toString()]
}
