package com.jetbrains.aspire.worker

import com.jetbrains.aspire.sessions.SessionLaunchMode
import kotlinx.serialization.Serializable
import org.jetbrains.annotations.ApiStatus

@ApiStatus.Internal
interface AspireResourceCommandExecutor {
    /**
     * Executes the command [commandName] of the resource [resourceId].
     *
     * If [launchMode] is set and the resource is a project, the IDE uses this mode
     * the next time the AppHost asks it to start the project (for example, after a restart command).
     */
    suspend fun executeCommand(
        resourceId: AspireResourceId,
        commandName: String,
        launchMode: SessionLaunchMode? = null,
    )
}

@ApiStatus.Internal
@Serializable
data class ResourceCommand(
    val name: String,
    val displayName: String,
    val confirmationMessage: String?,
    val isHighlighted: Boolean,
    val iconName: String?,
    val displayDescription: String?,
    val state: ResourceCommandState
)

@ApiStatus.Internal
@Serializable
enum class ResourceCommandState {
    Enabled,
    Disabled,
    Hidden
}

private const val StartResourceCommand = "start"
private const val ObsoleteStartResourceCommand = "resource-start"

@ApiStatus.Internal
fun List<ResourceCommand>.findStartCommand() = firstOrNull {
    it.name.equals(StartResourceCommand, true) ||
            it.name.equals(ObsoleteStartResourceCommand, true)
}

private const val StopResourceCommand = "stop"
private const val ObsoleteStopResourceCommand = "resource-stop"

@ApiStatus.Internal
fun List<ResourceCommand>.findStopCommand() = firstOrNull {
    it.name.equals(StopResourceCommand, true) ||
            it.name.equals(ObsoleteStopResourceCommand, true)
}

private const val RestartResourceCommand = "restart"
private const val ObsoleteRestartResourceCommand = "resource-restart"

@ApiStatus.Internal
fun List<ResourceCommand>.findRestartCommand() = firstOrNull {
    it.name.equals(RestartResourceCommand, true) ||
            it.name.equals(ObsoleteRestartResourceCommand, true)
}

private const val RebuildResourceCommand = "rebuild"
private const val ObsoleteRebuildResourceCommand = "resource-rebuild"

@ApiStatus.Internal
fun List<ResourceCommand>.findRebuildCommand() = firstOrNull {
    it.name.equals(RebuildResourceCommand, true) ||
            it.name.equals(ObsoleteRebuildResourceCommand, true)
}

private const val DebugInBrowserResourceCommand = "debug-in-browser"

/**
 * Finds the command that debugs the Blazor WebAssembly client of the resource in a browser.
 */
@ApiStatus.Internal
fun List<ResourceCommand>.findDebugInBrowserCommand() = firstOrNull {
    it.name.equals(DebugInBrowserResourceCommand, true)
}

private const val StopBrowserDebugResourceCommand = "stop-browser-debug"

/**
 * Finds the command that stops debugging the Blazor WebAssembly client of the resource in a browser.
 */
@ApiStatus.Internal
fun List<ResourceCommand>.findStopBrowserDebugCommand() = firstOrNull {
    it.name.equals(StopBrowserDebugResourceCommand, true)
}

@ApiStatus.Internal
fun List<ResourceCommand>.hasNonDefaultCommands() = any {
    it.isNonDefault()
}

@ApiStatus.Internal
fun List<ResourceCommand>.getNonDefaultCommands() = filter {
    it.isNonDefault()
}

private fun ResourceCommand.isNonDefault() =
    !name.equals(StartResourceCommand, true) &&
            !name.equals(ObsoleteStartResourceCommand, true) &&
            !name.equals(StopResourceCommand, true) &&
            !name.equals(ObsoleteStopResourceCommand, true) &&
            !name.equals(RestartResourceCommand, true) &&
            !name.equals(ObsoleteRestartResourceCommand, true) &&
            !name.equals(RebuildResourceCommand, true) &&
            !name.equals(ObsoleteRebuildResourceCommand, true) &&
            !name.equals(DebugInBrowserResourceCommand, true) &&
            !name.equals(StopBrowserDebugResourceCommand, true)
