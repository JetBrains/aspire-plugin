package com.jetbrains.aspire.actions.dashboard.resource

import com.jetbrains.aspire.worker.AspireResourceData
import com.jetbrains.aspire.worker.findDebugInBrowserCommand

/**
 * Debugs the Blazor WebAssembly client of the resource in a browser.
 */
internal class DebugInBrowserResourceAction : ResourceCommandAction() {
    override fun findCommand(resourceData: AspireResourceData) = resourceData.commands.findDebugInBrowserCommand()
}
