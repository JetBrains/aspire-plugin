package com.jetbrains.aspire.run

import com.intellij.execution.RunManager
import com.intellij.execution.configurations.RunProfile
import org.jetbrains.annotations.ApiStatus
import java.nio.file.Path

@ApiStatus.Internal
interface AspireRunConfiguration : RunProfile {
    val appHostFile: Path?
}

/**
 * Checks whether any [AspireRunConfiguration] of this run manager targets [appHostFile].
 */
internal fun RunManager.hasConfigurationForAppHost(appHostFile: Path): Boolean {
    val normalizedAppHostFile = appHostFile.normalize()
    return allConfigurationsList.any {
        it is AspireRunConfiguration && it.appHostFile?.normalize() == normalizedAppHostFile
    }
}
