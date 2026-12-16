package com.jetbrains.aspire.unit.actions.dashboard

import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.DataKey
import com.intellij.openapi.actionSystem.DataMap
import com.intellij.openapi.actionSystem.PlatformCoreDataKeys
import com.intellij.openapi.util.io.FileUtil
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.eel.provider.LocalEelDescriptor
import com.intellij.testFramework.LightVirtualFile
import com.intellij.testFramework.TestApplicationManager
import com.jetbrains.aspire.actions.AspireProjectActionData
import com.jetbrains.aspire.actions.AspireProjectFileResolver
import com.jetbrains.aspire.rider.actions.dashboard.AspireProjectActionDataLookup
import com.jetbrains.aspire.unit.services.testAspireAppHostData
import com.jetbrains.aspire.unit.services.testAspireResourceData
import com.jetbrains.aspire.util.AspirePathDto
import com.jetbrains.aspire.worker.AspireAppHostData
import com.jetbrains.aspire.worker.AspireResourceData
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

@Suppress("UnstableApiUsage")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AspireProjectActionDataLookupTest {
    private val appHostPath = Path("").toAbsolutePath().resolve("AppHost/AppHost.csproj")
    private val apiPath = Path("").toAbsolutePath().resolve("Api/Api.csproj")
    private val webPath = Path("").toAbsolutePath().resolve("Web/Web.csproj")
    private val appHostKey = AspirePathDto.create(appHostPath)
    private val apiKey = AspirePathDto.create(apiPath)

    @BeforeAll
    fun setUpApplication() {
        TestApplicationManager.getInstance()
    }

    @Test
    fun `the AppHost is found by the project file from the resolver`() {
        val appHost = testAspireAppHostData("app-host")
        val appHosts = mapOf(appHostKey to appHost)
        val resources = emptyMap<AspirePathDto, AspireResourceData>()
        val actionData = AspireProjectActionData(appHosts, resources)
        val resolver = TestProjectFileResolver(appHostPath)
        val lookup = AspireProjectActionDataLookup(actionData, LocalEelDescriptor, resolver)
        val dataMap = emptyDataMap()

        val result = lookup.findAppHost(dataMap)

        assertEquals(appHost, result)
    }

    @Test
    fun `the resolver gets the project files of the AppHosts`() {
        val appHost = testAspireAppHostData("app-host")
        val appHosts = mapOf(appHostKey to appHost)
        val resources = emptyMap<AspirePathDto, AspireResourceData>()
        val actionData = AspireProjectActionData(appHosts, resources)
        val resolver = TestProjectFileResolver(appHostPath)
        val lookup = AspireProjectActionDataLookup(actionData, LocalEelDescriptor, resolver)
        val dataMap = emptyDataMap()
        val expected = listOf(appHostPath)

        lookup.findAppHost(dataMap)

        assertEquals(expected, resolver.requestedProjectFilePaths)
    }

    @Test
    fun `the resource is found by the project file from the resolver`() {
        val resource = testAspireResourceData("api")
        val resources = mapOf(apiKey to resource)
        val appHosts = emptyMap<AspirePathDto, AspireAppHostData>()
        val actionData = AspireProjectActionData(appHosts, resources)
        val resolver = TestProjectFileResolver(apiPath)
        val lookup = AspireProjectActionDataLookup(actionData, LocalEelDescriptor, resolver)
        val dataMap = emptyDataMap()

        val result = lookup.findResource(dataMap)

        assertEquals(resource, result)
    }

    @Test
    fun `nothing is found by the project file of another project from the resolver`() {
        val appHost = testAspireAppHostData("app-host")
        val appHosts = mapOf(appHostKey to appHost)
        val resources = emptyMap<AspirePathDto, AspireResourceData>()
        val actionData = AspireProjectActionData(appHosts, resources)
        val resolver = TestProjectFileResolver(apiPath)
        val lookup = AspireProjectActionDataLookup(actionData, LocalEelDescriptor, resolver)
        val dataMap = emptyDataMap()

        val result = lookup.findAppHost(dataMap)

        assertNull(result)
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    fun `the AppHost is found by its project file in another case on Windows`() {
        val appHost = testAspireAppHostData("app-host")
        val appHosts = mapOf(appHostKey to appHost)
        val resources = emptyMap<AspirePathDto, AspireResourceData>()
        val actionData = AspireProjectActionData(appHosts, resources)
        val upperCasePath = Path(appHostPath.toString().uppercase())
        val resolver = TestProjectFileResolver(upperCasePath)
        val lookup = AspireProjectActionDataLookup(actionData, LocalEelDescriptor, resolver)
        val dataMap = emptyDataMap()

        val result = lookup.findAppHost(dataMap)

        assertEquals(appHost, result)
    }

    @Test
    fun `the selected file is not used if the resolver is available`() {
        val resource = testAspireResourceData("api")
        val resources = mapOf(apiKey to resource)
        val appHosts = emptyMap<AspirePathDto, AspireAppHostData>()
        val actionData = AspireProjectActionData(appHosts, resources)
        val resolver = TestProjectFileResolver(null)
        val lookup = AspireProjectActionDataLookup(actionData, LocalEelDescriptor, resolver)
        val file = TestFile(apiPath.toString())
        val dataMap = selectedFiles(file)

        val result = lookup.findResource(dataMap)

        assertNull(result)
    }

    @Test
    fun `the resolver is not called if there are no AppHosts`() {
        val actionData = AspireProjectActionData.EMPTY
        val resolver = TestProjectFileResolver(appHostPath)
        val lookup = AspireProjectActionDataLookup(actionData, LocalEelDescriptor, resolver)
        val dataMap = emptyDataMap()

        lookup.findAppHost(dataMap)

        assertEquals(emptyList(), resolver.requestedProjectFilePaths)
    }

    @Test
    fun `there are no AppHosts and resources in empty data`() {
        val actionData = AspireProjectActionData.EMPTY
        val lookup = AspireProjectActionDataLookup(actionData, LocalEelDescriptor, null)

        val hasData = lookup.hasAppHosts || lookup.hasResources

        assertFalse(hasData)
    }

    @Test
    fun `without the resolver the resource is found by the selected project file`() {
        val resource = testAspireResourceData("api")
        val resources = mapOf(apiKey to resource)
        val appHosts = emptyMap<AspirePathDto, AspireAppHostData>()
        val actionData = AspireProjectActionData(appHosts, resources)
        val lookup = AspireProjectActionDataLookup(actionData, LocalEelDescriptor, null)
        val file = TestFile(FileUtil.toSystemIndependentName(apiPath.toString()))
        val dataMap = selectedFiles(file)

        val result = lookup.findResource(dataMap)

        assertEquals(resource, result)
    }

    @Test
    fun `without the resolver the AppHost is found by the single file if there is no file array`() {
        val appHost = testAspireAppHostData("app-host")
        val appHosts = mapOf(appHostKey to appHost)
        val resources = emptyMap<AspirePathDto, AspireResourceData>()
        val actionData = AspireProjectActionData(appHosts, resources)
        val lookup = AspireProjectActionDataLookup(actionData, LocalEelDescriptor, null)
        val file = TestFile(appHostPath.toString())
        val values = mapOf(CommonDataKeys.VIRTUAL_FILE to file)
        val dataMap = TestDataMap(values)

        val result = lookup.findAppHost(dataMap)

        assertEquals(appHost, result)
    }

    @Test
    fun `without the resolver nothing is found by the file of another project`() {
        val resource = testAspireResourceData("api")
        val resources = mapOf(apiKey to resource)
        val appHosts = emptyMap<AspirePathDto, AspireAppHostData>()
        val actionData = AspireProjectActionData(appHosts, resources)
        val lookup = AspireProjectActionDataLookup(actionData, LocalEelDescriptor, null)
        val file = TestFile(webPath.toString())
        val dataMap = selectedFiles(file)

        val result = lookup.findResource(dataMap)

        assertNull(result)
    }

    @Test
    fun `without the resolver nothing is found if several files are selected`() {
        val resource = testAspireResourceData("api")
        val resources = mapOf(apiKey to resource)
        val appHosts = emptyMap<AspirePathDto, AspireAppHostData>()
        val actionData = AspireProjectActionData(appHosts, resources)
        val lookup = AspireProjectActionDataLookup(actionData, LocalEelDescriptor, null)
        val apiFile = TestFile(apiPath.toString())
        val webFile = TestFile(webPath.toString())
        val dataMap = selectedFiles(apiFile, webFile)

        val result = lookup.findResource(dataMap)

        assertNull(result)
    }

    @Test
    fun `without the resolver nothing is found if several items are selected and only one has a file`() {
        val resource = testAspireResourceData("api")
        val resources = mapOf(apiKey to resource)
        val appHosts = emptyMap<AspirePathDto, AspireAppHostData>()
        val actionData = AspireProjectActionData(appHosts, resources)
        val lookup = AspireProjectActionDataLookup(actionData, LocalEelDescriptor, null)
        val file = TestFile(apiPath.toString())
        val files = arrayOf<VirtualFile>(file)
        val selectedItems = arrayOf<Any>(file, "node without a file")
        val values = mapOf(CommonDataKeys.VIRTUAL_FILE_ARRAY to files, PlatformCoreDataKeys.SELECTED_ITEMS to selectedItems)
        val dataMap = TestDataMap(values)

        val result = lookup.findResource(dataMap)

        assertNull(result)
    }

    @Test
    fun `without the resolver nothing is found if a directory is selected`() {
        val resource = testAspireResourceData("api")
        val resources = mapOf(apiKey to resource)
        val appHosts = emptyMap<AspirePathDto, AspireAppHostData>()
        val actionData = AspireProjectActionData(appHosts, resources)
        val lookup = AspireProjectActionDataLookup(actionData, LocalEelDescriptor, null)
        val directory = TestFile(apiPath.toString(), directory = true)
        val dataMap = selectedFiles(directory)

        val result = lookup.findResource(dataMap)

        assertNull(result)
    }

    @Test
    fun `without the resolver nothing is found if nothing is selected`() {
        val resource = testAspireResourceData("api")
        val resources = mapOf(apiKey to resource)
        val appHosts = emptyMap<AspirePathDto, AspireAppHostData>()
        val actionData = AspireProjectActionData(appHosts, resources)
        val lookup = AspireProjectActionDataLookup(actionData, LocalEelDescriptor, null)
        val dataMap = emptyDataMap()

        val result = lookup.findResource(dataMap)

        assertNull(result)
    }

    private fun emptyDataMap(): DataMap {
        val values = emptyMap<DataKey<*>, Any>()
        return TestDataMap(values)
    }

    private fun selectedFiles(vararg files: VirtualFile): DataMap {
        val fileArray = arrayOf(*files)
        val values = mapOf(CommonDataKeys.VIRTUAL_FILE_ARRAY to fileArray)
        return TestDataMap(values)
    }

    private class TestProjectFileResolver(private val projectFilePath: Path?) : AspireProjectFileResolver {
        val requestedProjectFilePaths = mutableListOf<Path>()

        override fun getProjectFilePath(dataMap: DataMap, projectFilePaths: Collection<Path>): Path? {
            requestedProjectFilePaths.addAll(projectFilePaths)
            return projectFilePath
        }
    }

    /**
     * A file that has no NIO path. It is similar to the file of a project node in JetBrains Client.
     */
    private class TestFile(private val filePath: String, private val directory: Boolean = false) :
        LightVirtualFile(filePath.substringAfterLast('/').substringAfterLast('\\')) {
        override fun getPath(): String = filePath

        override fun isDirectory(): Boolean = directory
    }
}
