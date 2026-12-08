package com.jetbrains.aspire

import com.intellij.driver.client.Driver
import com.intellij.driver.model.OnDispatcher
import com.intellij.driver.sdk.ToolWindowManager
import com.intellij.driver.sdk.singleProject
import com.intellij.driver.sdk.waitFor
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

private const val SERVICES_TOOL_WINDOW_ID = "Services"

/**
 * Opens the Services tool window. The window stays unavailable until a contributor provides services,
 * and `show()` on an unavailable window does nothing, so this retries until the window is visible.
 */
internal fun Driver.openServicesToolWindow(timeout: Duration = 2.minutes) {
    waitFor("Services tool window should be visible", timeout) {
        val toolWindowManager = utility(ToolWindowManager::class).getInstance(singleProject())
        val toolWindow = toolWindowManager.getToolWindow(SERVICES_TOOL_WINDOW_ID) ?: return@waitFor false
        withContext(OnDispatcher.EDT) { toolWindow.show() }
        toolWindow.isVisible()
    }
}
