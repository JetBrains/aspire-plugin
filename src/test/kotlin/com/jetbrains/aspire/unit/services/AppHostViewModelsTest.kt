package com.jetbrains.aspire.unit.services

import com.intellij.openapi.Disposable
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.util.Disposer
import com.intellij.testFramework.TestApplicationManager
import com.jetbrains.aspire.services.appHostViewModels
import com.jetbrains.aspire.worker.AspireAppHostData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame

@OptIn(ExperimentalCoroutinesApi::class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AppHostViewModelsTest {
    private lateinit var testRootDisposable: Disposable

    @BeforeAll
    fun setUpApplication() {
        TestApplicationManager.getInstance()
    }

    @BeforeEach
    fun setUp() {
        testRootDisposable = Disposer.newDisposable("AppHostViewModelsTest")
    }

    @AfterEach
    fun tearDown() {
        Disposer.dispose(testRootDisposable)
    }

    @Test
    fun `app host view model is created and added to the list`() = runTest {
        val project = ProjectManager.getInstance().defaultProject
        val api = TestAspireServicesApi()
        val parent = Disposer.newDisposable("parent")
        Disposer.register(testRootDisposable, parent)
        val appHost = testAspireAppHostData("app-host")
        val appHosts = MutableStateFlow(listOf(appHost))

        val viewModels = appHosts.appHostViewModels(project, backgroundScope, parent, api)

        runCurrent()
        val viewModel = viewModels.value.single()
        assertEquals(appHost, viewModel.appHostData.value)
    }

    @Test
    fun `app host view models are sorted and reused when app hosts change`() = runTest {
        val project = ProjectManager.getInstance().defaultProject
        val api = TestAspireServicesApi()
        val parent = Disposer.newDisposable("parent")
        Disposer.register(testRootDisposable, parent)
        val zuluAppHost = testAspireAppHostData("zulu", name = "Zulu")
        val alphaAppHost = testAspireAppHostData("alpha", name = "Alpha")
        val appHosts = MutableStateFlow(listOf(zuluAppHost, alphaAppHost))

        val viewModels = appHosts.appHostViewModels(project, backgroundScope, parent, api)

        runCurrent()
        val first = viewModels.value
        assertEquals(listOf("Alpha", "Zulu"), first.map { it.displayName })

        appHosts.value = listOf(alphaAppHost, zuluAppHost)
        runCurrent()
        val second = viewModels.value
        assertSame(first[0], second[0])
        assertSame(first[1], second[1])
    }

    @Test
    fun `removed app host disappears from the list`() = runTest {
        val project = ProjectManager.getInstance().defaultProject
        val api = TestAspireServicesApi()
        val parent = Disposer.newDisposable("parent")
        Disposer.register(testRootDisposable, parent)
        val removedAppHost = testAspireAppHostData("removed")
        val remainingAppHost = testAspireAppHostData("remaining")
        val appHosts = MutableStateFlow(listOf(removedAppHost, remainingAppHost))

        val viewModels = appHosts.appHostViewModels(project, backgroundScope, parent, api)
        runCurrent()

        appHosts.value = listOf(remainingAppHost)
        runCurrent()

        assertEquals(listOf(remainingAppHost.id), viewModels.value.map { it.id })
    }

    @Test
    fun `updated app host data reaches the existing view model`() = runTest {
        val project = ProjectManager.getInstance().defaultProject
        val api = TestAspireServicesApi()
        val parent = Disposer.newDisposable("parent")
        Disposer.register(testRootDisposable, parent)
        val appHost = testAspireAppHostData("app-host")
        val updatedAppHost = appHost.copy(name = "Updated AppHost")
        val appHosts = MutableStateFlow(listOf(appHost))

        val viewModels = appHosts.appHostViewModels(project, backgroundScope, parent, api)
        var emissions = 0
        backgroundScope.launch { viewModels.collect { emissions++ } }
        runCurrent()
        val viewModel = viewModels.value.single()
        val emissionsBeforeUpdate = emissions

        appHosts.value = listOf(updatedAppHost)
        runCurrent()

        assertSame(viewModel, viewModels.value.single())
        assertEquals(updatedAppHost, viewModel.appHostData.value)
        assertEquals(emissionsBeforeUpdate, emissions)
    }

    @Test
    fun `new view models are disposed with their parent`() = runTest {
        val project = ProjectManager.getInstance().defaultProject
        val api = TestAspireServicesApi()
        val parent = Disposer.newDisposable("parent")
        val appHost = testAspireAppHostData("app-host")
        val appHosts = MutableStateFlow(listOf(appHost))

        val viewModels = appHosts.appHostViewModels(project, backgroundScope, parent, api)
        runCurrent()
        val viewModel = viewModels.value.single()

        Disposer.dispose(parent)

        assertFalse(Disposer.tryRegister(viewModel) {})
    }

    @Test
    fun `view model is not added when its parent is already disposed`() = runTest {
        val project = ProjectManager.getInstance().defaultProject
        val api = TestAspireServicesApi()
        val parent = Disposer.newDisposable("parent")
        Disposer.dispose(parent)
        val appHost = testAspireAppHostData("app-host")
        val appHosts = MutableStateFlow(listOf(appHost))

        val viewModels = appHosts.appHostViewModels(project, backgroundScope, parent, api)

        runCurrent()

        assertEquals(emptyList(), viewModels.value)
    }
}