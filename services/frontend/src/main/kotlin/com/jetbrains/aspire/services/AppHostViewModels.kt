package com.jetbrains.aspire.services

import com.intellij.openapi.Disposable
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.diagnostic.trace
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.jetbrains.aspire.worker.AspireAppHostData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import org.jetbrains.annotations.ApiStatus

private val LOG = logger<AspireAppHostViewModel>()

@ApiStatus.Internal
fun StateFlow<List<AspireAppHostData>>.appHostViewModels(
    project: Project,
    cs: CoroutineScope,
    parent: Disposable,
    api: AspireServicesApi,
): StateFlow<List<AspireAppHostViewModel>> {
    val allAppHosts = this
    return allAppHosts
        .runningFold(emptyList<AspireAppHostViewModel>()) { currentViewModels, newAppHosts ->
            val currentIds = currentViewModels.associateBy { it.id }
            val newIds = newAppHosts.map { it.id }.toSet()

            buildList {
                for (viewModel in currentViewModels) {
                    if (viewModel.id in newIds) {
                        LOG.trace { "AppHost ViewModel for ${viewModel.id.value} already exists" }
                        add(viewModel)
                    }
                }

                for (newAppHost in newAppHosts) {
                    if (newAppHost.id !in currentIds) {
                        val appHostVM = createAppHostViewModel(newAppHost, allAppHosts, project, cs, parent, api)
                        if (appHostVM != null) {
                            add(appHostVM)
                        }
                    }
                }
            }.sortedBy { it.displayName }
        }
        .stateIn(cs, SharingStarted.Eagerly, emptyList())
}

private fun createAppHostViewModel(
    appHost: AspireAppHostData,
    allAppHosts: StateFlow<List<AspireAppHostData>>,
    project: Project,
    cs: CoroutineScope,
    parent: Disposable,
    api: AspireServicesApi,
): AspireAppHostViewModel? {
    LOG.trace { "Creating new AppHost ViewModel for ${appHost.id.value}" }
    val appHostVM = AspireAppHostViewModel(project, cs, api, appHost, allAppHosts)
    return if (Disposer.tryRegister(parent, appHostVM)) appHostVM else null
}