package com.jetbrains.aspire.unit.services

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.util.Disposer
import com.intellij.testFramework.TestApplicationManager
import com.intellij.testFramework.replaceService
import com.jetbrains.aspire.settings.AspireSettings
import com.jetbrains.aspire.services.toResourceViewModels
import com.jetbrains.aspire.worker.AspireAppHostId
import com.jetbrains.aspire.worker.AspireResourceModel
import com.jetbrains.aspire.worker.ResourceKind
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
import kotlin.test.assertNotSame
import kotlin.test.assertSame

@OptIn(ExperimentalCoroutinesApi::class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ResourceViewModelsTest {
    private lateinit var testRootDisposable: Disposable

    @BeforeAll
    fun setUpApplication() {
        TestApplicationManager.getInstance()
    }

    @BeforeEach
    fun setUpSettings() {
        testRootDisposable = Disposer.newDisposable("ResourceViewModelsTest")
        ApplicationManager.getApplication().replaceService(AspireSettings::class.java, AspireSettings(), testRootDisposable)
    }

    @AfterEach
    fun tearDown() {
        Disposer.dispose(testRootDisposable)
    }

    @Test
    fun `resource view model is created and added to the list`() = runTest {
        val project = ProjectManager.getInstance().defaultProject
        val parent = Disposer.newDisposable("parent")
        Disposer.register(testRootDisposable, parent)
        val resource = TestAspireResourceModel("resource")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(resource))

        val viewModels = resources.toResourceViewModels(null, project, backgroundScope, parent)

        runCurrent()
        val viewModel = viewModels.value.single()
        assertSame(resource.data, viewModel.resourceData)
    }

    @Test
    fun `resource view models are sorted and reused when resources change`() = runTest {
        val project = ProjectManager.getInstance().defaultProject
        val parent = Disposer.newDisposable("parent")
        Disposer.register(testRootDisposable, parent)
        val container = TestAspireResourceModel("container", kind = ResourceKind.Container)
        val projectResource = TestAspireResourceModel("project", kind = ResourceKind.Project)
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(container, projectResource))

        val viewModels = resources.toResourceViewModels(null, project, backgroundScope, parent)

        runCurrent()
        val first = viewModels.value
        assertEquals(listOf("project", "container"), first.map { it.resourceName })

        resources.value = listOf(projectResource, container)
        runCurrent()
        val second = viewModels.value
        assertSame(first[0], second[0])
        assertSame(first[1], second[1])
    }

    @Test
    fun `resources with the same name from different app hosts get different view models`() = runTest {
        val project = ProjectManager.getInstance().defaultProject
        val parent = Disposer.newDisposable("parent")
        Disposer.register(testRootDisposable, parent)
        val firstAppHostId = AspireAppHostId("first-app-host")
        val secondAppHostId = AspireAppHostId("second-app-host")
        val firstResource = TestAspireResourceModel("api", appHostId = firstAppHostId)
        val secondResource = TestAspireResourceModel("api", appHostId = secondAppHostId)
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(firstResource))
        val viewModels = resources.toResourceViewModels(null, project, backgroundScope, parent)
        runCurrent()
        val firstViewModel = viewModels.value.single()

        resources.value = listOf(secondResource)
        runCurrent()
        val secondViewModel = viewModels.value.single()

        assertEquals(secondResource.id, secondViewModel.id)
        assertNotSame(firstViewModel, secondViewModel)
        assertFalse(Disposer.tryRegister(firstViewModel) {})
    }

    @Test
    fun `removed view models are disposed and new ones belong to the parent`() = runTest {
        val project = ProjectManager.getInstance().defaultProject
        val parent = Disposer.newDisposable("parent")
        Disposer.register(testRootDisposable, parent)
        val oldResource = TestAspireResourceModel("old")
        val newResource = TestAspireResourceModel("new")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(oldResource))

        val viewModels = resources.toResourceViewModels(null, project, backgroundScope, parent)
        runCurrent()
        val oldViewModel = viewModels.value.single()

        resources.value = listOf(newResource)
        runCurrent()
        val newViewModel = viewModels.value.single()

        assertEquals("new", newViewModel.resourceName)
        assertFalse(Disposer.tryRegister(oldViewModel) {})
    }

    @Test
    fun `child view model moves under its parent view model when the parent arrives`() = runTest {
        val project = ProjectManager.getInstance().defaultProject
        val parent = Disposer.newDisposable("parent")
        Disposer.register(testRootDisposable, parent)
        val parentResource = TestAspireResourceModel("parent-resource")
        val childResource = TestAspireResourceModel("child-resource", parentName = "parent-resource")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(childResource))
        val viewModels = resources.toResourceViewModels(null, project, backgroundScope, parent)
        runCurrent()
        val topLevelChildViewModel = viewModels.value.single()

        resources.value = listOf(childResource, parentResource)
        runCurrent()

        val parentViewModel = viewModels.value.single()
        val childViewModel = parentViewModel.getServices(project).single()
        assertEquals("parent-resource", parentViewModel.resourceName)
        assertEquals("child-resource", childViewModel.resourceName)
        assertFalse(Disposer.tryRegister(topLevelChildViewModel) {})
    }

    @Test
    fun `removing a parent moves its child view model to the top level`() = runTest {
        val project = ProjectManager.getInstance().defaultProject
        val parent = Disposer.newDisposable("parent")
        Disposer.register(testRootDisposable, parent)
        val parentResource = TestAspireResourceModel("parent-resource")
        val childResource = TestAspireResourceModel("child-resource", parentName = "parent-resource")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(parentResource, childResource))
        val viewModels = resources.toResourceViewModels(null, project, backgroundScope, parent)
        runCurrent()
        val parentViewModel = viewModels.value.single()

        resources.value = listOf(childResource)
        runCurrent()

        val childViewModel = viewModels.value.single()
        assertEquals("child-resource", childViewModel.resourceName)
        assertFalse(Disposer.tryRegister(parentViewModel) {})
    }

    @Test
    fun `hidden parent arriving after its child keeps the child view model without re-emitting`() = runTest {
        val project = ProjectManager.getInstance().defaultProject
        val parent = Disposer.newDisposable("parent")
        Disposer.register(testRootDisposable, parent)
        val hiddenParentResource = TestAspireResourceModel("parent-resource", isHidden = true)
        val childResource = TestAspireResourceModel("child-resource", parentName = "parent-resource")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(childResource))
        val viewModels = resources.toResourceViewModels(null, project, backgroundScope, parent)
        var emissions = 0
        backgroundScope.launch { viewModels.collect { emissions++ } }
        runCurrent()
        val childViewModel = viewModels.value.single()
        val emissionsBeforeParent = emissions

        resources.value = listOf(childResource, hiddenParentResource)
        runCurrent()

        assertSame(childViewModel, viewModels.value.single())
        assertEquals(emissionsBeforeParent, emissions)
    }
}
