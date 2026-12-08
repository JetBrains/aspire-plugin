package com.jetbrains.aspire.worker

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable
import org.jetbrains.annotations.ApiStatus

@ApiStatus.Internal
interface AspireResourceModel {
    val id: AspireResourceId
    val data: StateFlow<AspireResourceData>
    val childrenResources: StateFlow<List<AspireResourceModel>>
    val logFlow: SharedFlow<AspireResourceLogEntry>
}

@ApiStatus.Internal
@Serializable
data class AspireResourceData(
    val id: AspireResourceId,
    val uid: String,
    val name: String,
    val kind: ResourceKind,
    val launchConfigurationType: ResourceLaunchConfigurationType,
    val resourceType: String,
    val resourceTypeDisplayName: String,
    val displayName: String,
    val state: ResourceState?,
    val stateStyle: ResourceStateStyle?,
    val isHidden: Boolean,
    val healthStatus: ResourceHealthStatus?,
    val urls: List<ResourceUrl>,
    val environment: List<ResourceEnvironmentVariable>,
    val volumes: List<ResourceVolume>,
    val relationships: List<ResourceRelationship>,
    val parentName: String?,
    val commands: List<ResourceCommand>,
    val createdAt: LocalDateTime?,
    val startedAt: LocalDateTime?,
    val stoppedAt: LocalDateTime?,
    val exitCode: AspireResourceProperty<Int>?,
    val pid: AspireResourceProperty<Int>?,
    val projectPath: AspireResourceProperty<AspirePath>?,
    val executablePath: AspireResourceProperty<AspirePath>?,
    val executableWorkDir: AspireResourceProperty<AspirePath>?,
    val args: AspireResourceProperty<String>?,
    val containerImage: AspireResourceProperty<String>?,
    val containerId: AspireResourceProperty<String>?,
    val containerPorts: AspireResourceProperty<String>?,
    val containerCommand: AspireResourceProperty<String>?,
    val containerArgs: AspireResourceProperty<String>?,
    val containerLifetime: AspireResourceProperty<String>?,
    val connectionString: AspireResourceProperty<String>?,
    val source: AspireResourceProperty<String>?,
    val value: AspireResourceProperty<String>?,
    val isTerminalEnabled: Boolean
)

@ApiStatus.Internal
@Serializable
data class AspireResourceProperty<T>(val value: T, val isSensitive: Boolean)

@ApiStatus.Internal
@Serializable
enum class ResourceKind {
    Project,
    Container,
    Executable,
    Parameter,
    ExternalService,
    MongoDB,
    MySql,
    Postgres,
    SqlServer,
    AzureStorageResource,
    Unknown
}

@ApiStatus.Internal
@Serializable
enum class ResourceLaunchConfigurationType {
    Project,
    AzureFunctions,
    Unknown
}

@ApiStatus.Internal
@Serializable
enum class ResourceState {
    Building,
    Starting,
    Running,
    FailedToStart,
    RuntimeUnhealthy,
    Stopping,
    Exited,
    Finished,
    Waiting,
    NotStarted,
    Hidden,
    Unknown
}

@ApiStatus.Internal
@Serializable
enum class ResourceStateStyle {
    Success,
    Info,
    Warning,
    Error,
    Unknown
}

@ApiStatus.Internal
@Serializable
enum class ResourceHealthStatus {
    Healthy,
    Unhealthy,
    Degraded
}

@ApiStatus.Internal
@Serializable
data class ResourceUrl(
    val endpointName: String?,
    val fullUrl: String,
    val isInternal: Boolean,
    val isInactive: Boolean,
    val sortOrder: Int,
    val displayName: String
)

@ApiStatus.Internal
@Serializable
data class ResourceEnvironmentVariable(
    val key: String,
    val value: String?
)

@ApiStatus.Internal
@Serializable
data class ResourceVolume(
    val source: String,
    val target: String,
    val mountType: String,
    val isReadOnly: Boolean
)

@ApiStatus.Internal
@Serializable
data class ResourceRelationship(
    val resourceName: String,
    val type: String
)

@ApiStatus.Internal
@Serializable
data class AspireResourceLogEntry(val text: String, val isStdErr: Boolean)
