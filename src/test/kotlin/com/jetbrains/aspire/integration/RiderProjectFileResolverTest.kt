package com.jetbrains.aspire.integration

import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.platform.backend.workspace.WorkspaceModel
import com.jetbrains.aspire.rider.actions.dashboard.RiderProjectFileResolver
import com.jetbrains.aspire.unit.actions.dashboard.TestDataMap
import com.jetbrains.rider.projectView.ProjectModelDataKeys
import com.jetbrains.rider.projectView.workspace.ProjectModelEntity
import com.jetbrains.rider.projectView.workspace.getProjectModelEntities
import com.jetbrains.rider.test.annotations.Solution
import com.jetbrains.rider.test.annotations.TestSettings
import com.jetbrains.rider.test.enums.BuildTool
import com.jetbrains.rider.test.enums.sdk.SdkVersion
import com.jetbrains.rider.test.junit5.base.PerClassSolutionTestBase
import com.jetbrains.rider.test.shared.constants.TeamCityTags
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertNull

@TestSettings(sdkVersion = SdkVersion.AUTODETECT, buildTool = BuildTool.AUTODETECT)
@Tag(TeamCityTags.General.Season)
@Solution("DefaultAspireSolution")
class RiderProjectFileResolverTest : PerClassSolutionTestBase() {
    private val appHostPath: Path
        get() = activeSolutionDirectory.resolve("DefaultAspireSolution.AppHost/DefaultAspireSolution.AppHost.csproj")

    private val apiServicePath: Path
        get() = activeSolutionDirectory.resolve("DefaultAspireSolution.ApiService/DefaultAspireSolution.ApiService.csproj")

    @Test
    fun `the project file of the selected project is its absolute path`() {
        val projectEntity = projectEntity(appHostPath)
        val projectEntities = arrayOf(projectEntity)
        val values = mapOf(CommonDataKeys.PROJECT to project, ProjectModelDataKeys.PROJECT_MODEL_ENTITY_ARRAY to projectEntities)
        val dataMap = TestDataMap(values)
        val resolver = RiderProjectFileResolver()

        val result = resolver.getProjectFilePath(dataMap, listOf(appHostPath))

        assertEquals(appHostPath.toAbsolutePath(), result)
    }

    @Test
    fun `there is no project file if several projects are selected`() {
        val appHostEntity = projectEntity(appHostPath)
        val apiServiceEntity = projectEntity(apiServicePath)
        val projectEntities = arrayOf(appHostEntity, apiServiceEntity)
        val values = mapOf(CommonDataKeys.PROJECT to project, ProjectModelDataKeys.PROJECT_MODEL_ENTITY_ARRAY to projectEntities)
        val dataMap = TestDataMap(values)
        val resolver = RiderProjectFileResolver()

        val result = resolver.getProjectFilePath(dataMap, listOf(appHostPath))

        assertNull(result)
    }

    @Test
    fun `there is no project file without a project in the data context`() {
        val projectEntity = projectEntity(appHostPath)
        val projectEntities = arrayOf(projectEntity)
        val values = mapOf(ProjectModelDataKeys.PROJECT_MODEL_ENTITY_ARRAY to projectEntities)
        val dataMap = TestDataMap(values)
        val resolver = RiderProjectFileResolver()

        val result = resolver.getProjectFilePath(dataMap, listOf(appHostPath))

        assertNull(result)
    }

    private fun projectEntity(projectFilePath: Path): ProjectModelEntity =
        WorkspaceModel.getInstance(project).getProjectModelEntities(projectFilePath, project).single()
}
