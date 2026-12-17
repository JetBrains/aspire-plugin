@file:Suppress("UnstableApiUsage")

package com.jetbrains.aspire.dcp

import com.intellij.diagnostic.rethrowControlFlowException
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.diagnostic.trace
import com.intellij.openapi.project.Project
import com.jetbrains.aspire.sessions.*
import com.jetbrains.aspire.dcp.AspireSessionServer.Companion.BEARER_AUTH
import com.jetbrains.aspire.dcp.DcpErrors.AspireSessionNotFound
import com.jetbrains.aspire.extensions.StartSessionRequestHandler
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import kotlinx.coroutines.*
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.annotations.ApiStatus
import java.security.KeyStore
import java.util.UUID
import kotlin.io.path.Path

@ApiStatus.Internal
interface AspireSessionServerTlsConfig {
    val keyStore: KeyStore
    val keyAlias: String
    fun keyStorePassword(): CharArray
    fun privateKeyPassword(): CharArray
}

/**
 * An embedded Ktor (Netty) server implementing the Aspire DCP "IDE execution" protocol.
 *
 * @param sessionManager the manager session requests are forwarded to
 * @see <a href="https://github.com/dotnet/aspire/blob/main/docs/specs/IDE-execution.md">IDE execution</a>
 */
@ApiStatus.Internal
class AspireSessionServer(
    private val sessionManager: SessionManager,
    private val project: Project,
) {
    companion object {
        private val LOG = logger<AspireSessionServer>()

        private const val LOOPBACK_HOST = "127.0.0.1"

        private const val DCP_INSTANCE_ID_HEADER = "Microsoft-Developer-DCP-Instance-ID"
        private const val DCP_INSTANCE_ID_PREFIX_LENGTH = 5

        private const val BEARER_AUTH = "dcp-bearer"
        private const val BEARER_REALM = "Aspire DCP"

        private val SUPPORTED_PROTOCOL_VERSIONS = listOf("2024-04-23", "2025-10-01")

        internal fun getInfo(): Info = Info(
            SUPPORTED_PROTOCOL_VERSIONS,
            StartSessionRequestHandler.getSupportedSessionTypes().distinct(),
        )
    }

    private val lifecycleMutex = Mutex()
    private val token = UUID.randomUUID().toString()
    private var server: EmbeddedServer<NettyApplicationEngine, NettyApplicationEngine.Configuration>? = null
    private var tlsMaterial: AspireDcpTls.DcpTlsMaterial? = null

    /** Guards the single-consumer [SessionManager.sessionEvents] channel against double draining. */
    private val notifyMutex = Mutex()
    private var notifyJob: Job? = null

    /** Connection details for DCP clients, available after [start] completes and cleared by [stop]. */
    var endpoint: AspireSessionServerEndpoint? = null
        private set

    /**
     * Starts the server and suspends until its socket is bound and accepting connections, so callers
     * may launch the AppHost process (which connects immediately) only after this returns.
     * Idempotent: a second call while running is a no-op.
     */
    suspend fun start() {
        lifecycleMutex.withLock {
            if (server != null) return

            tlsMaterial = AspireDcpTls.getInstance(project).getOrComputeTlsMaterial()
            val isHttps = tlsMaterial?.tls != null

            LOG.trace { "Starting embedded DCP server on $LOOPBACK_HOST:0 (https=$isHttps)" }

            val embedded = buildServer()
            embedded.startSuspend(wait = false)
            val boundEndpoint = AspireSessionServerEndpoint(
                port = embedded.engine.resolvedConnectors().first().port,
                token = token,
                isHttps = isHttps,
                base64Cert = tlsMaterial?.base64Cert?.takeIf { isHttps },
            )
            server = embedded
            endpoint = boundEndpoint

            LOG.trace { "Embedded DCP server bound on $LOOPBACK_HOST:${boundEndpoint.port}" }
        }
    }

    /** Stops the server. Idempotent. */
    suspend fun stop() {
        lifecycleMutex.withLock {
            val embedded = server ?: return
            val port = endpoint?.port

            LOG.trace { "Stopping embedded DCP server on $LOOPBACK_HOST:$port" }

            server = null
            endpoint = null
            embedded.stopSuspend(gracePeriodMillis = 500, timeoutMillis = 1000)

            LOG.trace { "Embedded DCP server stopped on $LOOPBACK_HOST:$port" }
        }
    }

    private fun buildServer(): EmbeddedServer<NettyApplicationEngine, NettyApplicationEngine.Configuration> {
        val rootConfig = serverConfig {
            module {
                configureModule()
            }
        }

        return embeddedServer(Netty, rootConfig) {
            enableHttp2 = false

            val tls = tlsMaterial?.tls
            if (tls != null) {
                sslConnector(
                    keyStore = tls.keyStore,
                    keyAlias = tls.keyAlias,
                    keyStorePassword = { tls.keyStorePassword() },
                    privateKeyPassword = { tls.privateKeyPassword() },
                ) {
                    host = LOOPBACK_HOST
                    port = 0
                }
            } else {
                connector {
                    host = LOOPBACK_HOST
                    port = 0
                }
            }
        }
    }

    private fun Application.configureModule() {
        install(Authentication) {
            bearer(BEARER_AUTH) {
                realm = BEARER_REALM
                authenticate { credential ->
                    if (credential.token == token) UserIdPrincipal("dcp") else null
                }
            }
        }
        install(ContentNegotiation) {
            json(DcpJson)
        }
        install(WebSockets)

        routing {
            get("/info") {
                call.respond(getInfo())
            }

            authenticate(BEARER_AUTH) {
                route("/run_session") {
                    install(DcpApiVersionValidation) { supportedVersions = SUPPORTED_PROTOCOL_VERSIONS }

                    put { handleCreateSession(call) }

                    delete("/{sessionId}") { handleDeleteSession(call) }

                    webSocket("/notify") { handleNotify() }
                }
            }
        }
    }

    private suspend fun handleCreateSession(call: ApplicationCall) {
        val aspireHostId = aspireHostId(call) ?: return

        val session = try {
            call.receive<Session>()
        } catch (e: Exception) {
            rethrowControlFlowException(e)
            LOG.trace { "Failed to parse run session request: ${e.message}" }
            call.respond(HttpStatusCode.BadRequest)
            return
        }

        val (createdSessionId, errorCode) = createSession(aspireHostId, session)
        if (createdSessionId != null) {
            call.response.header(HttpHeaders.Location, "/run_session/$createdSessionId")
            call.respond(HttpStatusCode.Created, session)
            return
        }

        val error = errorCode?.let { DcpErrors.fromErrorCode(it) }
        call.respondWithError(error, "Unable to create a session")
    }

    private fun createSession(aspireHostId: String, session: Session): Pair<String?, ErrorCode?> {
        val launchConfiguration = when (val dcpLaunchConfiguration = session.launchConfigurations.singleOrNull()) {
            is ProjectLaunchConfiguration -> DotNetSessionLaunchConfiguration(
                Path(dcpLaunchConfiguration.projectPath),
                dcpLaunchConfiguration.mode == Mode.Debug,
                dcpLaunchConfiguration.launchProfile,
                dcpLaunchConfiguration.disableLaunchProfile == true,
                session.args,
                mapEnvironmentVariables(session),
            )

            is ProjectWithExternalBuildLaunchConfiguration -> ExternalBuildSessionLaunchConfiguration(
                Path(dcpLaunchConfiguration.projectPath),
                dcpLaunchConfiguration.mode == Mode.Debug,
                dcpLaunchConfiguration.launchProfile,
                dcpLaunchConfiguration.disableLaunchProfile == true,
                session.args,
                mapEnvironmentVariables(session),
                dcpLaunchConfiguration.buildConfiguration,
                dcpLaunchConfiguration.buildEnvironment,
                dcpLaunchConfiguration.buildWorkingDirectory?.let { Path(it) },
                dcpLaunchConfiguration.suppressBuild,
            )

            is AzureFunctionsLaunchConfiguration -> AzureFunctionsSessionLaunchConfiguration(
                Path(dcpLaunchConfiguration.projectPath),
                dcpLaunchConfiguration.mode == Mode.Debug,
                session.args,
                mapEnvironmentVariables(session),
            )

            is BrowserLaunchConfiguration -> toBrowserSessionLaunchConfiguration(dcpLaunchConfiguration, session)
                ?: return null to ErrorCode.UnsupportedBrowserDebugTarget

            null -> return null to ErrorCode.UnableToFindSupportedLaunchConfiguration
        }
        val request = CreateSessionRequest(aspireHostId, launchConfiguration)
        val response = sessionManager.createSession(request)

        return response.sessionId to response.error
    }

    /**
     * Converts a browser launch configuration of a Blazor WebAssembly app.
     *
     * The plugin supports only Blazor WebAssembly apps, where the web root is a `.csproj` file.
     * The function returns `null` for other browser targets, for example JavaScript apps.
     * The server rejects them immediately, because a session without a handler never terminates.
     */
    private fun toBrowserSessionLaunchConfiguration(
        dcpLaunchConfiguration: BrowserLaunchConfiguration,
        session: Session,
    ): BrowserSessionLaunchConfiguration? {
        val clientProjectPath = dcpLaunchConfiguration.webRoot
            ?.takeIf { it.endsWith(".csproj", ignoreCase = true) }
        val url = dcpLaunchConfiguration.url?.takeIf { it.isNotBlank() }
        if (clientProjectPath == null || url == null) {
            LOG.info("Browser debugging is not supported for the web root '${dcpLaunchConfiguration.webRoot}' and the URL '$url'")
            return null
        }

        return BrowserSessionLaunchConfiguration(
            Path(clientProjectPath),
            dcpLaunchConfiguration.mode == Mode.Debug,
            url,
            dcpLaunchConfiguration.browser,
            session.args,
            mapEnvironmentVariables(session),
        )
    }

    private fun mapEnvironmentVariables(session: Session): List<Pair<String, String>>? =
        session.env
            ?.filter { it.value != null }
            ?.map { it.name to it.value!! }

    private suspend fun handleDeleteSession(call: ApplicationCall) {
        val aspireHostId = aspireHostId(call) ?: return

        val sessionId = call.parameters["sessionId"]
        if (sessionId == null) {
            LOG.trace { "Unable to find a sessionId" }
            call.respond(HttpStatusCode.BadRequest)
            return
        }

        val (deletedSessionId, errorCode) = sessionManager.deleteSession(DeleteSessionRequest(aspireHostId, sessionId))
        if (deletedSessionId != null) {
            call.respond(HttpStatusCode.OK)
            return
        }

        val error = errorCode?.let { DcpErrors.fromErrorCode(it) }
        call.respondWithError(error, "Unable to delete a session")
    }

    /**
     * Streams session events over the notify WebSocket.
     *
     * The Bearer token is validated by the [BEARER_AUTH] [authenticate] block, and the api-version by
     * [DcpApiVersionValidation], before the HTTP upgrade. An unauthorized client is rejected with a 401
     * and one with an unsupported protocol version with a 400, so neither reaches this handler. DCP
     * always connects with a supported protocol version, so the latter only affects error paths.
     *
     * Delivery is best-effort (at-most-once): [SessionManager.sessionEvents] is the only buffer,
     * so an event already taken from the channel but still in flight inside [send] when the transport
     * dies (or when a reconnecting client displaces this connection) is lost. DCP recovers authoritative
     * state on reconnect, so this is acceptable.
     */
    private suspend fun DefaultWebSocketServerSession.handleNotify() {
        // Take over as the single consumer of the events channel; a previous notify connection (if
        // any) is cancelled so events are never split between two readers.
        val myJob = coroutineContext[Job]
        val previous = notifyMutex.withLock {
            val prev = notifyJob
            notifyJob = myJob
            prev
        }
        previous?.cancelAndJoin()

        try {
            val sender = launch {
                try {
                    for (event in sessionManager.sessionEvents) {
                        val frame = try {
                            SessionEventConverter.convertToFrame(DcpJson, event)
                        } catch (e: Exception) {
                            LOG.warn("Failed to serialize session event; dropping it", e)
                            continue
                        } ?: continue
                        send(Frame.Text(frame))
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    LOG.debug("Notify send loop ended", e)
                }
            }

            val reader = launch {
                for (frame in incoming) {
                    LOG.trace { "Ignoring unexpected inbound notify frame: ${frame.frameType}" }
                }
            }

            // Whichever side finishes first (client close, channel close, or a failed send) wins;
            // then both are torn down before the graceful close below.
            select {
                sender.onJoin {
                    LOG.debug("Notify send loop ended")
                }
                reader.onJoin {
                    LOG.debug("Notify receive loop ended")
                }
            }
            sender.cancelAndJoin()
            reader.cancelAndJoin()
        } finally {
            withContext(NonCancellable) {
                notifyMutex.withLock {
                    if (notifyJob === myJob) notifyJob = null
                }
                runCatching {
                    close(CloseReason(CloseReason.Codes.NORMAL, "Connection closed"))
                }
            }
        }
    }

    private suspend fun aspireHostId(call: ApplicationCall): String? {
        val dcpInstanceId = call.request.header(DCP_INSTANCE_ID_HEADER).orEmpty()
        val hostId = dcpInstanceId.take(DCP_INSTANCE_ID_PREFIX_LENGTH)
        if (hostId.isNotEmpty()) {
            return hostId
        }

        call.respond(HttpStatusCode.BadRequest, ErrorResponse(DcpErrors.InvalidAspireHostId.detail))

        return null
    }

    private suspend fun ApplicationCall.respondWithError(error: DcpError?, unexpectedMessage: String) {
        when {
            error == AspireSessionNotFound -> {
                respond(HttpStatusCode.NoContent)
                return
            }

            error?.kind == DcpErrorKind.CLIENT -> respond(
                HttpStatusCode.BadRequest,
                ErrorResponse(error.detail)
            )

            error?.kind == DcpErrorKind.SERVER -> respond(
                HttpStatusCode.InternalServerError,
                ErrorResponse(error.detail)
            )

            error == null -> respond(
                HttpStatusCode.InternalServerError,
                ErrorResponse(ErrorDetail("UnexpectedError", unexpectedMessage)),
            )
        }
    }
}
