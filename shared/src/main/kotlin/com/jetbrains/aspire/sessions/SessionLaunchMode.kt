package com.jetbrains.aspire.sessions

import kotlinx.serialization.Serializable
import org.jetbrains.annotations.ApiStatus

/** How the IDE should launch a project resource the next time the AppHost asks to start it. */
@ApiStatus.Internal
@Serializable
enum class SessionLaunchMode {
    RUN,
    DEBUG
}
