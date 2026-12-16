package com.jetbrains.aspire.unit.actions

import com.jetbrains.aspire.actions.AspireProjectActionData
import com.jetbrains.aspire.unit.services.testAspireAppHostData
import com.jetbrains.aspire.unit.services.testAspireResourceData
import com.jetbrains.aspire.util.AspirePathDto
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import kotlin.io.path.Path
import kotlin.test.assertEquals

class AspireProjectActionDataTest {
    private val appHostPath = Path("").toAbsolutePath().resolve("AppHost/AppHost.csproj")
    private val apiPath = Path("").toAbsolutePath().resolve("Api/Api.csproj")

    @Test
    fun `the data with path keys survives serialization`() {
        val appHost = testAspireAppHostData("app-host")
        val resource = testAspireResourceData("api")
        val appHosts = mapOf(AspirePathDto.create(appHostPath) to appHost)
        val resources = mapOf(AspirePathDto.create(apiPath) to resource)
        val data = AspireProjectActionData(appHosts, resources)

        val result = Json.decodeFromString<AspireProjectActionData>(Json.encodeToString(data))

        assertEquals(data, result)
    }
}
