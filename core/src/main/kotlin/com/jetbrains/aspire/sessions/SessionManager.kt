package com.jetbrains.aspire.sessions

import kotlinx.coroutines.channels.ReceiveChannel
import org.jetbrains.annotations.ApiStatus
import java.nio.file.Path

@ApiStatus.Internal
interface SessionManager {
    val sessionEvents: ReceiveChannel<SessionEvent>

    fun createSession(createSessionRequest: CreateSessionRequest): CreateSessionResponse

    fun deleteSession(deleteSessionRequest: DeleteSessionRequest): DeleteSessionResponse
}

@ApiStatus.Internal
enum class MessageLevel {
    Error,
    Info,
    Debug,
}

@ApiStatus.Internal
enum class ErrorCode {
    AspireAppHostNotFound,
    UnsupportedLaunchConfigurationType,
    AspireSessionNotFound,
    DotNetProjectNotFound,
    UnableToFindSupportedLaunchConfiguration,
    UnsupportedBrowserDebugTarget,
    Unexpected,
}

@ApiStatus.Internal
sealed interface SessionEvent

@ApiStatus.Internal
data class SessionProcessStarted(
    val id: String,
    val pid: Long
) : SessionEvent

@ApiStatus.Internal
data class SessionProcessTerminated(
    val id: String,
    val exitCode: Int
) : SessionEvent

@ApiStatus.Internal
data class SessionLogReceived(
    val id: String,
    val isStdErr: Boolean,
    val message: String
) : SessionEvent

@ApiStatus.Internal
data class SessionMessageReceived(
    val id: String,
    val level: MessageLevel,
    val message: String,
    val errorCode: ErrorCode?,
) : SessionEvent

@ApiStatus.Internal
data class CreateSessionRequest(
    val dcpInstancePrefix: String,
    val launchConfiguration: SessionLaunchConfiguration,
)

@ApiStatus.Internal
data class CreateSessionResponse(
    val sessionId: String?,
    val error: ErrorCode?
)

@ApiStatus.Internal
data class DeleteSessionRequest(
    val dcpInstancePrefix: String,
    val sessionId: String
)

@ApiStatus.Internal
data class DeleteSessionResponse(
    val sessionId: String?,
    val error: ErrorCode?
)

@ApiStatus.Internal
sealed interface SessionLaunchConfiguration {
    val projectPath: Path
    val debug: Boolean
    val args: List<String>?
    val envs: List<Pair<String, String>>?
}

@ApiStatus.Internal
data class DotNetSessionLaunchConfiguration(
    override val projectPath: Path,
    override val debug: Boolean,
    val launchProfile: String?,
    val disableLaunchProfile: Boolean,
    override val args: List<String>?,
    override val envs: List<Pair<String, String>>?
) : SessionLaunchConfiguration

@ApiStatus.Internal
data class ExternalBuildSessionLaunchConfiguration(
    override val projectPath: Path,
    override val debug: Boolean,
    val launchProfile: String?,
    val disableLaunchProfile: Boolean,
    override val args: List<String>?,
    override val envs: List<Pair<String, String>>?,
    val buildConfiguration: String?,
    val buildEnvironment: Map<String, String>?,
    val buildWorkingDirectory: Path?,
    val suppressBuild: Boolean,
) : SessionLaunchConfiguration

@ApiStatus.Internal
data class AzureFunctionsSessionLaunchConfiguration(
    override val projectPath: Path,
    override val debug: Boolean,
    override val args: List<String>?,
    override val envs: List<Pair<String, String>>?
) : SessionLaunchConfiguration

/**
 * A launch configuration that debugs a Blazor WebAssembly client in a browser.
 *
 * @property projectPath the path to the client project of the Blazor WebAssembly app
 * @property url the URL that the browser opens
 * @property browser the browser name from the AppHost, for example `msedge` or `chrome`
 */
@ApiStatus.Internal
data class BrowserSessionLaunchConfiguration(
    override val projectPath: Path,
    override val debug: Boolean,
    val url: String,
    val browser: String?,
    override val args: List<String>?,
    override val envs: List<Pair<String, String>>?
) : SessionLaunchConfiguration
