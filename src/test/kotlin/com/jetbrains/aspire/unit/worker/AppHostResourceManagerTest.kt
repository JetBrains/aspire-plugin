package com.jetbrains.aspire.unit.worker

import com.intellij.openapi.Disposable
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.util.Disposer
import com.intellij.testFramework.TestApplicationManager
import com.google.protobuf.Value
import com.jetbrains.aspire.generated.dashboard.Resource
import com.jetbrains.aspire.generated.dashboard.ResourceProperty
import com.jetbrains.aspire.resources.AspireResourceChange
import com.jetbrains.aspire.resources.AspireResourceClient
import com.jetbrains.aspire.resources.AspireResourceCommandRequest
import com.jetbrains.aspire.resources.AspireResourceUpdate
import com.jetbrains.aspire.worker.AspireAppHostId
import com.jetbrains.aspire.worker.AspireResource
import com.jetbrains.aspire.worker.ResourceListener
import com.jetbrains.aspire.worker.ResourceState
import com.jetbrains.aspire.worker.AppHostResourceManager
import com.jetbrains.aspire.grpc.toAspireResourceData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import kotlin.io.path.Path
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
internal class AppHostResourceManagerTest {
    companion object {
        private const val API_PROJECT_PATH = "/solution/Api/Api.csproj"
        private const val WEB_PROJECT_PATH = "/solution/Web/Web.csproj"
    }

    private lateinit var testRootDisposable: Disposable

    private val project get() = ProjectManager.getInstance().defaultProject

    @BeforeAll
    fun setUpApplication() {
        TestApplicationManager.getInstance()
    }

    @BeforeEach
    fun setUp() {
        testRootDisposable = Disposer.newDisposable("AppHostResourceManagerTest")
    }

    @AfterEach
    fun tearDown() {
        Disposer.dispose(testRootDisposable)
    }

    // region Resource CRUD

    @Test
    fun `initial data creates resources`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resourceListener = connectListener()

        val resource1 = buildResource("res-1", "Resource 1")
        val resource2 = buildResource("res-2", "Resource 2")
        val initialData = buildInitialData(listOf(resource1, resource2))
        client.resourceUpdates.emit(initialData)
        testScheduler.runCurrent()

        val storedResources = manager.resources.value
        assertEquals(2, storedResources.size)
        assertEquals(resource1.name, storedResources[0].resourceName)
        assertEquals(resource2.name, storedResources[1].resourceName)
        assertEquals(2, resourceListener.created.size)
    }

    @Test
    fun `upsert creates new resource`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resourceListener = connectListener()

        val resource1 = buildResource("res-1", "Resource 1")
        val update = buildUpsertUpdate(listOf(resource1))
        client.resourceUpdates.emit(update)
        testScheduler.runCurrent()

        val storedResources = manager.resources.value
        assertEquals(1, storedResources.size)
        assertEquals(resource1.name, storedResources[0].resourceName)
        assertEquals(1, resourceListener.created.size)
    }

    @Test
    fun `resource watcher is started without receiving an AppHost path`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)

        testScheduler.runCurrent()

        assertEquals(1, client.resourceWatchCalls)
    }

    @Test
    fun `upsert retains the resource data supplied by the watcher`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resource = buildResource("api", "API")
        val data = resource.toAspireResourceData(AspireAppHostId("AppHost"))
        val change = AspireResourceChange.Upsert(data)
        val changes = listOf(change)
        val update = AspireResourceUpdate.Changes(changes)

        client.resourceUpdates.emit(update)
        testScheduler.runCurrent()

        assertEquals(data.id, manager.resources.value.single().id)
        assertSame(data, manager.resources.value.single().data.value)
    }

    @Test
    fun `upsert updates existing resource state`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resourceListener = connectListener()

        val resourceName = "res-1"
        val resourceDisplayName = "Resource 1"

        val resource1 = buildResource(resourceName, resourceDisplayName, state = "Starting")
        val update1 = buildUpsertUpdate(listOf(resource1))
        client.resourceUpdates.emit(update1)
        testScheduler.runCurrent()
        assertEquals(1, resourceListener.created.size)

        val updatedResource1 = buildResource(resourceName, resourceDisplayName, state = "Running")
        val update2 = buildUpsertUpdate(listOf(updatedResource1))
        client.resourceUpdates.emit(update2)
        testScheduler.runCurrent()
        assertEquals(1, resourceListener.updated.size)

        val storedResources = manager.resources.value
        assertEquals(1, storedResources.size)
        assertEquals(resourceName, storedResources[0].resourceName)
        assertEquals(resourceDisplayName, storedResources[0].displayName)
        assertEquals("Running", storedResources[0].data.value.state?.name)
    }

    @Test
    fun `delete removes resource`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resourceListener = connectListener()

        val resourceName = "res-1"
        val resourceDisplayName = "Resource 1"

        val resource = buildResource(resourceName, resourceDisplayName)
        val update1 = buildUpsertUpdate(listOf(resource))
        client.resourceUpdates.emit(update1)
        testScheduler.runCurrent()
        assertEquals(1, manager.resources.value.size)

        val deleteUpdate = buildDeleteUpdate(listOf(resource))
        client.resourceUpdates.emit(deleteUpdate)
        testScheduler.runCurrent()

        assertEquals(0, manager.resources.value.size)
        assertEquals(1, resourceListener.deleted.size)
    }

    @Test
    fun `delete of unknown resource is no-op`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resourceListener = connectListener()

        val resource = buildResource("nonexistent", "Resource 1")
        val deleteUpdate = buildDeleteUpdate(listOf(resource))
        client.resourceUpdates.emit(deleteUpdate)
        testScheduler.runCurrent()

        assertEquals(0, manager.resources.value.size)
        assertEquals(0, resourceListener.deleted.size)
    }

    @Test
    fun `child resources are published in the flat list in arrival order`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val earlyChild = buildResource("early-child", "Early Child", parentName = "parent")
        val parent = buildResource("parent", "Parent")
        val lateChild = buildResource("late-child", "Late Child", parentName = "parent")
        val initialData = buildInitialData(listOf(earlyChild, parent))
        val lateChildUpdate = buildUpsertUpdate(listOf(lateChild))

        client.resourceUpdates.emit(initialData)
        client.resourceUpdates.emit(lateChildUpdate)
        testScheduler.runCurrent()

        val storedResources = manager.resources.value
        assertEquals(listOf(earlyChild.name, parent.name, lateChild.name), storedResources.map { it.resourceName })
        assertEquals(listOf("parent", null, "parent"), storedResources.map { it.data.value.parentName })
    }

    // endregion

    // region Hidden Resources

    @Test
    fun `hidden resource is retained with its hidden flag`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resourceListener = connectListener()

        val resource = buildResource("res-1", "Resource 1", isHidden = true)
        val update1 = buildUpsertUpdate(listOf(resource))
        client.resourceUpdates.emit(update1)
        testScheduler.runCurrent()

        val storedResource = manager.resources.value.single()
        assertEquals(resource.name, storedResource.resourceName)
        assertTrue(storedResource.data.value.isHidden)
        assertEquals(listOf(resource.name), resourceListener.created)
    }

    @Test
    fun `resource with Hidden state is retained`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resourceListener = connectListener()

        val resource = buildResource("res-1", "Resource 1", state = "Hidden")
        val update1 = buildUpsertUpdate(listOf(resource))
        client.resourceUpdates.emit(update1)
        testScheduler.runCurrent()

        val storedResource = manager.resources.value.single()
        assertEquals(ResourceState.Hidden, storedResource.data.value.state)
        assertEquals(listOf(resource.name), resourceListener.created)
    }

    @Test
    fun `existing resource becoming hidden is updated in place`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resourceListener = connectListener()

        val resourceName = "res-1"
        val resourceDisplayName = "Resource 1"

        val resource = buildResource(resourceName, resourceDisplayName)
        val update1 = buildUpsertUpdate(listOf(resource))
        client.resourceUpdates.emit(update1)
        testScheduler.runCurrent()
        assertEquals(1, manager.resources.value.size)
        val storedResource = manager.resources.value.single()

        val hiddenResource = buildResource(resourceName, resourceDisplayName, isHidden = true)
        val update2 = buildUpsertUpdate(listOf(hiddenResource))
        client.resourceUpdates.emit(update2)
        testScheduler.runCurrent()

        assertEquals(1, manager.resources.value.size)
        assertEquals(storedResource, manager.resources.value.single())
        assertTrue(storedResource.data.value.isHidden)
        assertEquals(listOf(resourceName), resourceListener.updated)
        assertTrue(resourceListener.deleted.isEmpty())
    }

    // endregion

    // region Clear All Resources

    @Test
    fun `removing the client removes all resources`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resourceListener = connectListener()

        val resource1 = buildResource("res-1", "Resource 1")
        val resource2 = buildResource("res-2", "Resource 2")
        val initialData = buildInitialData(listOf(resource1, resource2))
        client.resourceUpdates.emit(initialData)
        testScheduler.runCurrent()

        assertEquals(2, manager.resources.value.size)

        resourceClient.value = null
        testScheduler.runCurrent()

        assertEquals(0, manager.resources.value.size)
        assertEquals(2, resourceListener.deleted.size)
    }

    @Test
    fun `second initial data replaces first`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()

        val resourceName1 = "child-1"
        val resource1 = buildResource(resourceName1, "Resource 1")
        val initialData1 = buildInitialData(listOf(resource1))
        client.resourceUpdates.emit(initialData1)
        testScheduler.runCurrent()

        assertEquals(1, manager.resources.value.size)
        assertEquals(resourceName1, manager.resources.value[0].resourceName)

        val resourceName2 = "child-2"
        val resource2 = buildResource(resourceName2, "Resource 2")
        val initialData2 = buildInitialData(listOf(resource2))
        client.resourceUpdates.emit(initialData2)
        testScheduler.runCurrent()

        assertEquals(1, manager.resources.value.size)
        assertEquals(resourceName2, manager.resources.value[0].resourceName)
    }

    // endregion

    // region Project Resources

    @Test
    fun `project resource is indexed by its project path`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resource = buildResource("api", "API", projectPath = API_PROJECT_PATH)
        val update = buildUpsertUpdate(listOf(resource))

        client.resourceUpdates.emit(update)
        testScheduler.runCurrent()

        val storedResource = manager.resources.value.single()
        val expected = mapOf(Path(API_PROJECT_PATH) to listOf(storedResource))
        assertEquals(expected, manager.projectResources.value)
    }

    @Test
    fun `non-project resource with a project path is not indexed`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resource = buildResource("api", "API", resourceType = "Executable", projectPath = API_PROJECT_PATH)
        val update = buildUpsertUpdate(listOf(resource))

        client.resourceUpdates.emit(update)
        testScheduler.runCurrent()

        assertEquals(1, manager.resources.value.size)
        assertTrue(manager.projectResources.value.isEmpty())
    }

    @Test
    fun `project path change moves resource in the index`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resource = buildResource("api", "API", projectPath = API_PROJECT_PATH)
        val createUpdate = buildUpsertUpdate(listOf(resource))
        client.resourceUpdates.emit(createUpdate)
        testScheduler.runCurrent()
        val movedResource = buildResource("api", "API", projectPath = WEB_PROJECT_PATH)
        val moveUpdate = buildUpsertUpdate(listOf(movedResource))

        client.resourceUpdates.emit(moveUpdate)
        testScheduler.runCurrent()

        val storedResource = manager.resources.value.single()
        val expected = mapOf(Path(WEB_PROJECT_PATH) to listOf(storedResource))
        assertEquals(expected, manager.projectResources.value)
    }

    @Test
    fun `deleting one of the resources with the same project path keeps the other one indexed`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val firstReplica = buildResource("api-1", "API", projectPath = API_PROJECT_PATH)
        val secondReplica = buildResource("api-2", "API", projectPath = API_PROJECT_PATH)
        val createUpdate = buildUpsertUpdate(listOf(firstReplica, secondReplica))
        client.resourceUpdates.emit(createUpdate)
        testScheduler.runCurrent()
        val deleteUpdate = buildDeleteUpdate(listOf(firstReplica))

        client.resourceUpdates.emit(deleteUpdate)
        testScheduler.runCurrent()

        val storedResource = manager.resources.value.single()
        assertEquals(secondReplica.name, storedResource.resourceName)
        val expected = mapOf(Path(API_PROJECT_PATH) to listOf(storedResource))
        assertEquals(expected, manager.projectResources.value)
    }

    @Test
    fun `removing the client clears the project resource index`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resource = buildResource("api", "API", projectPath = API_PROJECT_PATH)
        val update = buildUpsertUpdate(listOf(resource))
        client.resourceUpdates.emit(update)
        testScheduler.runCurrent()

        resourceClient.value = null
        testScheduler.runCurrent()

        assertTrue(manager.projectResources.value.isEmpty())
    }

    // endregion

    // region MessageBus Events

    @Test
    fun `resourceCreated event is published`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resourceListener = connectListener()

        val resourceName = "res-1"
        val resource = buildResource(resourceName, "Resource 1")
        val update = buildUpsertUpdate(listOf(resource))
        client.resourceUpdates.emit(update)
        testScheduler.runCurrent()

        assertEquals(1, resourceListener.created.size)
        assertEquals(resourceName, resourceListener.created[0])
    }

    @Test
    fun `resourceUpdated event is published`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resourceListener = connectListener()

        val resourceName = "res-1"
        val resourceDisplayName = "Resource 1"
        val resource = buildResource(resourceName, resourceDisplayName, state = "Starting")
        val update1 = buildUpsertUpdate(listOf(resource))
        client.resourceUpdates.emit(update1)
        testScheduler.runCurrent()

        val updatedResource = buildResource(resourceName, resourceDisplayName, state = "Running")
        val update2 = buildUpsertUpdate(listOf(updatedResource))
        client.resourceUpdates.emit(update2)
        testScheduler.runCurrent()

        assertEquals(1, resourceListener.updated.size)
        assertEquals(resourceName, resourceListener.updated[0])
    }

    @Test
    fun `resourceDeleted event is published`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resourceListener = connectListener()

        val resourceName = "res-1"
        val resource = buildResource(resourceName, "Resource 1")
        val update = buildUpsertUpdate(listOf(resource))
        client.resourceUpdates.emit(update)
        testScheduler.runCurrent()

        val deleteUpdate = buildDeleteUpdate(listOf(resource))
        client.resourceUpdates.emit(deleteUpdate)
        testScheduler.runCurrent()

        assertEquals(1, resourceListener.deleted.size)
        assertEquals(resourceName, resourceListener.deleted[0])
    }

    // endregion

    // region Client Observation

    @Test
    fun `replacing the client clears old resources and watches the new client`() = runTest {
        val firstClient = MockAspireResourceClient()
        val secondClient = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(firstClient)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resourceListener = connectListener()
        val resource = buildResource("api", "API")
        val update = buildUpsertUpdate(listOf(resource))
        firstClient.resourceUpdates.emit(update)
        testScheduler.runCurrent()
        val oldResource = manager.resources.value.single()
        val oldResourceDisposable = Disposer.newCheckedDisposable(oldResource)

        resourceClient.value = secondClient
        testScheduler.runCurrent()

        assertTrue(manager.resources.value.isEmpty())
        assertTrue(oldResourceDisposable.isDisposed())
        assertEquals(listOf(resource.name), resourceListener.deleted)
        assertEquals(0, firstClient.resourceUpdates.subscriptionCount.value)
        assertEquals(1, secondClient.resourceUpdates.subscriptionCount.value)
        assertFalse(firstClient.isShutdown.value)
    }

    @Test
    fun `updates from a replaced client are ignored`() = runTest {
        val firstClient = MockAspireResourceClient()
        val secondClient = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(firstClient)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resource = buildResource("api", "API")
        val update = buildUpsertUpdate(listOf(resource))
        resourceClient.value = secondClient
        testScheduler.runCurrent()

        firstClient.resourceUpdates.emit(update)
        testScheduler.runCurrent()

        assertTrue(manager.resources.value.isEmpty())
    }

    @Test
    fun `updates from the new client create new resources`() = runTest {
        val firstClient = MockAspireResourceClient()
        val secondClient = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(firstClient)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resource = buildResource("api", "API")
        val update = buildUpsertUpdate(listOf(resource))
        firstClient.resourceUpdates.emit(update)
        testScheduler.runCurrent()
        val oldResource = manager.resources.value.single()
        resourceClient.value = secondClient
        testScheduler.runCurrent()

        secondClient.resourceUpdates.emit(update)
        testScheduler.runCurrent()

        val newResource = manager.resources.value.single()
        assertNotSame(oldResource, newResource)
        assertEquals(resource.name, newResource.resourceName)
    }

    @Test
    fun `resources use the supplied client for console logs and commands`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resource = buildResource("api", "API")
        val update = buildUpsertUpdate(listOf(resource))
        client.resourceUpdates.emit(update)
        testScheduler.runCurrent()
        val storedResource = manager.resources.value.single()
        val expectedRequest = AspireResourceCommandRequest(resource.name, storedResource.data.value.resourceType, "restart")

        storedResource.executeCommand("restart")

        assertEquals(listOf(resource.name), client.watchedResourceNames)
        assertEquals(listOf(expectedRequest), client.commandRequests)
    }

    @Test
    fun `removing the client clears resources without shutting down the client`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resourceListener = connectListener()
        val resource = buildResource("api", "API")
        val update = buildUpsertUpdate(listOf(resource))
        client.resourceUpdates.emit(update)
        testScheduler.runCurrent()
        val storedResource = manager.resources.value.single()
        val storedResourceDisposable = Disposer.newCheckedDisposable(storedResource)

        resourceClient.value = null
        testScheduler.runCurrent()

        assertTrue(manager.resources.value.isEmpty())
        assertTrue(storedResourceDisposable.isDisposed())
        assertEquals(listOf(resource.name), resourceListener.deleted)
        assertEquals(0, client.resourceUpdates.subscriptionCount.value)
        assertFalse(client.isShutdown.value)
    }

    @Test
    fun `awaiting observation shutdown waits for resource and console log subscriptions to end`() = runTest {
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient)
        testScheduler.runCurrent()
        val resourceListener = connectListener()
        val resource = buildResource("api", "API")
        val update = buildUpsertUpdate(listOf(resource))
        client.resourceUpdates.emit(update)
        testScheduler.runCurrent()
        assertEquals(1, client.consoleLogSubscriptionCount)

        resourceClient.value = null
        manager.awaitResourceObservationStopped()

        assertTrue(manager.resources.value.isEmpty())
        assertEquals(listOf(resource.name), resourceListener.deleted)
        assertEquals(0, client.resourceUpdates.subscriptionCount.value)
        assertEquals(0, client.consoleLogSubscriptionCount)
        assertFalse(client.isShutdown.value)
    }

    @Test
    fun `cancelling the parent scope cancels resource watching and clears resources`() = runTest {
        val parentJob = Job(backgroundScope.coroutineContext[Job])
        val parentCs = CoroutineScope(backgroundScope.coroutineContext + parentJob)
        val client = MockAspireResourceClient()
        val resourceClient = MutableStateFlow<AspireResourceClient?>(client)
        val manager = createResourceManager(resourceClient, parentCs = parentCs)
        testScheduler.runCurrent()
        val resourceListener = connectListener()
        val resource = buildResource("api", "API")
        val update = buildUpsertUpdate(listOf(resource))
        client.resourceUpdates.emit(update)
        testScheduler.runCurrent()
        val storedResource = manager.resources.value.single()
        val storedResourceDisposable = Disposer.newCheckedDisposable(storedResource)

        parentCs.cancel()
        testScheduler.runCurrent()

        assertTrue(manager.resources.value.isEmpty())
        assertTrue(storedResourceDisposable.isDisposed())
        assertEquals(listOf(resource.name), resourceListener.deleted)
        assertEquals(0, client.resourceUpdates.subscriptionCount.value)
        assertFalse(client.isShutdown.value)
    }

    // endregion

    // region Helpers

    private fun TestScope.createResourceManager(
        resourceClient: StateFlow<AspireResourceClient?>,
        parentCs: CoroutineScope = backgroundScope,
    ): AppHostResourceManager = AppHostResourceManager(
        project,
        parentCs,
        testRootDisposable,
        resourceClient,
        uiDispatcher = StandardTestDispatcher(testScheduler),
    )

    private fun connectListener(): TestResourceListener {
        val resourceListener = TestResourceListener()
        project.messageBus.connect(testRootDisposable).subscribe(ResourceListener.TOPIC, resourceListener)
        return resourceListener
    }

    private fun buildResource(
        name: String,
        displayName: String,
        resourceType: String = "Project",
        state: String = "Running",
        isHidden: Boolean = false,
        parentName: String? = null,
        projectPath: String? = null,
    ): Resource {
        val builder = Resource.newBuilder()
            .setName(name)
            .setResourceType(resourceType)
            .setDisplayName(displayName)
            .setUid("uid-$name")
            .setState(state)
            .setIsHidden(isHidden)

        if (projectPath != null) {
            val projectPathValue = Value.newBuilder().setStringValue(projectPath).build()
            val projectPathProperty = ResourceProperty.newBuilder()
                .setName("project.path")
                .setValue(projectPathValue)
                .build()
            builder.addProperties(projectPathProperty)
        }

        if (parentName != null) {
            val parentValue = Value.newBuilder().setStringValue(parentName).build()
            val parentProperty = ResourceProperty.newBuilder()
                .setName("resource.parentName")
                .setValue(parentValue)
                .build()
            builder.addProperties(parentProperty)
        }

        return builder.build()
    }

    private fun buildInitialData(resources: List<Resource>): AspireResourceUpdate {
        val data = resources.map { it.toAspireResourceData(AspireAppHostId("AppHost")) }
        return AspireResourceUpdate.InitialData(data)
    }

    private fun buildUpsertUpdate(resources: List<Resource>): AspireResourceUpdate {
        val changes = resources.map {
            val data = it.toAspireResourceData(AspireAppHostId("AppHost"))
            AspireResourceChange.Upsert(data)
        }
        return AspireResourceUpdate.Changes(changes)
    }

    private fun buildDeleteUpdate(resources: List<Resource>): AspireResourceUpdate {
        val changes = resources.map { AspireResourceChange.Delete(it.name) }
        return AspireResourceUpdate.Changes(changes)
    }

    // endregion

    private class TestResourceListener : ResourceListener {
        val created = mutableListOf<String>()
        val updated = mutableListOf<String>()
        val deleted = mutableListOf<String>()

        override fun resourceCreated(resource: AspireResource) {
            created.add(resource.resourceName)
        }

        override fun resourceUpdated(resource: AspireResource) {
            updated.add(resource.resourceName)
        }

        override fun resourceDeleted(resource: AspireResource) {
            deleted.add(resource.resourceName)
        }
    }
}
