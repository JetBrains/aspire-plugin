package com.jetbrains.aspire.unit.worker

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.util.Disposer
import com.intellij.testFramework.TestApplicationManager
import com.intellij.testFramework.common.timeoutRunBlocking
import com.intellij.testFramework.replaceService
import com.jetbrains.aspire.cli.AspireCliResourceClientFactory
import com.jetbrains.aspire.generated.dashboard.Resource
import com.jetbrains.aspire.generated.dashboard.Url
import com.jetbrains.aspire.generated.dashboard.UrlDisplayProperties
import com.jetbrains.aspire.resources.AspireResourceChange
import com.jetbrains.aspire.resources.AspireResourceUpdate
import com.jetbrains.aspire.grpc.toAspireResourceData
import com.jetbrains.aspire.worker.AppHostListener
import com.jetbrains.aspire.worker.AspireAppHost
import com.jetbrains.aspire.worker.AspireAppHostId
import com.jetbrains.aspire.worker.AspireLogEvent
import com.jetbrains.aspire.grpc.GrpcResourceClientFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.NullAndEmptySource
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
internal class AspireAppHostTest {
    private lateinit var testRootDisposable: Disposable
    private lateinit var mockFactory: MockGrpcResourceClientFactory
    private lateinit var mockCliFactory: MockAspireCliResourceClientFactory
    private lateinit var hostScope: CoroutineScope

    private val project get() = ProjectManager.getInstance().defaultProject
    private val appHostPath = Path.of("test/path/AppHost.csproj")
    private val appHostId = AspireAppHostId("AppHost")

    @BeforeAll
    fun setUpApplication() {
        TestApplicationManager.getInstance()
    }

    @BeforeEach
    fun setUpService() {
        testRootDisposable = Disposer.newDisposable("AspireAppHostTest")
        mockFactory = MockGrpcResourceClientFactory()
        mockCliFactory = MockAspireCliResourceClientFactory()
        hostScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        ApplicationManager.getApplication().replaceService(
            GrpcResourceClientFactory::class.java,
            mockFactory,
            testRootDisposable
        )
        ApplicationManager.getApplication().replaceService(
            AspireCliResourceClientFactory::class.java,
            mockCliFactory,
            testRootDisposable
        )
    }

    @AfterEach
    fun tearDown() {
        Disposer.dispose(testRootDisposable)
        hostScope.cancel()
    }

    @Test
    fun `dashboard URL is initially absent`() = timeoutRunBlocking {
        val host = createAppHost()

        assertEquals(null, host.aspireDashboardUrl.value)
    }

    @Test
    fun `unrelated resources do not set the dashboard URL`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val client = startAppHostAndWaitForResourceClient(host, environment)
        val other = resource("other", "https://other.example")
        val update = upsert(other)

        client.resourceUpdates.emit(update)

        withTimeout(10.seconds) {
            host.resources.first { resources -> resources.any { it.resourceName == "other" } }
        }
        assertEquals(null, host.aspireDashboardUrl.value)
    }

    @Test
    fun `dashboard URL prefers HTTPS over HTTP`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val client = startAppHostAndWaitForResourceClient(host, environment)
        val dashboard = resource("aspire-dashboard", "http://dashboard.example/one", "https://dashboard.example/secure")
        val update = upsert(dashboard)

        client.resourceUpdates.emit(update)

        host.awaitDashboardUrl("https://dashboard.example/secure")
    }

    @Test
    fun `dashboard resource is selected by display name rather than identifier`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val client = startAppHostAndWaitForResourceClient(host, environment)
        val other = resource("aspire-dashboard", "https://other.example", displayName = "other")
        val otherUpdate = upsert(other)
        client.resourceUpdates.emit(otherUpdate)
        withTimeout(10.seconds) {
            host.resources.first { resources -> resources.any { it.resourceName == "aspire-dashboard" } }
        }

        val dashboard = resource("dashboard-instance", "https://dashboard.example", displayName = "aspire-dashboard")
        val update = upsert(dashboard)
        client.resourceUpdates.emit(update)

        host.awaitDashboardUrl("https://dashboard.example")
    }

    @Test
    fun `dashboard URL is cleared when no URL name contains dashboard`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val client = startAppHostAndWaitForResourceClient(host, environment)
        val dashboard = resource("aspire-dashboard", "https://dashboard.example/selected")
        client.resourceUpdates.emit(upsert(dashboard))
        host.awaitDashboardUrl("https://dashboard.example/selected")

        val otherUrl = resource("aspire-dashboard", "https://dashboard.example/other", urlNames = listOf("Metrics"))
        client.resourceUpdates.emit(upsert(otherUrl))

        host.awaitDashboardUrl(null)
    }

    @Test
    fun `dashboard URL follows resource updates`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val client = startAppHostAndWaitForResourceClient(host, environment)
        val initialDashboard = resource("aspire-dashboard", "https://dashboard.example/secure")
        val initialUpdate = upsert(initialDashboard)
        client.resourceUpdates.emit(initialUpdate)
        host.awaitDashboardUrl("https://dashboard.example/secure")

        val newDashboard = resource("aspire-dashboard", "https://dashboard.example/new")
        val newUpdate = upsert(newDashboard)
        client.resourceUpdates.emit(newUpdate)

        host.awaitDashboardUrl("https://dashboard.example/new")
    }

    @Test
    fun `data contains the dashboard URL`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val client = startAppHostAndWaitForResourceClient(host, environment)
        val dashboard = resource("aspire-dashboard", "https://dashboard.example")
        val update = upsert(dashboard)

        client.resourceUpdates.emit(update)

        val data = withTimeout(10.seconds) { host.data.first { it.dashboardUrl != null } }
        assertEquals("https://dashboard.example", data.dashboardUrl)
    }

    @Test
    fun `dashboard resource retains its instance on update`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val client = startAppHostAndWaitForResourceClient(host, environment)
        val initialDashboard = resource("aspire-dashboard", "https://dashboard.example/secure")
        val initialUpdate = upsert(initialDashboard)
        client.resourceUpdates.emit(initialUpdate)
        host.awaitDashboardUrl("https://dashboard.example/secure")
        val dashboard = host.resources.value.single { it.resourceName == "aspire-dashboard" }

        val newDashboard = resource("aspire-dashboard", "https://dashboard.example/new")
        val newUpdate = upsert(newDashboard)
        client.resourceUpdates.emit(newUpdate)
        host.awaitDashboardUrl("https://dashboard.example/new")

        assertSame(dashboard, host.resources.value.single { it.resourceName == "aspire-dashboard" })
    }

    @Test
    fun `dashboard URL falls back to HTTP when HTTPS is removed`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val client = startAppHostAndWaitForResourceClient(host, environment)
        val secureDashboard = resource("aspire-dashboard", "https://dashboard.example/secure")
        val secureUpdate = upsert(secureDashboard)
        client.resourceUpdates.emit(secureUpdate)
        host.awaitDashboardUrl("https://dashboard.example/secure")

        val fallbackDashboard = resource("aspire-dashboard", "http://dashboard.example/fallback")
        val fallbackUpdate = upsert(fallbackDashboard)
        client.resourceUpdates.emit(fallbackUpdate)

        host.awaitDashboardUrl("http://dashboard.example/fallback")
    }

    @Test
    fun `dashboard URL ignores unsupported schemes`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val client = startAppHostAndWaitForResourceClient(host, environment)
        val secureDashboard = resource("aspire-dashboard", "https://dashboard.example/secure")
        val secureUpdate = upsert(secureDashboard)
        client.resourceUpdates.emit(secureUpdate)
        host.awaitDashboardUrl("https://dashboard.example/secure")

        val unsupportedDashboard = resource("aspire-dashboard", "grpc://dashboard.example", "file:///dashboard")
        val unsupportedUpdate = upsert(unsupportedDashboard)
        client.resourceUpdates.emit(unsupportedUpdate)

        host.awaitDashboardUrl(null)
    }

    @Test
    fun `deleting the dashboard resource clears its URL`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val client = startAppHostAndWaitForResourceClient(host, environment)
        val dashboard = resource("aspire-dashboard", "https://dashboard.example/secure")
        val update = upsert(dashboard)
        client.resourceUpdates.emit(update)
        host.awaitDashboardUrl("https://dashboard.example/secure")

        val deletion = delete("aspire-dashboard")
        client.resourceUpdates.emit(deletion)

        host.awaitDashboardUrl(null)
    }

    @Test
    fun `stopping the host clears the dashboard URL`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val client = startAppHostAndWaitForResourceClient(host, environment)
        val dashboard = resource("aspire-dashboard", "https://dashboard.example")
        val update = upsert(dashboard)
        client.resourceUpdates.emit(update)
        host.awaitDashboardUrl("https://dashboard.example")

        stopAppHost(host)

        host.awaitDashboardUrl(null)
    }

    @Test
    fun `resource client is created with the started host environment`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = AspireAppHost.AppHostEnvironment("http://localhost:18889", "resource-api-key", null)

        val client = startAppHostAndWaitForResourceClient(host, environment)

        assertEquals(listOf(environment.resourceServiceEndpointUrl), mockFactory.endpointUrls)
        assertEquals(listOf(environment.resourceServiceApiKey), mockFactory.apiKeys)
        assertEquals(listOf(appHostId), mockFactory.appHostIds)
        assertEquals(listOf(client), mockFactory.clientsFlow.value)
        assertFalse(client.isShutdown.value)
    }

    @Test
    fun `start event supplies both the environment and the log stream`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val entry = AspireLogEvent.Entry("AppHost output", false)
        val messages = MutableSharedFlow<AspireLogEvent.Entry>(replay = 1)
        messages.emit(entry)

        project.messageBus.syncPublisher(AppHostListener.TOPIC)
            .appHostStarted(host.id, environment, messages)

        withTimeout(10.seconds) {
            mockFactory.clientsFlow.first { it.isNotEmpty() }
        }
        val log = host.collectLog(2)
        assertEquals(listOf(AspireLogEvent.Started, entry), log)
        val state = assertIs<AspireAppHost.AspireAppHostState.Started>(host.appHostState.value)
        assertSame(environment, state.environment)
        assertEquals(listOf(environment.resourceServiceEndpointUrl), mockFactory.endpointUrls)
        assertEquals(listOf(environment.resourceServiceApiKey), mockFactory.apiKeys)
        assertEquals(listOf(appHostId), mockFactory.appHostIds)
    }

    @Test
    fun `start event for a different host is ignored`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val messages = MutableSharedFlow<AspireLogEvent.Entry>()
        val otherAppHostId = AspireAppHostId("OtherHost")

        project.messageBus.syncPublisher(AppHostListener.TOPIC)
            .appHostStarted(otherAppHostId, environment, messages)

        assertEquals(AspireAppHost.AspireAppHostState.Inactive, host.appHostState.value)
        assertEquals(emptyList(), host.logFlow.replayCache)
        assertTrue(mockFactory.clientsFlow.value.isEmpty())
    }

    @Test
    fun `restarting the host starts a new log`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val firstEntry = AspireLogEvent.Entry("First run output", false)
        val firstMessages = MutableSharedFlow<AspireLogEvent.Entry>(replay = 1)
        firstMessages.emit(firstEntry)
        startAppHost(host, environment, firstMessages)
        host.awaitLogEvent(firstEntry)
        stopAppHost(host)
        val secondEntry = AspireLogEvent.Entry("Second run error", true)
        val secondMessages = MutableSharedFlow<AspireLogEvent.Entry>(replay = 1)
        secondMessages.emit(secondEntry)
        startAppHost(host, environment, secondMessages)
        host.awaitLogEvent(secondEntry)

        val log = host.collectLog(2)

        assertEquals(listOf(AspireLogEvent.Started, secondEntry), log)
    }

    @Test
    fun `output after the host stops is still forwarded`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val messages = MutableSharedFlow<AspireLogEvent.Entry>(replay = 1)
        startAppHost(host, environment, messages)
        host.awaitLogEvent(AspireLogEvent.Started)
        stopAppHost(host)
        val entry = AspireLogEvent.Entry("Trailing output", false)

        messages.emit(entry)

        val log = host.collectLog(2)
        assertEquals(listOf(AspireLogEvent.Started, entry), log)
    }

    @ParameterizedTest
    @NullAndEmptySource
    fun `CLI resource updates are observed when the resource endpoint is absent`(endpointUrl: String?) = timeoutRunBlocking {
        val host = createAppHost()
        val environment = AspireAppHost.AppHostEnvironment(endpointUrl, null, null)
        val dashboard = resource("aspire-dashboard", "https://dashboard.example/cli")
        val update = upsert(dashboard)

        val client = startAppHostAndWaitForCliResourceClient(host, environment)
        client.resourceUpdates.emit(update)

        host.awaitDashboardUrl("https://dashboard.example/cli")
        assertEquals(listOf(project), mockCliFactory.projects)
        assertEquals(listOf(appHostId), mockCliFactory.appHostIds)
        assertEquals(listOf(host.appHostPath), mockCliFactory.appHostPaths)
        assertTrue(mockFactory.clientsFlow.value.isEmpty())
    }

    @Test
    fun `CLI resource client is created when the resource endpoint cannot be parsed`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = AspireAppHost.AppHostEnvironment("https://my_host:22057", null, null)

        startAppHostAndWaitForCliResourceClient(host, environment)

        assertEquals(listOf(appHostId), mockCliFactory.appHostIds)
        assertTrue(mockFactory.clientsFlow.value.isEmpty())
    }

    @Test
    fun `gRPC client is created with the first URL of the resource endpoint`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = AspireAppHost.AppHostEnvironment("http://localhost:18889;https://localhost:18890", null, null)

        startAppHostAndWaitForResourceClient(host, environment)

        assertEquals(listOf("http://localhost:18889"), mockFactory.endpointUrls)
    }

    @Test
    fun `stopping the host cancels subscriptions before closing the CLI client`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = AspireAppHost.AppHostEnvironment.EMPTY
        val client = startAppHostAndWaitForCliResourceClient(host, environment)
        val dashboard = resource("aspire-dashboard", "https://dashboard.example/cli")
        val update = upsert(dashboard)
        client.resourceUpdates.emit(update)
        host.awaitDashboardUrl("https://dashboard.example/cli")
        client.awaitConsoleLogSubscriptions(1)
        var resourcesClearedAtShutdown: Boolean? = null
        client.onShutdown = { resourcesClearedAtShutdown = host.resources.value.isEmpty() }

        stopAppHost(host)
        withTimeout(10.seconds) {
            client.isShutdown.first { it }
        }

        assertEquals(1, client.shutdownCount)
        assertEquals(0, client.resourceSubscriptionsAtShutdown)
        assertEquals(0, client.consoleLogSubscriptionsAtShutdown)
        assertEquals(true, resourcesClearedAtShutdown)
    }

    @Test
    fun `starting with a resource endpoint after an empty environment creates a gRPC client`() = timeoutRunBlocking {
        val host = createAppHost()
        val emptyEnvironment = AspireAppHost.AppHostEnvironment.EMPTY
        val cliClient = startAppHostAndWaitForCliResourceClient(host, emptyEnvironment)
        val environment = AspireAppHost.AppHostEnvironment("http://localhost:18888", null, null)

        stopAppHost(host)
        val client = startAppHostAndWaitForResourceClient(host, environment)

        assertEquals(1, cliClient.shutdownCount)
        assertEquals(listOf(client), mockFactory.clientsFlow.value)
        assertEquals(listOf(environment.resourceServiceEndpointUrl), mockFactory.endpointUrls)
        assertEquals(listOf<String?>(null), mockFactory.apiKeys)
    }

    @Test
    fun `disposing the host closes the resource client and clears resources`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val client = startAppHostAndWaitForResourceClient(host, environment)
        val dashboard = resource("aspire-dashboard", "https://dashboard.example")
        val update = upsert(dashboard)
        client.resourceUpdates.emit(update)
        host.awaitDashboardUrl("https://dashboard.example")
        var resourcesClearedAtShutdown: Boolean? = null
        client.onShutdown = { resourcesClearedAtShutdown = host.resources.value.isEmpty() }
        client.awaitConsoleLogSubscriptions(1)

        Disposer.dispose(host)
        withTimeout(10.seconds) {
            client.isShutdown.first { it }
            client.resourceUpdates.subscriptionCount.first { it == 0 }
            host.resources.first { it.isEmpty() }
        }

        assertEquals(1, client.shutdownCount)
        assertTrue(host.resources.value.isEmpty())
        assertEquals(0, client.resourceSubscriptionsAtShutdown)
        assertEquals(0, client.consoleLogSubscriptionsAtShutdown)
        assertEquals(true, resourcesClearedAtShutdown)
    }

    @Test
    fun `starting again cancels subscriptions and clears resources before closing the old client`() =
        timeoutRunBlocking {
            val host = createAppHost()
            val defaultEnvironment = createDefaultEnvironment()
            val firstClient = startAppHostAndWaitForResourceClient(host, defaultEnvironment)
            val dashboard = resource("aspire-dashboard", "https://dashboard.example")
            val update = upsert(dashboard)
            firstClient.resourceUpdates.emit(update)
            host.awaitDashboardUrl("https://dashboard.example")
            firstClient.awaitConsoleLogSubscriptions(1)
            var resourcesClearedAtShutdown: Boolean? = null
            firstClient.onShutdown = { resourcesClearedAtShutdown = host.resources.value.isEmpty() }
            val environment = AspireAppHost.AppHostEnvironment("http://localhost:18889", null, null)

            val secondClient = startAppHostAndWaitForResourceClient(host, environment)

            assertNotSame(firstClient, secondClient)
            assertEquals(1, firstClient.shutdownCount)
            assertEquals(0, firstClient.resourceSubscriptionsAtShutdown)
            assertEquals(0, firstClient.consoleLogSubscriptionsAtShutdown)
            assertEquals(true, resourcesClearedAtShutdown)
            assertTrue(host.resources.value.isEmpty())
        }

    @Test
    fun `starting again with the same environment creates a new client`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val firstClient = startAppHostAndWaitForResourceClient(host, environment)

        val secondClient = startAppHostAndWaitForResourceClient(host, environment)

        assertNotSame(firstClient, secondClient)
        assertEquals(1, firstClient.shutdownCount)
        assertEquals(listOf(firstClient, secondClient), mockFactory.clientsFlow.value)
        assertEquals(List(2) { environment.resourceServiceEndpointUrl }, mockFactory.endpointUrls)
        assertEquals(List(2) { environment.resourceServiceApiKey }, mockFactory.apiKeys)
        assertFalse(secondClient.isShutdown.value)
    }

    @Test
    fun `cancelling the parent scope cancels subscriptions before closing the resource client`() = timeoutRunBlocking {
        val host = createAppHost()
        val environment = createDefaultEnvironment()
        val client = startAppHostAndWaitForResourceClient(host, environment)
        val dashboard = resource("aspire-dashboard", "https://dashboard.example")
        val update = upsert(dashboard)
        client.resourceUpdates.emit(update)
        host.awaitDashboardUrl("https://dashboard.example")
        client.awaitConsoleLogSubscriptions(1)
        var resourcesClearedAtShutdown: Boolean? = null
        client.onShutdown = { resourcesClearedAtShutdown = host.resources.value.isEmpty() }

        hostScope.cancel()
        withTimeout(10.seconds) {
            client.isShutdown.first { it }
        }

        assertEquals(1, client.shutdownCount)
        assertEquals(0, client.resourceSubscriptionsAtShutdown)
        assertEquals(0, client.consoleLogSubscriptionsAtShutdown)
        assertEquals(true, resourcesClearedAtShutdown)
    }

    @Test
    fun `restarting the host creates a new client and observes its resources`() = timeoutRunBlocking {
        val host = createAppHost()
        val defaultEnvironment = createDefaultEnvironment()
        val firstClient = startAppHostAndWaitForResourceClient(host, defaultEnvironment)
        val firstDashboard = resource("aspire-dashboard", "https://dashboard.example/first")
        val firstUpdate = upsert(firstDashboard)
        firstClient.resourceUpdates.emit(firstUpdate)
        host.awaitDashboardUrl("https://dashboard.example/first")
        stopAppHost(host)
        withTimeout(10.seconds) {
            firstClient.isShutdown.first { it }
            host.resources.first { it.isEmpty() }
        }
        val environment = AspireAppHost.AppHostEnvironment("http://localhost:18889", null, null)
        val secondDashboard = resource("aspire-dashboard", "https://dashboard.example/second")
        val secondUpdate = upsert(secondDashboard)

        val secondClient = startAppHostAndWaitForResourceClient(host, environment)
        secondClient.resourceUpdates.emit(secondUpdate)
        host.awaitDashboardUrl("https://dashboard.example/second")

        assertNotSame(firstClient, secondClient)
        assertEquals(listOf(firstClient, secondClient), mockFactory.clientsFlow.value)
        assertEquals(listOf("http://localhost:18888", "http://localhost:18889"), mockFactory.endpointUrls)
        assertEquals(listOf("test-key", null), mockFactory.apiKeys)
        assertEquals(1, firstClient.shutdownCount)
        assertEquals(0, firstClient.resourceUpdates.subscriptionCount.value)
        assertFalse(secondClient.isShutdown.value)
    }

    private fun createAppHost(): AspireAppHost {
        return AspireAppHost(appHostId, "AppHost", appHostPath, project, hostScope).also {
            Disposer.register(testRootDisposable, it)
        }
    }

    private suspend fun startAppHost(
        host: AspireAppHost,
        environment: AspireAppHost.AppHostEnvironment,
        messages: SharedFlow<AspireLogEvent.Entry> = MutableSharedFlow(),
    ) {
        project.messageBus.syncPublisher(AppHostListener.TOPIC)
            .appHostStarted(host.id, environment, messages)

        withTimeout(10.seconds) {
            host.appHostState.first { it is AspireAppHost.AspireAppHostState.Started }
        }
    }

    private suspend fun stopAppHost(host: AspireAppHost) {
        project.messageBus.syncPublisher(AppHostListener.TOPIC)
            .appHostStopped(host.id)

        withTimeout(10.seconds) {
            host.appHostState.first { it is AspireAppHost.AspireAppHostState.Stopped }
        }
    }

    private fun createDefaultEnvironment(): AspireAppHost.AppHostEnvironment = AspireAppHost.AppHostEnvironment(
        "http://localhost:18888",
        "test-key",
        null
    )

    private suspend fun startAppHostAndWaitForResourceClient(
        host: AspireAppHost,
        environment: AspireAppHost.AppHostEnvironment,
    ): MockAspireResourceClient {
        val previousClientCount = mockFactory.clientsFlow.value.size
        startAppHost(host, environment)
        return withTimeout(10.seconds) {
            val client = mockFactory.clientsFlow.first { it.size > previousClientCount }.last()
            client.resourceUpdates.subscriptionCount.first { it == 1 }
            client
        }
    }

    private suspend fun startAppHostAndWaitForCliResourceClient(
        host: AspireAppHost,
        environment: AspireAppHost.AppHostEnvironment,
    ): MockAspireResourceClient {
        val previousClientCount = mockCliFactory.clientsFlow.value.size
        startAppHost(host, environment)
        return withTimeout(10.seconds) {
            val client = mockCliFactory.clientsFlow.first { it.size > previousClientCount }.last()
            client.resourceUpdates.subscriptionCount.first { it == 1 }
            client
        }
    }

    private suspend fun MockAspireResourceClient.awaitConsoleLogSubscriptions(expected: Int) {
        withTimeout(10.seconds) {
            consoleLogSubscriptionCountFlow.first { it == expected }
        }
    }

    private suspend fun AspireAppHost.awaitLogEvent(event: AspireLogEvent) {
        withTimeout(10.seconds) { logFlow.first { it == event } }
    }

    private suspend fun AspireAppHost.collectLog(count: Int): List<AspireLogEvent> =
        withTimeout(10.seconds) { logFlow.take(count).toList() }

    private suspend fun AspireAppHost.awaitDashboardUrl(expected: String?) {
        withTimeout(10.seconds) { aspireDashboardUrl.first { it == expected } }
        assertEquals(expected, aspireDashboardUrl.value)
    }

    private fun resource(
        name: String,
        vararg urls: String,
        displayName: String = name,
        urlNames: List<String> = List(urls.size) { "Dashboard" }
    ): Resource {
        val resourceUrls = urls.mapIndexed { index, url ->
            val displayProperties = UrlDisplayProperties.newBuilder()
                .setDisplayName(urlNames[index])
                .build()
            Url.newBuilder()
                .setFullUrl(url)
                .setDisplayProperties(displayProperties)
                .build()
        }
        return Resource.newBuilder()
            .setName(name)
            .setResourceType("Project")
            .setDisplayName(displayName)
            .setUid("uid-$name")
            .setState("Running")
            .addAllUrls(resourceUrls)
            .build()
    }

    private fun upsert(resource: Resource): AspireResourceUpdate {
        val data = resource.toAspireResourceData(appHostId)
        val change = AspireResourceChange.Upsert(data)
        val changes = listOf(change)
        return AspireResourceUpdate.Changes(changes)
    }

    @Suppress("SameParameterValue")
    private fun delete(resourceName: String): AspireResourceUpdate {
        val change = AspireResourceChange.Delete(resourceName)
        val changes = listOf(change)
        return AspireResourceUpdate.Changes(changes)
    }
}
