package com.jetbrains.aspire.services

import com.jetbrains.aspire.worker.AspireAppHostData
import kotlinx.serialization.Serializable
import org.jetbrains.annotations.ApiStatus

/**
 * The state of an AppHost for the Services View.
 *
 * @property dashboardUrl the URL of the Aspire dashboard, or `null` if the dashboard is not running
 */
@ApiStatus.Internal
@Serializable
data class AspireAppHostDto(
    val data: AspireAppHostData,
    val dashboardUrl: String?,
)
