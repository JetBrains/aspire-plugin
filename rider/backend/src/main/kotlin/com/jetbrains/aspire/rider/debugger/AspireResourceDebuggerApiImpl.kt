package com.jetbrains.aspire.rider.debugger

import com.intellij.openapi.project.Project
import com.jetbrains.aspire.debugger.AspireResourceDebuggerApi
import com.jetbrains.aspire.rider.sessions.SessionProfileModeService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class AspireResourceDebuggerApiImpl : AspireResourceDebuggerApi {
    override suspend fun attachDebugger(project: Project, pid: Int) {
        AttachDebuggerService.getInstance(project).attach(pid)
    }

    override suspend fun getSessionDebugModes(project: Project): Flow<Map<String, Boolean>> =
        SessionProfileModeService.getInstance(project)
            .sessionProfileModes
            .map { modes -> modes.mapKeys { (projectPath, _) -> projectPath.toString() } }
}
