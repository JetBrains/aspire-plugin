package com.jetbrains.aspire.unit.services

import com.jetbrains.aspire.worker.AspireAppHostData
import com.jetbrains.aspire.worker.AspireAppHostId
import com.jetbrains.aspire.worker.AspireAppHostStatus

internal fun testAspireAppHostData(
    appHostId: String,
    name: String = appHostId,
): AspireAppHostData =
    AspireAppHostData(
        id = AspireAppHostId(appHostId),
        name = name,
        status = AspireAppHostStatus.Inactive,
        dashboardUrl = null,
    )