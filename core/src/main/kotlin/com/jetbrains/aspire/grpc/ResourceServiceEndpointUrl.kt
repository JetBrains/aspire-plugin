package com.jetbrains.aspire.grpc

import org.jetbrains.annotations.ApiStatus
import java.net.URI
import java.net.URISyntaxException

private val WILDCARD_HOSTS = setOf("0.0.0.0", "[::]")

/**
 * Selects the URL the IDE connects to from the value of the `ASPIRE_RESOURCE_SERVICE_ENDPOINT_URL` variable.
 *
 * The value can list several URLs separated by `;`; the first `http` or `https` URL with a host is used.
 * A wildcard host is replaced with `localhost`, since the IDE connects to the resource service on this machine.
 *
 * @return the URL to connect to, or `null` if the value has no URL the IDE can connect to
 */
@ApiStatus.Internal
fun resolveResourceServiceEndpointUrl(value: String): String? =
    value.split(';')
        .asSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .firstNotNullOfOrNull { toConnectableUrl(it) }

private fun toConnectableUrl(candidate: String): String? {
    val uri = try {
        URI(candidate)
    } catch (_: URISyntaxException) {
        return null
    }

    val scheme = uri.scheme ?: return null
    if (!scheme.equals("http", ignoreCase = true) && !scheme.equals("https", ignoreCase = true)) return null
    val host = uri.host ?: return null

    if (host !in WILDCARD_HOSTS) return candidate

    return URI(scheme, null, "localhost", uri.port, null, null, null).toString()
}
