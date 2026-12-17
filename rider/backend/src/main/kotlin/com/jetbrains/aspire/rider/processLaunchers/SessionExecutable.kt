package com.jetbrains.aspire.rider.processLaunchers

import com.intellij.ide.browsers.StartBrowserSettings
import com.jetbrains.rider.runtime.DotNetExecutable

/**
 * An executable that runs an Aspire session.
 *
 * @property runsProjectOutput `true` if the executable runs the project output.
 * `false` if it runs something else (e.g., MSBuild resolved a dev server command).
 * @property canApplyHotReload `true` if Hot Reload can apply changes compiled from the solution project to the process.
 * `false` if the process uses another output (e.g., the AppHost built the project with another configuration).
 */
internal data class SessionExecutable(
    val executable: DotNetExecutable,
    val browserSettings: StartBrowserSettings? = null,
    val runsProjectOutput: Boolean = true,
    val canApplyHotReload: Boolean = true,
)
