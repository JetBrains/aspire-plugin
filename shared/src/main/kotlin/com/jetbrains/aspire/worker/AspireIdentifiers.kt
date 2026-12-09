package com.jetbrains.aspire.worker

import kotlinx.serialization.Serializable
import org.jetbrains.annotations.ApiStatus

@ApiStatus.Internal
@Serializable
@JvmInline
value class AspireAppHostId(val value: String)

@ApiStatus.Internal
@Serializable
data class AspireResourceId(val appHostId: AspireAppHostId, val resourceName: String)
