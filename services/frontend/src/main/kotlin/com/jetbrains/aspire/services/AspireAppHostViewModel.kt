@file:Suppress("UnstableApiUsage")

package com.jetbrains.aspire.services

import com.intellij.execution.process.ProcessOutputTypes
import com.intellij.execution.services.ServiceEventListener
import com.intellij.execution.services.ServiceViewDescriptor
import com.intellij.execution.services.ServiceViewManager
import com.intellij.execution.services.ServiceViewProvidingContributor
import com.intellij.openapi.Disposable
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.diagnostic.trace
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.platform.util.coroutines.childScope
import com.intellij.terminal.TerminalExecutionConsoleBuilder
import com.jetbrains.aspire.worker.AspireAppHostData
import com.jetbrains.aspire.worker.AspireAppHostId
import com.jetbrains.aspire.worker.AspireAppHostStatus
import com.jetbrains.aspire.worker.AspireLogEvent
import com.jetbrains.aspire.worker.AspireResourceData
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.jetbrains.annotations.ApiStatus
import javax.swing.JComponent

@ApiStatus.Internal
class AspireAppHostViewModel(
    private val project: Project,
    parentCs: CoroutineScope,
    private val api: AspireServicesApi,
    initialData: AspireAppHostData,
    allAppHosts: StateFlow<List<AspireAppHostData>>
) : ServiceViewProvidingContributor<AspireResourceViewModel, AspireAppHostViewModel>, Disposable {
    companion object {
        private val LOG = logger<AspireAppHostViewModel>()

        internal fun createUiState(status: AspireAppHostStatus, consoleComponent: JComponent): AppHostUiState =
            when (status) {
                AspireAppHostStatus.Inactive -> AppHostUiState.Initial
                AspireAppHostStatus.Started -> AppHostUiState.Active(consoleComponent)
                AspireAppHostStatus.Stopped -> AppHostUiState.Inactive(consoleComponent)
            }
    }

    private val cs: CoroutineScope = parentCs.childScope("Aspire AppHost VM")

    private val descriptor by lazy { AspireAppHostServiceViewDescriptor(this) }

    val id: AspireAppHostId = initialData.id
    val displayName: String = initialData.name
    val appHostData: StateFlow<AspireAppHostData> =
        allAppHosts
            .mapNotNull { appHosts -> appHosts.firstOrNull { it.id == id } }
            .stateIn(cs, SharingStarted.Eagerly, initialData)

    private val logProcessHandler = LogProcessHandler()
    private val logConsole = TerminalExecutionConsoleBuilder(project)
        .convertLfToCrlfForProcessWithoutPty(true)
        .build()
        .apply { attachToProcess(logProcessHandler) }
        .also { Disposer.register(this, it) }

    internal val uiState: StateFlow<AppHostUiState> = appHostData
        .map { data -> createUiState(data.status, logConsole.component) }
        .stateIn(cs, SharingStarted.Eagerly, AppHostUiState.Initial)

    private val allResources: StateFlow<List<AspireResourceData>> =
        flow {
            val resources = api.getResources(project, id)
            emitAll(resources)
        }.stateIn(cs, SharingStarted.Eagerly, emptyList())

    private val rootResourceViewModels: StateFlow<List<AspireResourceViewModel>> =
        allResources.childResourceViewModels(null, project, cs, this, api)

    init {
        logProcessHandler.startNotify()

        cs.launch {
            api.getAppHostLogs(project, id).collect { event ->
                when (event) {
                    AspireLogEvent.Started -> logConsole.clear()
                    is AspireLogEvent.Entry -> {
                        val outputType = if (event.isStdErr) ProcessOutputTypes.STDERR else ProcessOutputTypes.STDOUT
                        logProcessHandler.notifyTextAvailable(event.text, outputType)
                    }
                }
            }
        }

        cs.launch {
            var wasActive = false
            uiState.collect { state ->
                val isActive = state is AppHostUiState.Active
                if (isActive && !wasActive) selectAppHost()
                wasActive = isActive
                sendServiceChangedEvent()
            }
        }

        cs.launch {
            rootResourceViewModels
                .drop(1)
                .collect {
                    sendServiceChildrenChangedEvent()
                    expand()
                }
        }
    }

    override fun getViewDescriptor(project: Project): ServiceViewDescriptor = descriptor

    override fun asService(): AspireAppHostViewModel = this

    override fun getServiceDescriptor(
        project: Project,
        resourceViewModel: AspireResourceViewModel
    ) = resourceViewModel.getViewDescriptor(project)

    override fun getServices(project: Project) = rootResourceViewModels.value

    private fun selectAppHost() {
        ServiceViewManager
            .getInstance(project)
            .select(this, AspireMainServiceViewContributor::class.java, true, true)
    }

    private fun expand() {
        ServiceViewManager
            .getInstance(project)
            .expand(this, AspireMainServiceViewContributor::class.java)
    }

    private fun sendServiceChangedEvent() {
        val event = ServiceEventListener.ServiceEvent.createEvent(
            ServiceEventListener.EventType.SERVICE_CHANGED,
            this,
            AspireMainServiceViewContributor::class.java
        )
        project.messageBus.syncPublisher(ServiceEventListener.TOPIC).handle(event)
    }

    private fun sendServiceChildrenChangedEvent() {
        val event = ServiceEventListener.ServiceEvent.createEvent(
            ServiceEventListener.EventType.SERVICE_CHILDREN_CHANGED,
            this,
            AspireMainServiceViewContributor::class.java
        )
        project.messageBus.syncPublisher(ServiceEventListener.TOPIC).handle(event)
    }

    override fun dispose() {
        LOG.trace { "Disposing AspireAppHost VM for project: ${id.value}" }
        cs.cancel()
    }
}
