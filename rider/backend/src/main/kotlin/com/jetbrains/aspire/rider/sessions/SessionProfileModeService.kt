package com.jetbrains.aspire.rider.sessions

import com.intellij.execution.ExecutionListener
import com.intellij.execution.process.ProcessHandler
import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import com.intellij.openapi.components.service
import com.jetbrains.aspire.rider.processLaunchers.DotNetSessionProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.nio.file.Path

/**
 * Service responsible for storing the debug mode state of session profiles.
 *
 * This allows understanding if a particular session profile was launched under the debugger.
 *
 * @see DotNetSessionProfile
 */
@Service(Service.Level.PROJECT)
internal class SessionProfileModeService(private val project: Project) {
    companion object {
        fun getInstance(project: Project): SessionProfileModeService = project.service()
    }

    private val _sessionProfileModes = MutableStateFlow<Map<Path, Boolean>>(emptyMap())

    /**
     * Maps the absolute path of every running session profile project to `true` if it runs under the debugger.
     */
    val sessionProfileModes: StateFlow<Map<Path, Boolean>> = _sessionProfileModes.asStateFlow()

    private fun saveSessionProfileMode(projectPath: Path, isDebugMode: Boolean) {
        _sessionProfileModes.update { it + (projectPath.toAbsolutePath() to isDebugMode) }
    }

    private fun removeSessionProfileMode(projectPath: Path) {
        _sessionProfileModes.update { it - projectPath.toAbsolutePath() }
    }

    private class Listener(private val project: Project) : ExecutionListener {
        override fun processStarted(
            executorId: String,
            env: ExecutionEnvironment,
            handler: ProcessHandler
        ) {
            val profile = env.runProfile
            if (profile is DotNetSessionProfile) {
                profile.aspireHostProjectPath ?: return
                getInstance(project)
                    .saveSessionProfileMode(profile.projectPath, profile.isDebugMode)
            }
        }

        override fun processTerminated(
            executorId: String,
            env: ExecutionEnvironment,
            handler: ProcessHandler,
            exitCode: Int
        ) {
            val profile = env.runProfile
            if (profile is DotNetSessionProfile) {
                profile.aspireHostProjectPath ?: return
                getInstance(project)
                    .removeSessionProfileMode(profile.projectPath)
            }
        }
    }
}
