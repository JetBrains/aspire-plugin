package com.jetbrains.aspire.unit.services

import com.jetbrains.aspire.services.visibleResources
import com.jetbrains.aspire.worker.AspireResourceModel
import com.jetbrains.aspire.worker.ResourceState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class VisibleResourcesTest {
    @Test
    fun `hidden resources are filtered until the setting is enabled`() = runTest {
        val visible = TestAspireResourceModel("visible")
        val hidden = TestAspireResourceModel("hidden", isHidden = true)
        val hiddenState = TestAspireResourceModel("hidden-state", state = ResourceState.Hidden)
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(visible, hidden, hiddenState))
        val showHidden = MutableStateFlow(false)
        var result = emptyList<AspireResourceModel>()
        backgroundScope.launch { resources.visibleResources(null, showHidden).collect { result = it } }

        runCurrent()
        assertEquals(listOf("visible"), result.map { it.id.resourceName })

        showHidden.value = true
        runCurrent()
        assertEquals(listOf("visible", "hidden", "hidden-state"), result.map { it.id.resourceName })

        showHidden.value = false
        runCurrent()
        assertEquals(listOf("visible"), result.map { it.id.resourceName })
    }

    @Test
    fun `changing resource visibility updates the displayed list`() = runTest {
        val resource = TestAspireResourceModel("resource")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(resource))
        var result = emptyList<AspireResourceModel>()
        backgroundScope.launch { resources.visibleResources(null, MutableStateFlow(false)).collect { result = it } }

        runCurrent()
        assertEquals(listOf(resource), result)

        resource.setHidden(true)
        runCurrent()
        assertEquals(emptyList(), result)

        resource.setHidden(false)
        runCurrent()
        assertEquals(listOf(resource), result)
    }

    @Test
    fun `visible children of hidden parents stay accessible`() = runTest {
        val parent = TestAspireResourceModel("parent", isHidden = true)
        val child = TestAspireResourceModel("child", parentName = "parent")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(parent))
        val showHidden = MutableStateFlow(false)
        var result = emptyList<AspireResourceModel>()
        backgroundScope.launch { resources.visibleResources(null, showHidden).collect { result = it } }

        runCurrent()
        resources.value = listOf(parent, child)
        runCurrent()
        assertEquals(listOf(child), result)

        showHidden.value = true
        runCurrent()
        assertEquals(listOf(parent), result)
    }

    @Test
    fun `visible descendants pass through multiple hidden ancestors`() = runTest {
        val grandparent = TestAspireResourceModel("grandparent", isHidden = true)
        val parent = TestAspireResourceModel("parent", state = ResourceState.Hidden, parentName = "grandparent")
        val child = TestAspireResourceModel("child", parentName = "parent")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(grandparent, parent, child))
        val showHidden = MutableStateFlow(false)
        var result = emptyList<AspireResourceModel>()

        backgroundScope.launch { resources.visibleResources(null, showHidden).collect { result = it } }
        runCurrent()

        assertEquals(listOf(child), result)
    }

    @Test
    fun `visible descendants of a hidden child are displayed under its visible parent`() = runTest {
        val parent = TestAspireResourceModel("parent")
        val hiddenChild = TestAspireResourceModel("child", isHidden = true, parentName = "parent")
        val grandchild = TestAspireResourceModel("grandchild", parentName = "child")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(parent, hiddenChild, grandchild))
        var underParent = emptyList<AspireResourceModel>()

        backgroundScope.launch {
            resources.visibleResources("parent", MutableStateFlow(false)).collect { underParent = it }
        }
        runCurrent()

        assertEquals(listOf(grandchild), underParent)
    }

    @Test
    fun `visible children of a hidden resource with an unknown parent are displayed at the top level`() = runTest {
        val hiddenOrphan = TestAspireResourceModel("orphan", isHidden = true, parentName = "missing")
        val child = TestAspireResourceModel("child", parentName = "orphan")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(hiddenOrphan, child))
        var topLevel = emptyList<AspireResourceModel>()

        backgroundScope.launch { resources.visibleResources(null, MutableStateFlow(false)).collect { topLevel = it } }
        runCurrent()

        assertEquals(listOf(child), topLevel)
    }

    @Test
    fun `unrelated hidden resource updates do not re-emit children`() = runTest {
        val parent = TestAspireResourceModel("parent", isHidden = true)
        val child = TestAspireResourceModel("child", parentName = "parent")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(parent, child))
        var emissions = 0
        var result = emptyList<AspireResourceModel>()
        backgroundScope.launch {
            resources.visibleResources(null, MutableStateFlow(false)).collect {
                result = it
                emissions++
            }
        }

        runCurrent()
        assertEquals(listOf(child), result)
        assertEquals(1, emissions)

        parent.data.value = parent.data.value.copy(displayName = "Updated")
        runCurrent()
        assertEquals(listOf(child), result)
        assertEquals(1, emissions)
    }
}
