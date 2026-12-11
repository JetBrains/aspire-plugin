@file:Suppress("UnstableApiUsage")

package com.jetbrains.aspire.services

import com.intellij.execution.services.ServiceEventListener
import com.intellij.execution.services.ServiceViewProvidingContributor
import com.intellij.openapi.Disposable
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.diagnostic.trace
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.platform.util.coroutines.childScope
import com.jetbrains.aspire.worker.AspireAppHostData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

internal class AspireWorkerViewModel(
    private val project: Project,
    parentCs: CoroutineScope,
    private val api: AspireServicesApi,
) : ServiceViewProvidingContributor<AspireAppHostViewModel, AspireWorkerViewModel>, Disposable {
    companion object {
        private val LOG = logger<AspireWorkerViewModel>()
    }

    private val cs: CoroutineScope = parentCs.childScope("Aspire Worker VM")

    private val descriptor by lazy { AspireWorkerServiceViewDescriptor() }

    private val allAppHosts: StateFlow<List<AspireAppHostData>> =
        flow {
            val appHosts = api.getAppHosts(project)
            emitAll(appHosts)
        }.stateIn(cs, SharingStarted.Eagerly, emptyList())

    private val appHostViewModels: StateFlow<List<AspireAppHostViewModel>> =
        allAppHosts.appHostViewModels(project, cs, this, api)

    init {
        cs.launch {
            appHostViewModels
                .runningFold(emptyList<AspireAppHostViewModel>() to emptyList<AspireAppHostViewModel>()) { (previousList, _), currentList ->
                    if ((previousList.isEmpty() && currentList.isNotEmpty()) || (currentList.isEmpty() && previousList.isNotEmpty())) {
                        sendResetEvent()
                    }

                    val previousIds = previousList.map { it.id }.toSet()
                    val currentIds = currentList.map { it.id }.toSet()

                    val added = currentList.filter { it.id !in previousIds }
                    val removed = previousList.filter { it.id !in currentIds }

                    LOG.trace { "ViewModel collection was changed:" }
                    LOG.trace { "Added ${added.map { it.id.value }.joinToString()}" }
                    LOG.trace { "Removed ${removed.map { it.id.value }.joinToString()}" }

                    currentList to (added + removed)
                }
                .drop(1)
                .collect { (currentList, changedViewModels) ->
                    val currentIds = currentList.map { it.id }.toSet()

                    changedViewModels.forEach { viewModel ->
                        if (viewModel.id in currentIds) {
                            sendServiceAddedEvent(viewModel)
                        } else {
                            sendServiceRemovedEvent(viewModel)
                            LOG.trace { "Disposing AppHost ViewModel for ${viewModel.id.value}" }
                            Disposer.dispose(viewModel)
                        }
                    }
                }
        }
    }

    override fun getViewDescriptor(project: Project) = descriptor

    override fun asService(): AspireWorkerViewModel = this

    override fun getServiceDescriptor(
        project: Project,
        appHostViewModel: AspireAppHostViewModel
    ) = appHostViewModel.getViewDescriptor(project)

    override fun getServices(project: Project) = appHostViewModels.value

    private fun sendResetEvent() {
        val event = ServiceEventListener.ServiceEvent.createResetEvent(
            AspireMainServiceViewContributor::class.java,
        )
        project.messageBus.syncPublisher(ServiceEventListener.TOPIC).handle(event)
    }

    private fun sendServiceAddedEvent(appHostViewModel: AspireAppHostViewModel) {
        val event = ServiceEventListener.ServiceEvent.createServiceAddedEvent(
            appHostViewModel,
            AspireMainServiceViewContributor::class.java,
            this
        )
        project.messageBus.syncPublisher(ServiceEventListener.TOPIC).handle(event)
    }

    private fun sendServiceRemovedEvent(appHostViewModel: AspireAppHostViewModel) {
        val event = ServiceEventListener.ServiceEvent.createEvent(
            ServiceEventListener.EventType.SERVICE_REMOVED,
            appHostViewModel,
            AspireMainServiceViewContributor::class.java
        )
        project.messageBus.syncPublisher(ServiceEventListener.TOPIC).handle(event)
    }

    override fun dispose() {
        LOG.trace { "Disposing AspireWorker VM" }
        cs.cancel()
    }
}
