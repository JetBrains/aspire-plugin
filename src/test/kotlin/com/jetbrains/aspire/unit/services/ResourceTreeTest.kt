package com.jetbrains.aspire.unit.services

import com.jetbrains.aspire.services.childResources
import com.jetbrains.aspire.services.visibleChildResources
import com.jetbrains.aspire.worker.ResourceState
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class ResourceTreeTest {
    @Test
    fun `child is placed under its parent`() {
        val parent = testAspireResourceData("parent")
        val child = testAspireResourceData("child", parentName = "parent")
        val resources = listOf(parent, child)

        val topLevel = resources.childResources(null)
        val underParent = resources.childResources("parent")

        assertEquals(listOf(parent), topLevel)
        assertEquals(listOf(child), underParent)
    }

    @Test
    fun `child whose parent is unknown is placed at the top level`() {
        val child = testAspireResourceData("child", parentName = "parent")
        val resources = listOf(child)

        val topLevel = resources.childResources(null)

        assertEquals(listOf(child), topLevel)
    }

    @Test
    fun `multiple children are placed under their parent`() {
        val parent = testAspireResourceData("parent")
        val firstChild = testAspireResourceData("child-1", parentName = "parent")
        val secondChild = testAspireResourceData("child-2", parentName = "parent")
        val resources = listOf(firstChild, secondChild, parent)

        val topLevel = resources.childResources(null)
        val underParent = resources.childResources("parent")

        assertEquals(listOf(parent), topLevel)
        assertEquals(listOf(firstChild, secondChild), underParent)
    }

    @Test
    fun `parents with identical display names keep separate children`() {
        val firstParent = testAspireResourceData("parent-1", displayName = "Parent")
        val secondParent = testAspireResourceData("parent-2", displayName = "Parent")
        val firstChild = testAspireResourceData("child-1", displayName = "Child", parentName = "parent-1")
        val secondChild = testAspireResourceData("child-2", displayName = "Child", parentName = "parent-2")
        val resources = listOf(firstParent, secondParent, firstChild, secondChild)

        val underFirstParent = resources.childResources("parent-1")
        val underSecondParent = resources.childResources("parent-2")

        assertEquals(listOf(firstChild), underFirstParent)
        assertEquals(listOf(secondChild), underSecondParent)
    }

    @Test
    fun `resource whose display name matches the parent name is not treated as the parent`() {
        val child = testAspireResourceData("child", parentName = "parent")
        val unrelatedResource = testAspireResourceData("unrelated", displayName = "parent")
        val resources = listOf(child, unrelatedResource)

        val topLevel = resources.childResources(null)
        val underUnrelatedResource = resources.childResources("unrelated")

        assertEquals(listOf(child, unrelatedResource), topLevel)
        assertEquals(emptyList(), underUnrelatedResource)
    }

    @Test
    fun `resources in a parent cycle are not placed at the top level`() {
        val first = testAspireResourceData("first", parentName = "second")
        val second = testAspireResourceData("second", parentName = "first")
        val unrelatedResource = testAspireResourceData("unrelated")
        val resources = listOf(first, second, unrelatedResource)

        val topLevel = resources.childResources(null)

        assertEquals(listOf(unrelatedResource), topLevel)
    }

    @Test
    fun `resource that is its own parent is not placed at the top level`() {
        val selfParent = testAspireResourceData("self", parentName = "self")
        val unrelatedResource = testAspireResourceData("unrelated")
        val resources = listOf(selfParent, unrelatedResource)

        val topLevel = resources.childResources(null)

        assertEquals(listOf(unrelatedResource), topLevel)
    }

    @Test
    fun `hidden resources are not visible`() {
        val visible = testAspireResourceData("visible")
        val hidden = testAspireResourceData("hidden", isHidden = true)
        val hiddenState = testAspireResourceData("hidden-state", state = ResourceState.Hidden)
        val resources = listOf(visible, hidden, hiddenState)

        val topLevel = resources.visibleChildResources(null, false)

        assertEquals(listOf(visible), topLevel)
    }

    @Test
    fun `hidden resources are visible when hidden resources are shown`() {
        val visible = testAspireResourceData("visible")
        val hidden = testAspireResourceData("hidden", isHidden = true)
        val hiddenState = testAspireResourceData("hidden-state", state = ResourceState.Hidden)
        val resources = listOf(visible, hidden, hiddenState)

        val topLevel = resources.visibleChildResources(null, true)

        assertEquals(listOf(visible, hidden, hiddenState), topLevel)
    }

    @Test
    fun `visible children of a hidden parent take its place`() {
        val parent = testAspireResourceData("parent", isHidden = true)
        val child = testAspireResourceData("child", parentName = "parent")
        val resources = listOf(parent, child)

        val topLevel = resources.visibleChildResources(null, false)

        assertEquals(listOf(child), topLevel)
    }

    @Test
    fun `children of a hidden parent stay under it when hidden resources are shown`() {
        val parent = testAspireResourceData("parent", isHidden = true)
        val child = testAspireResourceData("child", parentName = "parent")
        val resources = listOf(parent, child)

        val topLevel = resources.visibleChildResources(null, true)

        assertEquals(listOf(parent), topLevel)
    }

    @Test
    fun `visible descendants pass through multiple hidden ancestors`() {
        val grandparent = testAspireResourceData("grandparent", isHidden = true)
        val parent = testAspireResourceData("parent", state = ResourceState.Hidden, parentName = "grandparent")
        val child = testAspireResourceData("child", parentName = "parent")
        val resources = listOf(grandparent, parent, child)

        val topLevel = resources.visibleChildResources(null, false)

        assertEquals(listOf(child), topLevel)
    }

    @Test
    fun `visible descendants of a hidden child are displayed under its visible parent`() {
        val parent = testAspireResourceData("parent")
        val hiddenChild = testAspireResourceData("child", isHidden = true, parentName = "parent")
        val grandchild = testAspireResourceData("grandchild", parentName = "child")
        val resources = listOf(parent, hiddenChild, grandchild)

        val underParent = resources.visibleChildResources("parent", false)

        assertEquals(listOf(grandchild), underParent)
    }

    @Test
    fun `visible children of a hidden resource with an unknown parent are displayed at the top level`() {
        val hiddenOrphan = testAspireResourceData("orphan", isHidden = true, parentName = "missing")
        val child = testAspireResourceData("child", parentName = "orphan")
        val resources = listOf(hiddenOrphan, child)

        val topLevel = resources.visibleChildResources(null, false)

        assertEquals(listOf(child), topLevel)
    }
}
