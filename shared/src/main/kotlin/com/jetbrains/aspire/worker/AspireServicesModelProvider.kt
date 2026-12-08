package com.jetbrains.aspire.worker

import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.annotations.ApiStatus

@ApiStatus.Internal
interface AspireServicesModelProvider {
    val appHosts: StateFlow<List<AspireAppHostModel>>
}
