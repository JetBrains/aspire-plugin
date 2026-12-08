package com.jetbrains.aspire.run.config

import com.intellij.openapi.diagnostic.logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jetbrains.annotations.ApiStatus
import java.nio.file.InvalidPathException
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readText

@ApiStatus.Internal
const val ASPIRE_CONFIG_JSON_NAME = "aspire.config.json"

private val LOG = logger<AspireConfigJson>()

private val json by lazy {
    Json { ignoreUnknownKeys = true }
}

/**
 * Model of the `aspire.config.json` file.
 *
 * Only [appHost] is modeled here; IDE-specific parts (for example, the `profiles` of a file-based app host
 * in Rider) are read by the code that needs them.
 *
 * Example:
 * ```json
 * {
 *   "appHost": { "path": "apphost.ts", "language": "typescript/nodejs" },
 *   "sdk": { "version": "17.0.0" }
 * }
 * ```
 */
@Serializable
internal data class AspireConfigJson(
    @SerialName("appHost") val appHost: AppHost? = null
) {
    @Serializable
    internal data class AppHost(
        @SerialName("path") val path: String? = null
    )
}

/**
 * Reads the [ASPIRE_CONFIG_JSON_NAME] file at [configPath] and returns its `appHost.path`, resolved against
 * the directory of the file and normalized.
 *
 * Returns `null` if the file doesn't exist, can't be parsed, or doesn't specify an app host path.
 */
internal suspend fun readAspireConfigAppHostPath(configPath: Path): Path? {
    val config = withContext(Dispatchers.IO) {
        if (!configPath.exists()) return@withContext null

        runCatching { json.decodeFromString<AspireConfigJson>(configPath.readText()) }
            .onFailure { LOG.warn("Unable to parse $configPath", it) }
            .getOrNull()
    } ?: return null

    val appHostPath = config.appHost?.path?.takeIf { it.isNotBlank() } ?: return null
    return try {
        configPath.parent?.resolve(appHostPath)?.normalize()
    } catch (e: InvalidPathException) {
        LOG.warn("Invalid app host path \"$appHostPath\" in $configPath", e)
        null
    }
}
