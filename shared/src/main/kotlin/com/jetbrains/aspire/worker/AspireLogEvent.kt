package com.jetbrains.aspire.worker

import kotlinx.serialization.Serializable
import org.jetbrains.annotations.ApiStatus

@ApiStatus.Internal
@Serializable
sealed interface AspireLogEvent {
    /** A new run has started: the log of the previous run no longer applies. */
    @Serializable
    data object Started : AspireLogEvent

    /** A log entry of the current run. */
    @Serializable
    data class Entry(val text: String, val isStdErr: Boolean) : AspireLogEvent
}
