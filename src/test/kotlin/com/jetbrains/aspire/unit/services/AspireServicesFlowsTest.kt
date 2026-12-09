package com.jetbrains.aspire.unit.services

import com.jetbrains.aspire.services.AspireServicesFlows
import com.jetbrains.aspire.worker.AspireAppHostData
import com.jetbrains.aspire.worker.AspireAppHostId
import com.jetbrains.aspire.worker.AspireAppHostModel
import com.jetbrains.aspire.worker.AspireAppHostStatus
import com.jetbrains.aspire.worker.AspireLogEvent
import com.jetbrains.aspire.worker.AspireResourceData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class AspireServicesFlowsTest {
    @Test
    fun `app hosts contain the data of each AppHost`() = runTest {
        val first = TestAspireAppHostModel("first")
        val second = TestAspireAppHostModel("second")
        val appHosts = MutableStateFlow<List<AspireAppHostModel>>(listOf(first, second))
        val flows = AspireServicesFlows(appHosts)
        var result = emptyList<AspireAppHostData>()

        backgroundScope.launch { flows.appHosts().collect { result = it } }
        runCurrent()

        assertEquals(listOf(first.data.value, second.data.value), result)
    }

    @Test
    fun `app hosts are updated when the data of an AppHost changes`() = runTest {
        val appHost = TestAspireAppHostModel()
        val appHosts = MutableStateFlow<List<AspireAppHostModel>>(listOf(appHost))
        val flows = AspireServicesFlows(appHosts)
        var result = emptyList<AspireAppHostData>()
        backgroundScope.launch { flows.appHosts().collect { result = it } }
        runCurrent()

        appHost.setStatus(AspireAppHostStatus.Started)
        runCurrent()

        assertEquals(listOf(AspireAppHostStatus.Started), result.map { it.status })
    }

    @Test
    fun `app hosts are updated when an AppHost is added`() = runTest {
        val first = TestAspireAppHostModel("first")
        val second = TestAspireAppHostModel("second")
        val appHosts = MutableStateFlow<List<AspireAppHostModel>>(listOf(first))
        val flows = AspireServicesFlows(appHosts)
        var result = emptyList<AspireAppHostData>()
        backgroundScope.launch { flows.appHosts().collect { result = it } }
        runCurrent()

        appHosts.value = listOf(first, second)
        runCurrent()

        assertEquals(listOf(first.id, second.id), result.map { it.id })
    }

    @Test
    fun `app hosts are empty when the last AppHost is removed`() = runTest {
        val appHost = TestAspireAppHostModel()
        val appHosts = MutableStateFlow<List<AspireAppHostModel>>(listOf(appHost))
        val flows = AspireServicesFlows(appHosts)
        var result = emptyList<AspireAppHostData>()
        backgroundScope.launch { flows.appHosts().collect { result = it } }
        runCurrent()

        appHosts.value = emptyList()
        runCurrent()

        assertEquals(emptyList(), result)
    }

    @Test
    fun `resources contain the data of each resource of the AppHost`() = runTest {
        val parent = TestAspireResourceModel("parent")
        val child = TestAspireResourceModel("child", parentName = "parent")
        val appHost = TestAspireAppHostModel(resources = listOf(parent, child))
        val appHosts = MutableStateFlow<List<AspireAppHostModel>>(listOf(appHost))
        val flows = AspireServicesFlows(appHosts)
        var result = emptyList<AspireResourceData>()

        backgroundScope.launch { flows.resources(appHost.id).collect { result = it } }
        runCurrent()

        assertEquals(listOf(parent.data.value, child.data.value), result)
    }

    @Test
    fun `resources are updated when the data of a resource changes`() = runTest {
        val resource = TestAspireResourceModel("resource")
        val appHost = TestAspireAppHostModel(resources = listOf(resource))
        val appHosts = MutableStateFlow<List<AspireAppHostModel>>(listOf(appHost))
        val flows = AspireServicesFlows(appHosts)
        var result = emptyList<AspireResourceData>()
        backgroundScope.launch { flows.resources(appHost.id).collect { result = it } }
        runCurrent()

        resource.setHidden(true)
        runCurrent()

        assertEquals(listOf(true), result.map { it.isHidden })
    }

    @Test
    fun `resources are updated when a resource is added`() = runTest {
        val first = TestAspireResourceModel("first")
        val second = TestAspireResourceModel("second")
        val appHost = TestAspireAppHostModel(resources = listOf(first))
        val appHosts = MutableStateFlow<List<AspireAppHostModel>>(listOf(appHost))
        val flows = AspireServicesFlows(appHosts)
        var result = emptyList<AspireResourceData>()
        backgroundScope.launch { flows.resources(appHost.id).collect { result = it } }
        runCurrent()

        appHost.resources.value = listOf(first, second)
        runCurrent()

        assertEquals(listOf("first", "second"), result.map { it.name })
    }

    @Test
    fun `resources are empty when the last resource is removed`() = runTest {
        val resource = TestAspireResourceModel("resource")
        val appHost = TestAspireAppHostModel(resources = listOf(resource))
        val appHosts = MutableStateFlow<List<AspireAppHostModel>>(listOf(appHost))
        val flows = AspireServicesFlows(appHosts)
        var result = emptyList<AspireResourceData>()
        backgroundScope.launch { flows.resources(appHost.id).collect { result = it } }
        runCurrent()

        appHost.resources.value = emptyList()
        runCurrent()

        assertEquals(emptyList(), result)
    }

    @Test
    fun `resources of a missing AppHost are empty`() = runTest {
        val appHosts = MutableStateFlow<List<AspireAppHostModel>>(emptyList())
        val flows = AspireServicesFlows(appHosts)
        val missingAppHostId = AspireAppHostId("missing")
        var result: List<AspireResourceData>? = null

        backgroundScope.launch { flows.resources(missingAppHostId).collect { result = it } }
        runCurrent()

        assertEquals(emptyList(), result)
    }

    @Test
    fun `resources are published when the AppHost appears`() = runTest {
        val resource = TestAspireResourceModel("resource")
        val appHost = TestAspireAppHostModel(resources = listOf(resource))
        val appHosts = MutableStateFlow<List<AspireAppHostModel>>(emptyList())
        val flows = AspireServicesFlows(appHosts)
        var result = emptyList<AspireResourceData>()
        backgroundScope.launch { flows.resources(appHost.id).collect { result = it } }
        runCurrent()

        appHosts.value = listOf(appHost)
        runCurrent()

        assertEquals(listOf(resource.data.value), result)
    }

    @Test
    fun `AppHost log contains the events of the AppHost`() = runTest {
        val appHost = TestAspireAppHostModel()
        val appHosts = MutableStateFlow<List<AspireAppHostModel>>(listOf(appHost))
        val flows = AspireServicesFlows(appHosts)
        val entry = AspireLogEvent.Entry("text", isStdErr = false)
        val result = mutableListOf<AspireLogEvent>()
        backgroundScope.launch { flows.appHostLogs(appHost.id).collect { result.add(it) } }
        runCurrent()

        appHost.logFlow.emit(AspireLogEvent.Started)
        appHost.logFlow.emit(entry)
        runCurrent()

        assertEquals(listOf(AspireLogEvent.Started, entry), result)
    }

    @Test
    fun `AppHost log waits for the AppHost to appear`() = runTest {
        val appHost = TestAspireAppHostModel()
        val appHosts = MutableStateFlow<List<AspireAppHostModel>>(emptyList())
        val flows = AspireServicesFlows(appHosts)
        val result = mutableListOf<AspireLogEvent>()
        backgroundScope.launch { flows.appHostLogs(appHost.id).collect { result.add(it) } }
        runCurrent()

        appHosts.value = listOf(appHost)
        runCurrent()
        appHost.logFlow.emit(AspireLogEvent.Started)
        runCurrent()

        assertEquals(listOf<AspireLogEvent>(AspireLogEvent.Started), result)
    }

    @Test
    fun `resource log contains the events of the resource`() = runTest {
        val resource = TestAspireResourceModel("resource")
        val appHost = TestAspireAppHostModel(resources = listOf(resource))
        val appHosts = MutableStateFlow<List<AspireAppHostModel>>(listOf(appHost))
        val flows = AspireServicesFlows(appHosts)
        val entry = AspireLogEvent.Entry("text", isStdErr = true)
        val result = mutableListOf<AspireLogEvent>()
        backgroundScope.launch { flows.resourceLogs(resource.id).collect { result.add(it) } }
        runCurrent()

        resource.logFlow.emit(AspireLogEvent.Started)
        resource.logFlow.emit(entry)
        runCurrent()

        assertEquals(listOf(AspireLogEvent.Started, entry), result)
    }

    @Test
    fun `resource log waits for the resource to appear`() = runTest {
        val resource = TestAspireResourceModel("resource")
        val appHost = TestAspireAppHostModel()
        val appHosts = MutableStateFlow<List<AspireAppHostModel>>(listOf(appHost))
        val flows = AspireServicesFlows(appHosts)
        val result = mutableListOf<AspireLogEvent>()
        backgroundScope.launch { flows.resourceLogs(resource.id).collect { result.add(it) } }
        runCurrent()

        appHost.resources.value = listOf(resource)
        runCurrent()
        resource.logFlow.emit(AspireLogEvent.Started)
        runCurrent()

        assertEquals(listOf<AspireLogEvent>(AspireLogEvent.Started), result)
    }

    @Test
    fun `resource log switches to a new resource with the same id`() = runTest {
        val oldResource = TestAspireResourceModel("resource")
        val newResource = TestAspireResourceModel("resource")
        val appHost = TestAspireAppHostModel(resources = listOf(oldResource))
        val appHosts = MutableStateFlow<List<AspireAppHostModel>>(listOf(appHost))
        val flows = AspireServicesFlows(appHosts)
        val oldEntry = AspireLogEvent.Entry("old", isStdErr = false)
        val newEntry = AspireLogEvent.Entry("new", isStdErr = false)
        val result = mutableListOf<AspireLogEvent>()
        backgroundScope.launch { flows.resourceLogs(oldResource.id).collect { result.add(it) } }
        runCurrent()

        appHost.resources.value = emptyList()
        runCurrent()
        appHost.resources.value = listOf(newResource)
        runCurrent()
        oldResource.logFlow.emit(oldEntry)
        newResource.logFlow.emit(AspireLogEvent.Started)
        newResource.logFlow.emit(newEntry)
        runCurrent()

        assertEquals(listOf(AspireLogEvent.Started, newEntry), result)
    }
}
