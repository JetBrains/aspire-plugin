package com.jetbrains.aspire.rider.actions.dashboard

import com.intellij.openapi.components.Service
import com.intellij.openapi.components.serviceAsync
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity
import com.intellij.platform.eel.provider.getEelDescriptor
import com.jetbrains.aspire.actions.AspireProjectActionData
import com.jetbrains.aspire.actions.AspireProjectActionDataApi
import com.jetbrains.aspire.actions.AspireProjectFileResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Keeps the action data of the AppHosts and project resources on the frontend.
 *
 * [AspireProjectActionUiDataRule] is synchronous. It cannot call the suspend function of [AspireProjectActionDataApi].
 * For this reason, this service collects [AspireProjectActionDataApi.getProjectActionData].
 * The service keeps a lookup of the last value of the flow.
 * The lookup converts the paths one time for each value, not for each action update.
 * [StartupActivity] creates the service when the project opens. Then the data is ready before the first action update.
 *
 * The lookup is `null` in these conditions:
 * - Before the service gets the first value with data.
 * - After the collection stops.
 * - In Split Mode, because the frontend does not have the API yet.
 */
@Suppress("UnstableApiUsage")
@Service(Service.Level.PROJECT)
internal class AspireProjectActionDataMirror(private val project: Project, cs: CoroutineScope) {
    private val currentLookup = MutableStateFlow<AspireProjectActionDataLookup?>(null)

    /**
     * The lookup of the current action data, or `null` if there are no AppHosts and no project resources.
     */
    val lookup: AspireProjectActionDataLookup?
        get() = currentLookup.value

    init {
        cs.launch {
            val api = AspireProjectActionDataApi.getInstanceOrNull() ?: return@launch
            val eelDescriptor = project.getEelDescriptor()
            val projectFileResolver = AspireProjectFileResolver.getInstanceOrNull()
            try {
                api.getProjectActionData(project).collect { data ->
                    currentLookup.value =
                        if (data == AspireProjectActionData.EMPTY) null
                        else AspireProjectActionDataLookup(data, eelDescriptor, projectFileResolver)
                }
            } finally {
                currentLookup.value = null
            }
        }
    }

    internal class StartupActivity : ProjectActivity {
        override suspend fun execute(project: Project) {
            project.serviceAsync<AspireProjectActionDataMirror>()
        }
    }
}
