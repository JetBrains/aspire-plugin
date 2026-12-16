package com.jetbrains.aspire.actions

import com.intellij.openapi.components.serviceAsync
import com.intellij.openapi.components.serviceOrNull
import com.intellij.openapi.project.Project
import com.intellij.util.application
import kotlinx.coroutines.flow.Flow
import org.jetbrains.annotations.ApiStatus

/**
 * Gives the frontend the data of the AppHosts and project resources for the actions on Rider projects.
 *
 * The frontend calls this API, and the backend implements it.
 * The API obeys the RPC rules: it has a suspend function and a flow of a serializable result.
 * One difference is the [Project] parameter. An `@Rpc` interface uses a `ProjectId` in its place.
 * Until this change, the API is an application service, and the frontend calls it directly.
 */
@ApiStatus.Internal
interface AspireProjectActionDataApi {
    companion object {
        suspend fun getInstance(): AspireProjectActionDataApi = application.serviceAsync()

        /**
         * Returns the API if the backend modules are in the same process.
         * In Split Mode, the frontend does not have the API. This continues until the API becomes an `@Rpc` interface.
         */
        fun getInstanceOrNull(): AspireProjectActionDataApi? = application.serviceOrNull()
    }

    /**
     * Returns the action data of the [project].
     * The first value of the flow is the current state.
     * Each new value is a full snapshot that replaces the previous snapshot.
     * The flow does not create the AppHost state of the project. It sends empty data until the first AppHost appears.
     */
    suspend fun getProjectActionData(project: Project): Flow<AspireProjectActionData>
}
