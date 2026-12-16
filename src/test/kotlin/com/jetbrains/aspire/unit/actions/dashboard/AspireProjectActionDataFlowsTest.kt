package com.jetbrains.aspire.unit.actions.dashboard

import com.jetbrains.aspire.actions.AspireProjectActionData
import com.jetbrains.aspire.rider.actions.dashboard.AspireProjectActionDataFlows
import com.jetbrains.aspire.unit.services.TestAspireAppHostModel
import com.jetbrains.aspire.unit.services.TestAspireResourceModel
import com.jetbrains.aspire.util.AspirePathDto
import com.jetbrains.aspire.worker.AspireAppHostModel
import com.jetbrains.aspire.worker.AspireAppHostStatus
import com.jetbrains.aspire.worker.AspireResourceModel
import com.jetbrains.aspire.worker.ResourceKind
import com.jetbrains.aspire.worker.ResourceState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.io.path.Path
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class AspireProjectActionDataFlowsTest {
    private val appHostPath = Path("").toAbsolutePath().resolve("AppHost/AppHost.csproj")
    private val apiPath = Path("").toAbsolutePath().resolve("Api/Api.csproj")
    private val webPath = Path("").toAbsolutePath().resolve("Web/Web.csproj")
    private val appHostKey = AspirePathDto.create(appHostPath)
    private val apiKey = AspirePathDto.create(apiPath)
    private val webKey = AspirePathDto.create(webPath)

    @Test
    fun `app hosts are indexed by the absolute path of their project file`() = runTest {
        val appHost = TestAspireAppHostModel(appHostPath = appHostPath)
        val appHosts = appHostsFlow(appHost)
        val flows = AspireProjectActionDataFlows(appHosts)
        val expected = mapOf(appHostKey to appHost.data.value)
        var result = AspireProjectActionData.EMPTY

        backgroundScope.launch { flows.projectActionData().collect { result = it } }
        runCurrent()

        assertEquals(expected, result.appHosts)
    }

    @Test
    fun `project resources are indexed by the absolute path of their project file`() = runTest {
        val resource = projectResource("api", apiPath.toString())
        val resources = listOf<AspireResourceModel>(resource)
        val appHost = TestAspireAppHostModel(resources = resources)
        val appHosts = appHostsFlow(appHost)
        val flows = AspireProjectActionDataFlows(appHosts)
        val expected = mapOf(apiKey to resource.data.value)
        var result = AspireProjectActionData.EMPTY

        backgroundScope.launch { flows.projectActionData().collect { result = it } }
        runCurrent()

        assertEquals(expected, result.resources)
    }

    @Test
    fun `resources that are not projects are skipped`() = runTest {
        val resource = TestAspireResourceModel("cache", kind = ResourceKind.Container, projectPath = apiPath.toString())
        val resources = listOf<AspireResourceModel>(resource)
        val appHost = TestAspireAppHostModel(resources = resources)
        val appHosts = appHostsFlow(appHost)
        val flows = AspireProjectActionDataFlows(appHosts)
        var result = AspireProjectActionData.EMPTY

        backgroundScope.launch { flows.projectActionData().collect { result = it } }
        runCurrent()

        assertEquals(emptyMap(), result.resources)
    }

    @Test
    fun `the first resource with a project file path wins`() = runTest {
        val first = projectResource("first", apiPath.toString())
        val second = projectResource("second", apiPath.toString())
        val resources = listOf<AspireResourceModel>(first, second)
        val appHost = TestAspireAppHostModel(resources = resources)
        val appHosts = appHostsFlow(appHost)
        val flows = AspireProjectActionDataFlows(appHosts)
        var result = AspireProjectActionData.EMPTY

        backgroundScope.launch { flows.projectActionData().collect { result = it } }
        runCurrent()

        assertEquals("first", result.resources[apiKey]?.name)
    }

    @Test
    fun `the resource of an earlier AppHost wins`() = runTest {
        val firstResource = projectResource("first", apiPath.toString())
        val secondResource = projectResource("second", apiPath.toString())
        val firstResources = listOf<AspireResourceModel>(firstResource)
        val secondResources = listOf<AspireResourceModel>(secondResource)
        val firstAppHost = TestAspireAppHostModel("first", resources = firstResources)
        val secondAppHost = TestAspireAppHostModel("second", resources = secondResources)
        val appHosts = appHostsFlow(firstAppHost, secondAppHost)
        val flows = AspireProjectActionDataFlows(appHosts)
        var result = AspireProjectActionData.EMPTY

        backgroundScope.launch { flows.projectActionData().collect { result = it } }
        runCurrent()

        assertEquals("first", result.resources[apiKey]?.name)
    }

    @Test
    fun `data is updated when the data of an AppHost changes`() = runTest {
        val appHost = TestAspireAppHostModel(appHostPath = appHostPath)
        val appHosts = appHostsFlow(appHost)
        val flows = AspireProjectActionDataFlows(appHosts)
        var result = AspireProjectActionData.EMPTY
        backgroundScope.launch { flows.projectActionData().collect { result = it } }
        runCurrent()

        appHost.setStatus(AspireAppHostStatus.Started)
        runCurrent()

        assertEquals(AspireAppHostStatus.Started, result.appHosts[appHostKey]?.status)
    }

    @Test
    fun `data is updated when the data of a resource changes`() = runTest {
        val resource = projectResource("api", apiPath.toString())
        val resources = listOf<AspireResourceModel>(resource)
        val appHost = TestAspireAppHostModel(resources = resources)
        val appHosts = appHostsFlow(appHost)
        val flows = AspireProjectActionDataFlows(appHosts)
        var result = AspireProjectActionData.EMPTY
        backgroundScope.launch { flows.projectActionData().collect { result = it } }
        runCurrent()

        resource.data.value = resource.data.value.copy(state = ResourceState.Running)
        runCurrent()

        assertEquals(ResourceState.Running, result.resources[apiKey]?.state)
    }

    @Test
    fun `data is updated when a resource is added`() = runTest {
        val resource = projectResource("api", apiPath.toString())
        val appHost = TestAspireAppHostModel()
        val appHosts = appHostsFlow(appHost)
        val flows = AspireProjectActionDataFlows(appHosts)
        var result = AspireProjectActionData.EMPTY
        backgroundScope.launch { flows.projectActionData().collect { result = it } }
        runCurrent()

        appHost.resources.value = listOf(resource)
        runCurrent()

        assertEquals("api", result.resources[apiKey]?.name)
    }

    @Test
    fun `data is updated when an AppHost is added`() = runTest {
        val first = TestAspireAppHostModel("first")
        val second = TestAspireAppHostModel("second", appHostPath = appHostPath)
        val appHosts = appHostsFlow(first)
        val flows = AspireProjectActionDataFlows(appHosts)
        var result = AspireProjectActionData.EMPTY
        backgroundScope.launch { flows.projectActionData().collect { result = it } }
        runCurrent()

        appHosts.value = listOf(first, second)
        runCurrent()

        assertEquals(second.data.value, result.appHosts[appHostKey])
    }

    @Test
    fun `a relative AppHost project file path becomes absolute`() = runTest {
        val relativePath = Path("AppHost.csproj")
        val appHost = TestAspireAppHostModel(appHostPath = relativePath)
        val appHosts = appHostsFlow(appHost)
        val flows = AspireProjectActionDataFlows(appHosts)
        val expectedKey = AspirePathDto.create(relativePath.toAbsolutePath())
        val expectedKeys = setOf(expectedKey)
        var result = AspireProjectActionData.EMPTY

        backgroundScope.launch { flows.projectActionData().collect { result = it } }
        runCurrent()

        assertEquals(expectedKeys, result.appHosts.keys)
    }

    @Test
    fun `a relative resource project file path becomes absolute`() = runTest {
        val relativePath = Path("Api.csproj")
        val resource = projectResource("api", relativePath.toString())
        val resources = listOf<AspireResourceModel>(resource)
        val appHost = TestAspireAppHostModel(resources = resources)
        val appHosts = appHostsFlow(appHost)
        val flows = AspireProjectActionDataFlows(appHosts)
        val expectedKey = AspirePathDto.create(relativePath.toAbsolutePath())
        val expectedKeys = setOf(expectedKey)
        var result = AspireProjectActionData.EMPTY

        backgroundScope.launch { flows.projectActionData().collect { result = it } }
        runCurrent()

        assertEquals(expectedKeys, result.resources.keys)
    }

    @Test
    fun `the earlier AppHost wins if several AppHosts have the same project file`() = runTest {
        val first = TestAspireAppHostModel("first", appHostPath = appHostPath)
        val second = TestAspireAppHostModel("second", appHostPath = appHostPath)
        val appHosts = appHostsFlow(first, second)
        val flows = AspireProjectActionDataFlows(appHosts)
        var result = AspireProjectActionData.EMPTY

        backgroundScope.launch { flows.projectActionData().collect { result = it } }
        runCurrent()

        assertEquals("first", result.appHosts[appHostKey]?.name)
    }

    @Test
    fun `an earlier resource wins when it gets the project file path later`() = runTest {
        val first = TestAspireResourceModel("first", kind = ResourceKind.Project)
        val second = projectResource("second", apiPath.toString())
        val resources = listOf<AspireResourceModel>(first, second)
        val appHost = TestAspireAppHostModel(resources = resources)
        val appHosts = appHostsFlow(appHost)
        val flows = AspireProjectActionDataFlows(appHosts)
        var result = AspireProjectActionData.EMPTY
        backgroundScope.launch { flows.projectActionData().collect { result = it } }
        runCurrent()

        first.setProjectPath(apiPath.toString())
        runCurrent()

        assertEquals("first", result.resources[apiKey]?.name)
    }

    @Test
    fun `the next resource with the same project file path wins when the first one is removed`() = runTest {
        val first = projectResource("first", apiPath.toString())
        val second = projectResource("second", apiPath.toString())
        val resources = listOf<AspireResourceModel>(first, second)
        val appHost = TestAspireAppHostModel(resources = resources)
        val appHosts = appHostsFlow(appHost)
        val flows = AspireProjectActionDataFlows(appHosts)
        var result = AspireProjectActionData.EMPTY
        backgroundScope.launch { flows.projectActionData().collect { result = it } }
        runCurrent()

        appHost.resources.value = listOf(second)
        runCurrent()

        assertEquals("second", result.resources[apiKey]?.name)
    }

    @Test
    fun `a resource moves to its new project file path`() = runTest {
        val resource = projectResource("api", apiPath.toString())
        val resources = listOf<AspireResourceModel>(resource)
        val appHost = TestAspireAppHostModel(resources = resources)
        val appHosts = appHostsFlow(appHost)
        val flows = AspireProjectActionDataFlows(appHosts)
        val expectedKeys = setOf(webKey)
        var result = AspireProjectActionData.EMPTY
        backgroundScope.launch { flows.projectActionData().collect { result = it } }
        runCurrent()

        resource.setProjectPath(webPath.toString())
        runCurrent()

        assertEquals(expectedKeys, result.resources.keys)
    }

    @Test
    fun `changes of resources that are not projects do not produce snapshots`() = runTest {
        val resource = TestAspireResourceModel("cache", kind = ResourceKind.Container)
        val resources = listOf<AspireResourceModel>(resource)
        val appHost = TestAspireAppHostModel(resources = resources)
        val appHosts = appHostsFlow(appHost)
        val flows = AspireProjectActionDataFlows(appHosts)
        var emissions = 0
        backgroundScope.launch { flows.projectActionData().collect { emissions++ } }
        runCurrent()

        resource.data.value = resource.data.value.copy(state = ResourceState.Running)
        runCurrent()

        assertEquals(1, emissions)
    }

    @Test
    fun `data is empty when the last AppHost is removed`() = runTest {
        val resource = projectResource("api", apiPath.toString())
        val resources = listOf<AspireResourceModel>(resource)
        val appHost = TestAspireAppHostModel(resources = resources)
        val appHosts = appHostsFlow(appHost)
        val flows = AspireProjectActionDataFlows(appHosts)
        var result = AspireProjectActionData.EMPTY
        backgroundScope.launch { flows.projectActionData().collect { result = it } }
        runCurrent()

        appHosts.value = emptyList()
        runCurrent()

        assertEquals(AspireProjectActionData.EMPTY, result)
    }

    @Test
    fun `a resource is removed from the data when its project file path disappears`() = runTest {
        val resource = projectResource("api", apiPath.toString())
        val resources = listOf<AspireResourceModel>(resource)
        val appHost = TestAspireAppHostModel(resources = resources)
        val appHosts = appHostsFlow(appHost)
        val flows = AspireProjectActionDataFlows(appHosts)
        var result = AspireProjectActionData.EMPTY
        backgroundScope.launch { flows.projectActionData().collect { result = it } }
        runCurrent()

        resource.data.value = resource.data.value.copy(projectPath = null)
        runCurrent()

        assertNull(result.resources[apiKey])
    }

    private fun appHostsFlow(vararg appHosts: AspireAppHostModel): MutableStateFlow<List<AspireAppHostModel>> {
        val appHostList = appHosts.toList()
        return MutableStateFlow(appHostList)
    }

    private fun projectResource(name: String, projectPath: String): TestAspireResourceModel =
        TestAspireResourceModel(name, kind = ResourceKind.Project, projectPath = projectPath)
}
