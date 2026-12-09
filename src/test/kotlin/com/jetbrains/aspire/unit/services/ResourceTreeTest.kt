package com.jetbrains.aspire.unit.services

import com.jetbrains.aspire.services.childResources
import com.jetbrains.aspire.worker.AspireResourceModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ResourceTreeTest {
    @Test
    fun `child is placed under its parent`() = runTest {
        val parent = TestAspireResourceModel("parent")
        val child = TestAspireResourceModel("child", parentName = "parent")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(parent, child))
        var topLevel = emptyList<AspireResourceModel>()
        var underParent = emptyList<AspireResourceModel>()

        backgroundScope.launch { resources.childResources(null).collect { topLevel = it } }
        backgroundScope.launch { resources.childResources("parent").collect { underParent = it } }
        runCurrent()

        assertEquals(listOf(parent), topLevel)
        assertEquals(listOf(child), underParent)
    }

    @Test
    fun `child whose parent is unknown is placed at the top level`() = runTest {
        val child = TestAspireResourceModel("child", parentName = "parent")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(child))
        var topLevel = emptyList<AspireResourceModel>()

        backgroundScope.launch { resources.childResources(null).collect { topLevel = it } }
        runCurrent()

        assertEquals(listOf(child), topLevel)
    }

    @Test
    fun `child moves under its parent when the parent arrives`() = runTest {
        val parent = TestAspireResourceModel("parent")
        val child = TestAspireResourceModel("child", parentName = "parent")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(child))
        var topLevel = emptyList<AspireResourceModel>()
        var underParent = emptyList<AspireResourceModel>()
        backgroundScope.launch { resources.childResources(null).collect { topLevel = it } }
        backgroundScope.launch { resources.childResources("parent").collect { underParent = it } }
        runCurrent()

        resources.value = listOf(child, parent)
        runCurrent()

        assertEquals(listOf(parent), topLevel)
        assertEquals(listOf(child), underParent)
    }

    @Test
    fun `removing a parent moves its children to the top level`() = runTest {
        val parent = TestAspireResourceModel("parent")
        val child = TestAspireResourceModel("child", parentName = "parent")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(parent, child))
        var topLevel = emptyList<AspireResourceModel>()
        backgroundScope.launch { resources.childResources(null).collect { topLevel = it } }
        runCurrent()

        resources.value = listOf(child)
        runCurrent()

        assertEquals(listOf(child), topLevel)
    }

    @Test
    fun `multiple children move under their parent when it arrives`() = runTest {
        val parent = TestAspireResourceModel("parent")
        val firstChild = TestAspireResourceModel("child-1", parentName = "parent")
        val secondChild = TestAspireResourceModel("child-2", parentName = "parent")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(firstChild, secondChild))
        var topLevel = emptyList<AspireResourceModel>()
        var underParent = emptyList<AspireResourceModel>()
        backgroundScope.launch { resources.childResources(null).collect { topLevel = it } }
        backgroundScope.launch { resources.childResources("parent").collect { underParent = it } }
        runCurrent()

        resources.value = listOf(firstChild, secondChild, parent)
        runCurrent()

        assertEquals(listOf(parent), topLevel)
        assertEquals(listOf(firstChild, secondChild), underParent)
    }

    @Test
    fun `recreated parent takes its children back`() = runTest {
        val parent = TestAspireResourceModel("parent")
        val recreatedParent = TestAspireResourceModel("parent")
        val child = TestAspireResourceModel("child", parentName = "parent")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(parent, child))
        var topLevel = emptyList<AspireResourceModel>()
        var underParent = emptyList<AspireResourceModel>()
        backgroundScope.launch { resources.childResources(null).collect { topLevel = it } }
        backgroundScope.launch { resources.childResources("parent").collect { underParent = it } }
        runCurrent()
        resources.value = listOf(child)
        runCurrent()

        resources.value = listOf(child, recreatedParent)
        runCurrent()

        assertEquals(listOf(recreatedParent), topLevel)
        assertEquals(listOf(child), underParent)
    }

    @Test
    fun `removing a child after the parent display name changed removes it from the parent`() = runTest {
        val parent = TestAspireResourceModel("parent")
        val child = TestAspireResourceModel("child", parentName = "parent")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(parent, child))
        var underParent = emptyList<AspireResourceModel>()
        backgroundScope.launch { resources.childResources("parent").collect { underParent = it } }
        runCurrent()
        parent.data.value = parent.data.value.copy(displayName = "Updated Parent")
        runCurrent()

        resources.value = listOf(parent)
        runCurrent()

        assertEquals(emptyList(), underParent)
    }

    @Test
    fun `parents with identical display names keep separate children`() = runTest {
        val firstParent = TestAspireResourceModel("parent-1", displayName = "Parent")
        val secondParent = TestAspireResourceModel("parent-2", displayName = "Parent")
        val firstChild = TestAspireResourceModel("child-1", displayName = "Child", parentName = "parent-1")
        val secondChild = TestAspireResourceModel("child-2", displayName = "Child", parentName = "parent-2")
        val resources = MutableStateFlow<List<AspireResourceModel>>(
            listOf(firstParent, secondParent, firstChild, secondChild)
        )
        var underFirstParent = emptyList<AspireResourceModel>()
        var underSecondParent = emptyList<AspireResourceModel>()

        backgroundScope.launch { resources.childResources("parent-1").collect { underFirstParent = it } }
        backgroundScope.launch { resources.childResources("parent-2").collect { underSecondParent = it } }
        runCurrent()

        assertEquals(listOf(firstChild), underFirstParent)
        assertEquals(listOf(secondChild), underSecondParent)
    }

    @Test
    fun `resource whose display name matches the parent name is not treated as the parent`() = runTest {
        val child = TestAspireResourceModel("child", parentName = "parent")
        val unrelatedResource = TestAspireResourceModel("unrelated", displayName = "parent")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(child, unrelatedResource))
        var topLevel = emptyList<AspireResourceModel>()
        var underUnrelatedResource = emptyList<AspireResourceModel>()

        backgroundScope.launch { resources.childResources(null).collect { topLevel = it } }
        backgroundScope.launch { resources.childResources("unrelated").collect { underUnrelatedResource = it } }
        runCurrent()

        assertEquals(listOf(child, unrelatedResource), topLevel)
        assertEquals(emptyList(), underUnrelatedResource)
    }

    @Test
    fun `adding a resource at another level does not re-emit children`() = runTest {
        val parent = TestAspireResourceModel("parent")
        val child = TestAspireResourceModel("child", parentName = "parent")
        val unrelatedResource = TestAspireResourceModel("unrelated")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(parent, child))
        var emissions = 0
        backgroundScope.launch { resources.childResources("parent").collect { emissions++ } }
        runCurrent()

        resources.value = listOf(parent, child, unrelatedResource)
        runCurrent()

        assertEquals(1, emissions)
    }

    @Test
    fun `resources in a parent cycle are not placed at the top level`() = runTest {
        val first = TestAspireResourceModel("first", parentName = "second")
        val second = TestAspireResourceModel("second", parentName = "first")
        val unrelatedResource = TestAspireResourceModel("unrelated")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(first, second, unrelatedResource))
        var topLevel = emptyList<AspireResourceModel>()

        backgroundScope.launch { resources.childResources(null).collect { topLevel = it } }
        runCurrent()

        assertEquals(listOf(unrelatedResource), topLevel)
    }

    @Test
    fun `resource that is its own parent is not placed at the top level`() = runTest {
        val selfParent = TestAspireResourceModel("self", parentName = "self")
        val unrelatedResource = TestAspireResourceModel("unrelated")
        val resources = MutableStateFlow<List<AspireResourceModel>>(listOf(selfParent, unrelatedResource))
        var topLevel = emptyList<AspireResourceModel>()

        backgroundScope.launch { resources.childResources(null).collect { topLevel = it } }
        runCurrent()

        assertEquals(listOf(unrelatedResource), topLevel)
    }
}
