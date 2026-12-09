package com.jetbrains.aspire.resources

import com.jetbrains.aspire.worker.AspireLogEvent
import kotlinx.coroutines.flow.Flow
import org.jetbrains.annotations.ApiStatus

@ApiStatus.Internal
interface AspireResourceClient : AspireResourceWatcher, AspireResourceLogWatcher, AspireResourceCommandExecutor {
    fun shutdown()
}

@ApiStatus.Internal
interface AspireResourceWatcher {
    fun watchResources(): Flow<AspireResourceUpdate>
}

@ApiStatus.Internal
interface AspireResourceLogWatcher {
    fun watchResourceConsoleLogs(resourceName: String): Flow<List<AspireLogEvent.Entry>>
}

@ApiStatus.Internal
interface AspireResourceCommandExecutor {
    suspend fun executeResourceCommand(request: AspireResourceCommandRequest): AspireResourceCommandResponse
}
