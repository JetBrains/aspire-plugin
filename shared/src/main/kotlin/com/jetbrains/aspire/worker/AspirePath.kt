package com.jetbrains.aspire.worker

import kotlinx.serialization.Serializable
import org.jetbrains.annotations.ApiStatus

@ApiStatus.Internal
@Serializable
@JvmInline
value class AspirePath(val value: String) {
    val fileName: String
        get() = value.substringAfterLast('/').substringAfterLast('\\')
}
