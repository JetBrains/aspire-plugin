package com.jetbrains.aspire.worker

import org.jetbrains.annotations.ApiStatus

@ApiStatus.Internal
fun AspireAppHost.toData(state: AspireAppHost.AspireAppHostState, dashboardUrl: String?): AspireAppHostData {
    val status = when (state) {
        AspireAppHost.AspireAppHostState.Inactive -> AspireAppHostStatus.Inactive
        is AspireAppHost.AspireAppHostState.Started -> AspireAppHostStatus.Started
        AspireAppHost.AspireAppHostState.Stopped -> AspireAppHostStatus.Stopped
    }

    return AspireAppHostData(id, name, status, dashboardUrl)
}
