package com.jetbrains.aspire.unit.resources.grpc

import com.jetbrains.aspire.grpc.resolveResourceServiceEndpointUrl
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ResourceServiceEndpointUrlTest {
    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        value = [
            "https://localhost:22057 | https://localhost:22057",
            "http://127.0.0.1:18889 | http://127.0.0.1:18889",
            "' https://localhost:22057 ' | https://localhost:22057",
            "https://localhost:22057;http://localhost:22058 | https://localhost:22057",
            "https://my_host:22057;http://localhost:22058 | http://localhost:22058",
            ";https://localhost:22057 | https://localhost:22057",
            "https://0.0.0.0:22057 | https://localhost:22057",
            "http://[::]:22057 | http://localhost:22057",
        ]
    )
    fun `connectable URL is selected from the endpoint value`(value: String, expectedUrl: String) {
        val url = resolveResourceServiceEndpointUrl(value)

        assertEquals(expectedUrl, url)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "",
            " ",
            "localhost:22057",
            "https://my_host:22057",
            "https://+:22057",
            "ftp://localhost:22057",
            "https://local host:22057",
        ]
    )
    fun `endpoint value without a connectable URL is rejected`(value: String) {
        val url = resolveResourceServiceEndpointUrl(value)

        assertNull(url)
    }
}
