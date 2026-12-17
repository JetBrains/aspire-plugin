package com.jetbrains.aspire.actions.dashboard.resource

import com.jetbrains.aspire.worker.AspireResourceData
import com.jetbrains.aspire.worker.findStopBrowserDebugCommand

/**
 * Stops debugging the Blazor WebAssembly client of the resource in a browser.
 */
internal class StopBrowserDebugResourceAction : ResourceCommandAction() {
    override fun findCommand(resourceData: AspireResourceData) = resourceData.commands.findStopBrowserDebugCommand()
}
