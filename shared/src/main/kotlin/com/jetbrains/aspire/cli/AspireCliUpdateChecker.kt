package com.jetbrains.aspire.cli

import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import org.jetbrains.annotations.ApiStatus

/**
 * Checks whether the Aspire CLI is outdated and warns the user if a newer version is available.
 */
@ApiStatus.Internal
interface AspireCliUpdateChecker {
    companion object {
        fun getInstance(project: Project): AspireCliUpdateChecker = project.service()
    }

    /**
     * Schedules an asynchronous check of the Aspire CLI version.
     * Set [bypassCache] to check the CLI again even if it has already been checked
     * or update checks are disabled in the settings.
     */
    fun scheduleCheck(bypassCache: Boolean = false)
}
