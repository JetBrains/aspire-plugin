package com.jetbrains.aspire.rider.sessions

import com.intellij.execution.ExecutionListener
import com.intellij.execution.process.ProcessHandler
import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import com.intellij.openapi.components.service
import com.jetbrains.aspire.rider.processLaunchers.DotNetSessionProfile
import org.jetbrains.annotations.ApiStatus
import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentMap

/**
 * Service responsible for storing the debug mode state of session profiles.
 *
 * This allows understanding if a particular session profile was launched under the debugger.
 *
 * @see DotNetSessionProfile
 */
@ApiStatus.Internal
@Service(Service.Level.PROJECT)
class SessionProfileModeService(private val project: Project) {
    companion object {
        fun getInstance(project: Project): SessionProfileModeService = project.service()
    }

    private val sessionProfiles: ConcurrentMap<Path, Boolean> = ConcurrentHashMap()

    fun isSessionProfileUnderDebugger(projectPath: Path): Boolean? = sessionProfiles[projectPath.toAbsolutePath()]

    private fun saveSessionProfileMode(projectPath: Path, isDebugMode: Boolean) {
        sessionProfiles[projectPath.toAbsolutePath()] = isDebugMode
    }

    private fun removeSessionProfileMode(projectPath: Path) {
        sessionProfiles.remove(projectPath.toAbsolutePath())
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