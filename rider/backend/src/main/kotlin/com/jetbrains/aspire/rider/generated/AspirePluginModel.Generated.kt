@file:Suppress("EXPERIMENTAL_API_USAGE","EXPERIMENTAL_UNSIGNED_LITERALS","PackageDirectoryMismatch","UnusedImport","unused","LocalVariableName","CanBeVal","PropertyName","EnumEntryName","ClassName","ObjectPropertyName","UnnecessaryVariable","SpellCheckingInspection")
package com.jetbrains.aspire.rider.generated

import com.jetbrains.rd.framework.*
import com.jetbrains.rd.framework.base.*
import com.jetbrains.rd.framework.impl.*

import com.jetbrains.rd.util.lifetime.*
import com.jetbrains.rd.util.reactive.*
import com.jetbrains.rd.util.string.*
import com.jetbrains.rd.util.*
import kotlin.time.Duration
import kotlin.reflect.KClass
import kotlin.jvm.JvmStatic



/**
 * #### Generated from [AspirePluginModel.kt:10]
 */
class AspirePluginModel private constructor(
    private val _getProjectOutputType: RdCall<com.jetbrains.rd.ide.model.RdPath, String?>,
    private val _referenceProjectsFromAppHost: RdCall<ReferenceProjectsFromAppHostRequest, ReferenceProjectsFromAppHostResponse?>,
    private val _referenceServiceDefaultsFromProjects: RdCall<ReferenceServiceDefaultsFromProjectsRequest, ReferenceServiceDefaultsFromProjectsResponse?>,
    private val _getReferencedProjectsFromAppHost: RdCall<GetReferencedProjectsFromAppHostRequest, GetReferencedProjectsFromAppHostResponse?>,
    private val _getProjectsTargetFrameworks: RdCall<GetProjectsTargetFrameworksRequest, GetProjectsTargetFrameworksResponse?>,
    private val _installNuGetPackage: RdCall<InstallNuGetPackageRequest, Unit>,
    private val _startAspireHost: RdCall<StartAspireHostRequest, StartAspireHostResponse>,
    private val _stopAspireHost: RdCall<StopAspireHostRequest, Unit>,
    private val _unitTestRunCancelled: RdSignal<String>,
    private val _executeResourceCommand: RdSignal<ExecuteResourceCommandRequest>,
    private val _resources: RdMap<String, AspireRdResource>
) : RdExtBase() {
    //companion
    
    companion object : ISerializersOwner {
        
        override fun registerSerializersCore(serializers: ISerializers)  {
            val classLoader = javaClass.classLoader
            serializers.register(LazyCompanionMarshaller(RdId(-4748479939684696606), classLoader, "com.jetbrains.aspire.rider.generated.ReferenceProjectsFromAppHostRequest"))
            serializers.register(LazyCompanionMarshaller(RdId(371074459503752014), classLoader, "com.jetbrains.aspire.rider.generated.ReferenceProjectsFromAppHostResponse"))
            serializers.register(LazyCompanionMarshaller(RdId(8169256003235604124), classLoader, "com.jetbrains.aspire.rider.generated.ReferenceServiceDefaultsFromProjectsRequest"))
            serializers.register(LazyCompanionMarshaller(RdId(-5007480931577060908), classLoader, "com.jetbrains.aspire.rider.generated.ReferenceServiceDefaultsFromProjectsResponse"))
            serializers.register(LazyCompanionMarshaller(RdId(-2857445708302516858), classLoader, "com.jetbrains.aspire.rider.generated.GetReferencedProjectsFromAppHostRequest"))
            serializers.register(LazyCompanionMarshaller(RdId(3652903411222669354), classLoader, "com.jetbrains.aspire.rider.generated.GetReferencedProjectsFromAppHostResponse"))
            serializers.register(LazyCompanionMarshaller(RdId(1950270621882930284), classLoader, "com.jetbrains.aspire.rider.generated.GetProjectsTargetFrameworksRequest"))
            serializers.register(LazyCompanionMarshaller(RdId(-7973999944647292340), classLoader, "com.jetbrains.aspire.rider.generated.ProjectTargetFrameworks"))
            serializers.register(LazyCompanionMarshaller(RdId(5118157057295117828), classLoader, "com.jetbrains.aspire.rider.generated.GetProjectsTargetFrameworksResponse"))
            serializers.register(LazyCompanionMarshaller(RdId(-4945821773820548560), classLoader, "com.jetbrains.aspire.rider.generated.InstallNuGetPackageRequest"))
            serializers.register(LazyCompanionMarshaller(RdId(4011588048384607098), classLoader, "com.jetbrains.aspire.rider.generated.StartAspireHostRequest"))
            serializers.register(LazyCompanionMarshaller(RdId(-7704547362275130218), classLoader, "com.jetbrains.aspire.rider.generated.AspireHostEnvironmentVariable"))
            serializers.register(LazyCompanionMarshaller(RdId(-4767979015991107402), classLoader, "com.jetbrains.aspire.rider.generated.StartAspireHostResponse"))
            serializers.register(LazyCompanionMarshaller(RdId(-2676024516763561580), classLoader, "com.jetbrains.aspire.rider.generated.StopAspireHostRequest"))
            serializers.register(LazyCompanionMarshaller(RdId(4955767770943235145), classLoader, "com.jetbrains.aspire.rider.generated.AspireRdSessionLaunchMode"))
            serializers.register(LazyCompanionMarshaller(RdId(2252619661035664773), classLoader, "com.jetbrains.aspire.rider.generated.AspireRdResourceKind"))
            serializers.register(LazyCompanionMarshaller(RdId(9193025171028044532), classLoader, "com.jetbrains.aspire.rider.generated.ExecuteResourceCommandRequest"))
            serializers.register(LazyCompanionMarshaller(RdId(7139439153939830353), classLoader, "com.jetbrains.aspire.rider.generated.AspireRdResource"))
            serializers.register(LazyCompanionMarshaller(RdId(-1462618248788339782), classLoader, "com.jetbrains.aspire.rider.generated.AspireRdResourceCommand"))
            serializers.register(LazyCompanionMarshaller(RdId(-3955766802724894528), classLoader, "com.jetbrains.aspire.rider.generated.AspireRdResourceState"))
            serializers.register(LazyCompanionMarshaller(RdId(-1650320576908436271), classLoader, "com.jetbrains.aspire.rider.generated.AspireRdResourceStateStyle"))
            serializers.register(LazyCompanionMarshaller(RdId(170121867097817695), classLoader, "com.jetbrains.aspire.rider.generated.AspireRdResourceHealthStatus"))
            serializers.register(LazyCompanionMarshaller(RdId(51593376884688119), classLoader, "com.jetbrains.aspire.rider.generated.AspireRdResourceCommandState"))
        }
        
        
        
        
        private val __StringNullableSerializer = FrameworkMarshallers.String.nullable()
        private val __ReferenceProjectsFromAppHostResponseNullableSerializer = ReferenceProjectsFromAppHostResponse.nullable()
        private val __ReferenceServiceDefaultsFromProjectsResponseNullableSerializer = ReferenceServiceDefaultsFromProjectsResponse.nullable()
        private val __GetReferencedProjectsFromAppHostResponseNullableSerializer = GetReferencedProjectsFromAppHostResponse.nullable()
        private val __GetProjectsTargetFrameworksResponseNullableSerializer = GetProjectsTargetFrameworksResponse.nullable()
        
        const val serializationHash = 7696780576105108070L
        
    }
    override val serializersOwner: ISerializersOwner get() = AspirePluginModel
    override val serializationHash: Long get() = AspirePluginModel.serializationHash
    
    //fields
    val getProjectOutputType: IRdCall<com.jetbrains.rd.ide.model.RdPath, String?> get() = _getProjectOutputType
    val referenceProjectsFromAppHost: IRdCall<ReferenceProjectsFromAppHostRequest, ReferenceProjectsFromAppHostResponse?> get() = _referenceProjectsFromAppHost
    val referenceServiceDefaultsFromProjects: IRdCall<ReferenceServiceDefaultsFromProjectsRequest, ReferenceServiceDefaultsFromProjectsResponse?> get() = _referenceServiceDefaultsFromProjects
    val getReferencedProjectsFromAppHost: IRdCall<GetReferencedProjectsFromAppHostRequest, GetReferencedProjectsFromAppHostResponse?> get() = _getReferencedProjectsFromAppHost
    val getProjectsTargetFrameworks: IRdCall<GetProjectsTargetFrameworksRequest, GetProjectsTargetFrameworksResponse?> get() = _getProjectsTargetFrameworks
    val installNuGetPackage: IRdCall<InstallNuGetPackageRequest, Unit> get() = _installNuGetPackage
    val startAspireHost: IRdEndpoint<StartAspireHostRequest, StartAspireHostResponse> get() = _startAspireHost
    val stopAspireHost: IRdEndpoint<StopAspireHostRequest, Unit> get() = _stopAspireHost
    val unitTestRunCancelled: IAsyncSource<String> get() = _unitTestRunCancelled
    val executeResourceCommand: IAsyncSource<ExecuteResourceCommandRequest> get() = _executeResourceCommand
    val resources: IMutableViewableMap<String, AspireRdResource> get() = _resources
    //methods
    //initializer
    init {
        _resources.optimizeNested = true
    }
    
    init {
        _installNuGetPackage.async = true
        _startAspireHost.async = true
        _stopAspireHost.async = true
        _unitTestRunCancelled.async = true
        _executeResourceCommand.async = true
    }
    
    init {
        bindableChildren.add("getProjectOutputType" to _getProjectOutputType)
        bindableChildren.add("referenceProjectsFromAppHost" to _referenceProjectsFromAppHost)
        bindableChildren.add("referenceServiceDefaultsFromProjects" to _referenceServiceDefaultsFromProjects)
        bindableChildren.add("getReferencedProjectsFromAppHost" to _getReferencedProjectsFromAppHost)
        bindableChildren.add("getProjectsTargetFrameworks" to _getProjectsTargetFrameworks)
        bindableChildren.add("installNuGetPackage" to _installNuGetPackage)
        bindableChildren.add("startAspireHost" to _startAspireHost)
        bindableChildren.add("stopAspireHost" to _stopAspireHost)
        bindableChildren.add("unitTestRunCancelled" to _unitTestRunCancelled)
        bindableChildren.add("executeResourceCommand" to _executeResourceCommand)
        bindableChildren.add("resources" to _resources)
    }
    
    //secondary constructor
    internal constructor(
    ) : this(
        RdCall<com.jetbrains.rd.ide.model.RdPath, String?>(com.jetbrains.rd.ide.model.RdPath, __StringNullableSerializer),
        RdCall<ReferenceProjectsFromAppHostRequest, ReferenceProjectsFromAppHostResponse?>(ReferenceProjectsFromAppHostRequest, __ReferenceProjectsFromAppHostResponseNullableSerializer),
        RdCall<ReferenceServiceDefaultsFromProjectsRequest, ReferenceServiceDefaultsFromProjectsResponse?>(ReferenceServiceDefaultsFromProjectsRequest, __ReferenceServiceDefaultsFromProjectsResponseNullableSerializer),
        RdCall<GetReferencedProjectsFromAppHostRequest, GetReferencedProjectsFromAppHostResponse?>(GetReferencedProjectsFromAppHostRequest, __GetReferencedProjectsFromAppHostResponseNullableSerializer),
        RdCall<GetProjectsTargetFrameworksRequest, GetProjectsTargetFrameworksResponse?>(GetProjectsTargetFrameworksRequest, __GetProjectsTargetFrameworksResponseNullableSerializer),
        RdCall<InstallNuGetPackageRequest, Unit>(InstallNuGetPackageRequest, FrameworkMarshallers.Void),
        RdCall<StartAspireHostRequest, StartAspireHostResponse>(StartAspireHostRequest, StartAspireHostResponse),
        RdCall<StopAspireHostRequest, Unit>(StopAspireHostRequest, FrameworkMarshallers.Void),
        RdSignal<String>(FrameworkMarshallers.String),
        RdSignal<ExecuteResourceCommandRequest>(ExecuteResourceCommandRequest),
        RdMap<String, AspireRdResource>(FrameworkMarshallers.String, AspireRdResource)
    )
    
    //equals trait
    //hash code trait
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("AspirePluginModel (")
        printer.indent {
            print("getProjectOutputType = "); _getProjectOutputType.print(printer); println()
            print("referenceProjectsFromAppHost = "); _referenceProjectsFromAppHost.print(printer); println()
            print("referenceServiceDefaultsFromProjects = "); _referenceServiceDefaultsFromProjects.print(printer); println()
            print("getReferencedProjectsFromAppHost = "); _getReferencedProjectsFromAppHost.print(printer); println()
            print("getProjectsTargetFrameworks = "); _getProjectsTargetFrameworks.print(printer); println()
            print("installNuGetPackage = "); _installNuGetPackage.print(printer); println()
            print("startAspireHost = "); _startAspireHost.print(printer); println()
            print("stopAspireHost = "); _stopAspireHost.print(printer); println()
            print("unitTestRunCancelled = "); _unitTestRunCancelled.print(printer); println()
            print("executeResourceCommand = "); _executeResourceCommand.print(printer); println()
            print("resources = "); _resources.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    override fun deepClone(): AspirePluginModel   {
        return AspirePluginModel(
            _getProjectOutputType.deepClonePolymorphic(),
            _referenceProjectsFromAppHost.deepClonePolymorphic(),
            _referenceServiceDefaultsFromProjects.deepClonePolymorphic(),
            _getReferencedProjectsFromAppHost.deepClonePolymorphic(),
            _getProjectsTargetFrameworks.deepClonePolymorphic(),
            _installNuGetPackage.deepClonePolymorphic(),
            _startAspireHost.deepClonePolymorphic(),
            _stopAspireHost.deepClonePolymorphic(),
            _unitTestRunCancelled.deepClonePolymorphic(),
            _executeResourceCommand.deepClonePolymorphic(),
            _resources.deepClonePolymorphic()
        )
    }
    //contexts
    //threading
    override val extThreading: ExtThreadingKind get() = ExtThreadingKind.Default
}
val com.jetbrains.rd.ide.model.Solution.aspirePluginModel get() = getOrCreateExtension("aspirePluginModel", ::AspirePluginModel)



/**
 * #### Generated from [AspirePluginModel.kt:64]
 */
data class AspireHostEnvironmentVariable (
    val key: String,
    val value: String
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeString(key)
        buffer.writeString(value)
    }
    //companion
    
    companion object : IMarshaller<AspireHostEnvironmentVariable> {
        override val _type: KClass<AspireHostEnvironmentVariable> = AspireHostEnvironmentVariable::class
        override val id: RdId get() = RdId(-7704547362275130218)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): AspireHostEnvironmentVariable  {
            val key = buffer.readString()
            val value = buffer.readString()
            return AspireHostEnvironmentVariable(key, value)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: AspireHostEnvironmentVariable)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as AspireHostEnvironmentVariable
        
        if (key != other.key) return false
        if (value != other.value) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + key.hashCode()
        __r = __r*31 + value.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("AspireHostEnvironmentVariable (")
        printer.indent {
            print("key = "); key.print(printer); println()
            print("value = "); value.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [AspirePluginModel.kt:103]
 */
data class AspireRdResource (
    val name: String,
    val displayName: @com.intellij.openapi.util.NlsSafe String,
    val kind: AspireRdResourceKind,
    val state: AspireRdResourceState?,
    val stateStyle: AspireRdResourceStateStyle?,
    val healthStatus: AspireRdResourceHealthStatus?,
    val exitCode: Int?,
    val commands: List<AspireRdResourceCommand>
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeString(name)
        buffer.writeString(displayName)
        buffer.writeEnum(kind)
        buffer.writeNullable(state) { buffer.writeEnum(it) }
        buffer.writeNullable(stateStyle) { buffer.writeEnum(it) }
        buffer.writeNullable(healthStatus) { buffer.writeEnum(it) }
        buffer.writeNullable(exitCode) { buffer.writeInt(it) }
        buffer.writeList(commands) { v -> AspireRdResourceCommand.write(ctx, buffer, v) }
    }
    //companion
    
    companion object : IMarshaller<AspireRdResource> {
        override val _type: KClass<AspireRdResource> = AspireRdResource::class
        override val id: RdId get() = RdId(7139439153939830353)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): AspireRdResource  {
            val name = buffer.readString()
            val displayName = buffer.readString()
            val kind = buffer.readEnum<AspireRdResourceKind>()
            val state = buffer.readNullable { buffer.readEnum<AspireRdResourceState>() }
            val stateStyle = buffer.readNullable { buffer.readEnum<AspireRdResourceStateStyle>() }
            val healthStatus = buffer.readNullable { buffer.readEnum<AspireRdResourceHealthStatus>() }
            val exitCode = buffer.readNullable { buffer.readInt() }
            val commands = buffer.readList { AspireRdResourceCommand.read(ctx, buffer) }
            return AspireRdResource(name, displayName, kind, state, stateStyle, healthStatus, exitCode, commands)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: AspireRdResource)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as AspireRdResource
        
        if (name != other.name) return false
        if (displayName != other.displayName) return false
        if (kind != other.kind) return false
        if (state != other.state) return false
        if (stateStyle != other.stateStyle) return false
        if (healthStatus != other.healthStatus) return false
        if (exitCode != other.exitCode) return false
        if (commands != other.commands) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + name.hashCode()
        __r = __r*31 + displayName.hashCode()
        __r = __r*31 + kind.hashCode()
        __r = __r*31 + if (state != null) state.hashCode() else 0
        __r = __r*31 + if (stateStyle != null) stateStyle.hashCode() else 0
        __r = __r*31 + if (healthStatus != null) healthStatus.hashCode() else 0
        __r = __r*31 + if (exitCode != null) exitCode.hashCode() else 0
        __r = __r*31 + commands.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("AspireRdResource (")
        printer.indent {
            print("name = "); name.print(printer); println()
            print("displayName = "); displayName.print(printer); println()
            print("kind = "); kind.print(printer); println()
            print("state = "); state.print(printer); println()
            print("stateStyle = "); stateStyle.print(printer); println()
            print("healthStatus = "); healthStatus.print(printer); println()
            print("exitCode = "); exitCode.print(printer); println()
            print("commands = "); commands.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [AspirePluginModel.kt:137]
 */
data class AspireRdResourceCommand (
    val name: String,
    val displayName: @com.intellij.openapi.util.NlsSafe String,
    val state: AspireRdResourceCommandState
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeString(name)
        buffer.writeString(displayName)
        buffer.writeEnum(state)
    }
    //companion
    
    companion object : IMarshaller<AspireRdResourceCommand> {
        override val _type: KClass<AspireRdResourceCommand> = AspireRdResourceCommand::class
        override val id: RdId get() = RdId(-1462618248788339782)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): AspireRdResourceCommand  {
            val name = buffer.readString()
            val displayName = buffer.readString()
            val state = buffer.readEnum<AspireRdResourceCommandState>()
            return AspireRdResourceCommand(name, displayName, state)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: AspireRdResourceCommand)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as AspireRdResourceCommand
        
        if (name != other.name) return false
        if (displayName != other.displayName) return false
        if (state != other.state) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + name.hashCode()
        __r = __r*31 + displayName.hashCode()
        __r = __r*31 + state.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("AspireRdResourceCommand (")
        printer.indent {
            print("name = "); name.print(printer); println()
            print("displayName = "); displayName.print(printer); println()
            print("state = "); state.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [AspirePluginModel.kt:140]
 */
enum class AspireRdResourceCommandState {
    Enabled, 
    Disabled, 
    Hidden;
    
    companion object : IMarshaller<AspireRdResourceCommandState> {
        val marshaller = FrameworkMarshallers.enum<AspireRdResourceCommandState>()
        
        
        override val _type: KClass<AspireRdResourceCommandState> = AspireRdResourceCommandState::class
        override val id: RdId get() = RdId(51593376884688119)
        
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): AspireRdResourceCommandState {
            return marshaller.read(ctx, buffer)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: AspireRdResourceCommandState)  {
            marshaller.write(ctx, buffer, value)
        }
    }
}


/**
 * #### Generated from [AspirePluginModel.kt:128]
 */
enum class AspireRdResourceHealthStatus {
    Healthy, 
    Unhealthy, 
    Degraded;
    
    companion object : IMarshaller<AspireRdResourceHealthStatus> {
        val marshaller = FrameworkMarshallers.enum<AspireRdResourceHealthStatus>()
        
        
        override val _type: KClass<AspireRdResourceHealthStatus> = AspireRdResourceHealthStatus::class
        override val id: RdId get() = RdId(170121867097817695)
        
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): AspireRdResourceHealthStatus {
            return marshaller.read(ctx, buffer)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: AspireRdResourceHealthStatus)  {
            marshaller.write(ctx, buffer, value)
        }
    }
}


/**
 * #### Generated from [AspirePluginModel.kt:82]
 */
enum class AspireRdResourceKind {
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
    BlazorWasmApp, 
    Unknown;
    
    companion object : IMarshaller<AspireRdResourceKind> {
        val marshaller = FrameworkMarshallers.enum<AspireRdResourceKind>()
        
        
        override val _type: KClass<AspireRdResourceKind> = AspireRdResourceKind::class
        override val id: RdId get() = RdId(2252619661035664773)
        
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): AspireRdResourceKind {
            return marshaller.read(ctx, buffer)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: AspireRdResourceKind)  {
            marshaller.write(ctx, buffer, value)
        }
    }
}


/**
 * #### Generated from [AspirePluginModel.kt:107]
 */
enum class AspireRdResourceState {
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
    Unknown;
    
    companion object : IMarshaller<AspireRdResourceState> {
        val marshaller = FrameworkMarshallers.enum<AspireRdResourceState>()
        
        
        override val _type: KClass<AspireRdResourceState> = AspireRdResourceState::class
        override val id: RdId get() = RdId(-3955766802724894528)
        
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): AspireRdResourceState {
            return marshaller.read(ctx, buffer)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: AspireRdResourceState)  {
            marshaller.write(ctx, buffer, value)
        }
    }
}


/**
 * #### Generated from [AspirePluginModel.kt:121]
 */
enum class AspireRdResourceStateStyle {
    Success, 
    Info, 
    Warning, 
    Error, 
    Unknown;
    
    companion object : IMarshaller<AspireRdResourceStateStyle> {
        val marshaller = FrameworkMarshallers.enum<AspireRdResourceStateStyle>()
        
        
        override val _type: KClass<AspireRdResourceStateStyle> = AspireRdResourceStateStyle::class
        override val id: RdId get() = RdId(-1650320576908436271)
        
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): AspireRdResourceStateStyle {
            return marshaller.read(ctx, buffer)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: AspireRdResourceStateStyle)  {
            marshaller.write(ctx, buffer, value)
        }
    }
}


/**
 * #### Generated from [AspirePluginModel.kt:77]
 */
enum class AspireRdSessionLaunchMode {
    Run, 
    Debug;
    
    companion object : IMarshaller<AspireRdSessionLaunchMode> {
        val marshaller = FrameworkMarshallers.enum<AspireRdSessionLaunchMode>()
        
        
        override val _type: KClass<AspireRdSessionLaunchMode> = AspireRdSessionLaunchMode::class
        override val id: RdId get() = RdId(4955767770943235145)
        
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): AspireRdSessionLaunchMode {
            return marshaller.read(ctx, buffer)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: AspireRdSessionLaunchMode)  {
            marshaller.write(ctx, buffer, value)
        }
    }
}


/**
 * #### Generated from [AspirePluginModel.kt:97]
 */
data class ExecuteResourceCommandRequest (
    val resourceName: String,
    val commandName: String,
    val launchMode: AspireRdSessionLaunchMode?
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeString(resourceName)
        buffer.writeString(commandName)
        buffer.writeNullable(launchMode) { buffer.writeEnum(it) }
    }
    //companion
    
    companion object : IMarshaller<ExecuteResourceCommandRequest> {
        override val _type: KClass<ExecuteResourceCommandRequest> = ExecuteResourceCommandRequest::class
        override val id: RdId get() = RdId(9193025171028044532)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): ExecuteResourceCommandRequest  {
            val resourceName = buffer.readString()
            val commandName = buffer.readString()
            val launchMode = buffer.readNullable { buffer.readEnum<AspireRdSessionLaunchMode>() }
            return ExecuteResourceCommandRequest(resourceName, commandName, launchMode)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: ExecuteResourceCommandRequest)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as ExecuteResourceCommandRequest
        
        if (resourceName != other.resourceName) return false
        if (commandName != other.commandName) return false
        if (launchMode != other.launchMode) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + resourceName.hashCode()
        __r = __r*31 + commandName.hashCode()
        __r = __r*31 + if (launchMode != null) launchMode.hashCode() else 0
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("ExecuteResourceCommandRequest (")
        printer.indent {
            print("resourceName = "); resourceName.print(printer); println()
            print("commandName = "); commandName.print(printer); println()
            print("launchMode = "); launchMode.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [AspirePluginModel.kt:39]
 */
data class GetProjectsTargetFrameworksRequest (
    val projectFilePaths: List<com.jetbrains.rd.ide.model.RdPath>
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeList(projectFilePaths) { v -> com.jetbrains.rd.ide.model.RdPath.write(ctx, buffer, v) }
    }
    //companion
    
    companion object : IMarshaller<GetProjectsTargetFrameworksRequest> {
        override val _type: KClass<GetProjectsTargetFrameworksRequest> = GetProjectsTargetFrameworksRequest::class
        override val id: RdId get() = RdId(1950270621882930284)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): GetProjectsTargetFrameworksRequest  {
            val projectFilePaths = buffer.readList { com.jetbrains.rd.ide.model.RdPath.read(ctx, buffer) }
            return GetProjectsTargetFrameworksRequest(projectFilePaths)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: GetProjectsTargetFrameworksRequest)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as GetProjectsTargetFrameworksRequest
        
        if (projectFilePaths != other.projectFilePaths) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + projectFilePaths.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("GetProjectsTargetFrameworksRequest (")
        printer.indent {
            print("projectFilePaths = "); projectFilePaths.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [AspirePluginModel.kt:48]
 */
data class GetProjectsTargetFrameworksResponse (
    val projects: List<ProjectTargetFrameworks>
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeList(projects) { v -> ProjectTargetFrameworks.write(ctx, buffer, v) }
    }
    //companion
    
    companion object : IMarshaller<GetProjectsTargetFrameworksResponse> {
        override val _type: KClass<GetProjectsTargetFrameworksResponse> = GetProjectsTargetFrameworksResponse::class
        override val id: RdId get() = RdId(5118157057295117828)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): GetProjectsTargetFrameworksResponse  {
            val projects = buffer.readList { ProjectTargetFrameworks.read(ctx, buffer) }
            return GetProjectsTargetFrameworksResponse(projects)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: GetProjectsTargetFrameworksResponse)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as GetProjectsTargetFrameworksResponse
        
        if (projects != other.projects) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + projects.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("GetProjectsTargetFrameworksResponse (")
        printer.indent {
            print("projects = "); projects.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [AspirePluginModel.kt:30]
 */
data class GetReferencedProjectsFromAppHostRequest (
    val hostProjectFilePath: com.jetbrains.rd.ide.model.RdPath,
    val projectFilePaths: List<com.jetbrains.rd.ide.model.RdPath>
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        com.jetbrains.rd.ide.model.RdPath.write(ctx, buffer, hostProjectFilePath)
        buffer.writeList(projectFilePaths) { v -> com.jetbrains.rd.ide.model.RdPath.write(ctx, buffer, v) }
    }
    //companion
    
    companion object : IMarshaller<GetReferencedProjectsFromAppHostRequest> {
        override val _type: KClass<GetReferencedProjectsFromAppHostRequest> = GetReferencedProjectsFromAppHostRequest::class
        override val id: RdId get() = RdId(-2857445708302516858)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): GetReferencedProjectsFromAppHostRequest  {
            val hostProjectFilePath = com.jetbrains.rd.ide.model.RdPath.read(ctx, buffer)
            val projectFilePaths = buffer.readList { com.jetbrains.rd.ide.model.RdPath.read(ctx, buffer) }
            return GetReferencedProjectsFromAppHostRequest(hostProjectFilePath, projectFilePaths)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: GetReferencedProjectsFromAppHostRequest)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as GetReferencedProjectsFromAppHostRequest
        
        if (hostProjectFilePath != other.hostProjectFilePath) return false
        if (projectFilePaths != other.projectFilePaths) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + hostProjectFilePath.hashCode()
        __r = __r*31 + projectFilePaths.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("GetReferencedProjectsFromAppHostRequest (")
        printer.indent {
            print("hostProjectFilePath = "); hostProjectFilePath.print(printer); println()
            print("projectFilePaths = "); projectFilePaths.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [AspirePluginModel.kt:35]
 */
data class GetReferencedProjectsFromAppHostResponse (
    val referencedProjectFilePaths: List<com.jetbrains.rd.ide.model.RdPath>
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeList(referencedProjectFilePaths) { v -> com.jetbrains.rd.ide.model.RdPath.write(ctx, buffer, v) }
    }
    //companion
    
    companion object : IMarshaller<GetReferencedProjectsFromAppHostResponse> {
        override val _type: KClass<GetReferencedProjectsFromAppHostResponse> = GetReferencedProjectsFromAppHostResponse::class
        override val id: RdId get() = RdId(3652903411222669354)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): GetReferencedProjectsFromAppHostResponse  {
            val referencedProjectFilePaths = buffer.readList { com.jetbrains.rd.ide.model.RdPath.read(ctx, buffer) }
            return GetReferencedProjectsFromAppHostResponse(referencedProjectFilePaths)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: GetReferencedProjectsFromAppHostResponse)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as GetReferencedProjectsFromAppHostResponse
        
        if (referencedProjectFilePaths != other.referencedProjectFilePaths) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + referencedProjectFilePaths.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("GetReferencedProjectsFromAppHostResponse (")
        printer.indent {
            print("referencedProjectFilePaths = "); referencedProjectFilePaths.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [AspirePluginModel.kt:52]
 */
data class InstallNuGetPackageRequest (
    val projectFilePath: com.jetbrains.rd.ide.model.RdPath,
    val packageId: String,
    val version: String
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        com.jetbrains.rd.ide.model.RdPath.write(ctx, buffer, projectFilePath)
        buffer.writeString(packageId)
        buffer.writeString(version)
    }
    //companion
    
    companion object : IMarshaller<InstallNuGetPackageRequest> {
        override val _type: KClass<InstallNuGetPackageRequest> = InstallNuGetPackageRequest::class
        override val id: RdId get() = RdId(-4945821773820548560)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): InstallNuGetPackageRequest  {
            val projectFilePath = com.jetbrains.rd.ide.model.RdPath.read(ctx, buffer)
            val packageId = buffer.readString()
            val version = buffer.readString()
            return InstallNuGetPackageRequest(projectFilePath, packageId, version)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: InstallNuGetPackageRequest)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as InstallNuGetPackageRequest
        
        if (projectFilePath != other.projectFilePath) return false
        if (packageId != other.packageId) return false
        if (version != other.version) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + projectFilePath.hashCode()
        __r = __r*31 + packageId.hashCode()
        __r = __r*31 + version.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("InstallNuGetPackageRequest (")
        printer.indent {
            print("projectFilePath = "); projectFilePath.print(printer); println()
            print("packageId = "); packageId.print(printer); println()
            print("version = "); version.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [AspirePluginModel.kt:43]
 */
data class ProjectTargetFrameworks (
    val projectFilePath: com.jetbrains.rd.ide.model.RdPath,
    val targetFrameworks: List<String>
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        com.jetbrains.rd.ide.model.RdPath.write(ctx, buffer, projectFilePath)
        buffer.writeList(targetFrameworks) { v -> buffer.writeString(v) }
    }
    //companion
    
    companion object : IMarshaller<ProjectTargetFrameworks> {
        override val _type: KClass<ProjectTargetFrameworks> = ProjectTargetFrameworks::class
        override val id: RdId get() = RdId(-7973999944647292340)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): ProjectTargetFrameworks  {
            val projectFilePath = com.jetbrains.rd.ide.model.RdPath.read(ctx, buffer)
            val targetFrameworks = buffer.readList { buffer.readString() }
            return ProjectTargetFrameworks(projectFilePath, targetFrameworks)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: ProjectTargetFrameworks)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as ProjectTargetFrameworks
        
        if (projectFilePath != other.projectFilePath) return false
        if (targetFrameworks != other.targetFrameworks) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + projectFilePath.hashCode()
        __r = __r*31 + targetFrameworks.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("ProjectTargetFrameworks (")
        printer.indent {
            print("projectFilePath = "); projectFilePath.print(printer); println()
            print("targetFrameworks = "); targetFrameworks.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [AspirePluginModel.kt:12]
 */
data class ReferenceProjectsFromAppHostRequest (
    val hostProjectFilePath: com.jetbrains.rd.ide.model.RdPath,
    val projectFilePaths: List<com.jetbrains.rd.ide.model.RdPath>
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        com.jetbrains.rd.ide.model.RdPath.write(ctx, buffer, hostProjectFilePath)
        buffer.writeList(projectFilePaths) { v -> com.jetbrains.rd.ide.model.RdPath.write(ctx, buffer, v) }
    }
    //companion
    
    companion object : IMarshaller<ReferenceProjectsFromAppHostRequest> {
        override val _type: KClass<ReferenceProjectsFromAppHostRequest> = ReferenceProjectsFromAppHostRequest::class
        override val id: RdId get() = RdId(-4748479939684696606)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): ReferenceProjectsFromAppHostRequest  {
            val hostProjectFilePath = com.jetbrains.rd.ide.model.RdPath.read(ctx, buffer)
            val projectFilePaths = buffer.readList { com.jetbrains.rd.ide.model.RdPath.read(ctx, buffer) }
            return ReferenceProjectsFromAppHostRequest(hostProjectFilePath, projectFilePaths)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: ReferenceProjectsFromAppHostRequest)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as ReferenceProjectsFromAppHostRequest
        
        if (hostProjectFilePath != other.hostProjectFilePath) return false
        if (projectFilePaths != other.projectFilePaths) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + hostProjectFilePath.hashCode()
        __r = __r*31 + projectFilePaths.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("ReferenceProjectsFromAppHostRequest (")
        printer.indent {
            print("hostProjectFilePath = "); hostProjectFilePath.print(printer); println()
            print("projectFilePaths = "); projectFilePaths.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [AspirePluginModel.kt:17]
 */
data class ReferenceProjectsFromAppHostResponse (
    val referencedProjectFilePaths: List<com.jetbrains.rd.ide.model.RdPath>
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeList(referencedProjectFilePaths) { v -> com.jetbrains.rd.ide.model.RdPath.write(ctx, buffer, v) }
    }
    //companion
    
    companion object : IMarshaller<ReferenceProjectsFromAppHostResponse> {
        override val _type: KClass<ReferenceProjectsFromAppHostResponse> = ReferenceProjectsFromAppHostResponse::class
        override val id: RdId get() = RdId(371074459503752014)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): ReferenceProjectsFromAppHostResponse  {
            val referencedProjectFilePaths = buffer.readList { com.jetbrains.rd.ide.model.RdPath.read(ctx, buffer) }
            return ReferenceProjectsFromAppHostResponse(referencedProjectFilePaths)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: ReferenceProjectsFromAppHostResponse)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as ReferenceProjectsFromAppHostResponse
        
        if (referencedProjectFilePaths != other.referencedProjectFilePaths) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + referencedProjectFilePaths.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("ReferenceProjectsFromAppHostResponse (")
        printer.indent {
            print("referencedProjectFilePaths = "); referencedProjectFilePaths.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [AspirePluginModel.kt:21]
 */
data class ReferenceServiceDefaultsFromProjectsRequest (
    val sharedProjectFilePath: com.jetbrains.rd.ide.model.RdPath,
    val projectFilePaths: List<com.jetbrains.rd.ide.model.RdPath>
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        com.jetbrains.rd.ide.model.RdPath.write(ctx, buffer, sharedProjectFilePath)
        buffer.writeList(projectFilePaths) { v -> com.jetbrains.rd.ide.model.RdPath.write(ctx, buffer, v) }
    }
    //companion
    
    companion object : IMarshaller<ReferenceServiceDefaultsFromProjectsRequest> {
        override val _type: KClass<ReferenceServiceDefaultsFromProjectsRequest> = ReferenceServiceDefaultsFromProjectsRequest::class
        override val id: RdId get() = RdId(8169256003235604124)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): ReferenceServiceDefaultsFromProjectsRequest  {
            val sharedProjectFilePath = com.jetbrains.rd.ide.model.RdPath.read(ctx, buffer)
            val projectFilePaths = buffer.readList { com.jetbrains.rd.ide.model.RdPath.read(ctx, buffer) }
            return ReferenceServiceDefaultsFromProjectsRequest(sharedProjectFilePath, projectFilePaths)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: ReferenceServiceDefaultsFromProjectsRequest)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as ReferenceServiceDefaultsFromProjectsRequest
        
        if (sharedProjectFilePath != other.sharedProjectFilePath) return false
        if (projectFilePaths != other.projectFilePaths) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + sharedProjectFilePath.hashCode()
        __r = __r*31 + projectFilePaths.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("ReferenceServiceDefaultsFromProjectsRequest (")
        printer.indent {
            print("sharedProjectFilePath = "); sharedProjectFilePath.print(printer); println()
            print("projectFilePaths = "); projectFilePaths.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [AspirePluginModel.kt:26]
 */
data class ReferenceServiceDefaultsFromProjectsResponse (
    val projectFilePathsWithReference: List<com.jetbrains.rd.ide.model.RdPath>
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeList(projectFilePathsWithReference) { v -> com.jetbrains.rd.ide.model.RdPath.write(ctx, buffer, v) }
    }
    //companion
    
    companion object : IMarshaller<ReferenceServiceDefaultsFromProjectsResponse> {
        override val _type: KClass<ReferenceServiceDefaultsFromProjectsResponse> = ReferenceServiceDefaultsFromProjectsResponse::class
        override val id: RdId get() = RdId(-5007480931577060908)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): ReferenceServiceDefaultsFromProjectsResponse  {
            val projectFilePathsWithReference = buffer.readList { com.jetbrains.rd.ide.model.RdPath.read(ctx, buffer) }
            return ReferenceServiceDefaultsFromProjectsResponse(projectFilePathsWithReference)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: ReferenceServiceDefaultsFromProjectsResponse)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as ReferenceServiceDefaultsFromProjectsResponse
        
        if (projectFilePathsWithReference != other.projectFilePathsWithReference) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + projectFilePathsWithReference.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("ReferenceServiceDefaultsFromProjectsResponse (")
        printer.indent {
            print("projectFilePathsWithReference = "); projectFilePathsWithReference.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [AspirePluginModel.kt:58]
 */
data class StartAspireHostRequest (
    val unitTestRunId: String,
    val aspireHostProjectPath: com.jetbrains.rd.ide.model.RdPath,
    val underDebugger: Boolean
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeString(unitTestRunId)
        com.jetbrains.rd.ide.model.RdPath.write(ctx, buffer, aspireHostProjectPath)
        buffer.writeBool(underDebugger)
    }
    //companion
    
    companion object : IMarshaller<StartAspireHostRequest> {
        override val _type: KClass<StartAspireHostRequest> = StartAspireHostRequest::class
        override val id: RdId get() = RdId(4011588048384607098)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): StartAspireHostRequest  {
            val unitTestRunId = buffer.readString()
            val aspireHostProjectPath = com.jetbrains.rd.ide.model.RdPath.read(ctx, buffer)
            val underDebugger = buffer.readBool()
            return StartAspireHostRequest(unitTestRunId, aspireHostProjectPath, underDebugger)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: StartAspireHostRequest)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as StartAspireHostRequest
        
        if (unitTestRunId != other.unitTestRunId) return false
        if (aspireHostProjectPath != other.aspireHostProjectPath) return false
        if (underDebugger != other.underDebugger) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + unitTestRunId.hashCode()
        __r = __r*31 + aspireHostProjectPath.hashCode()
        __r = __r*31 + underDebugger.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("StartAspireHostRequest (")
        printer.indent {
            print("unitTestRunId = "); unitTestRunId.print(printer); println()
            print("aspireHostProjectPath = "); aspireHostProjectPath.print(printer); println()
            print("underDebugger = "); underDebugger.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [AspirePluginModel.kt:69]
 */
data class StartAspireHostResponse (
    val environmentVariables: Array<AspireHostEnvironmentVariable>
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeArray(environmentVariables) { AspireHostEnvironmentVariable.write(ctx, buffer, it) }
    }
    //companion
    
    companion object : IMarshaller<StartAspireHostResponse> {
        override val _type: KClass<StartAspireHostResponse> = StartAspireHostResponse::class
        override val id: RdId get() = RdId(-4767979015991107402)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): StartAspireHostResponse  {
            val environmentVariables = buffer.readArray {AspireHostEnvironmentVariable.read(ctx, buffer)}
            return StartAspireHostResponse(environmentVariables)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: StartAspireHostResponse)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as StartAspireHostResponse
        
        if (!(environmentVariables contentDeepEquals other.environmentVariables)) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + environmentVariables.contentDeepHashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("StartAspireHostResponse (")
        printer.indent {
            print("environmentVariables = "); environmentVariables.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}


/**
 * #### Generated from [AspirePluginModel.kt:73]
 */
data class StopAspireHostRequest (
    val unitTestRunId: String
) : IPrintable {
    //write-marshaller
    private fun write(ctx: SerializationCtx, buffer: AbstractBuffer)  {
        buffer.writeString(unitTestRunId)
    }
    //companion
    
    companion object : IMarshaller<StopAspireHostRequest> {
        override val _type: KClass<StopAspireHostRequest> = StopAspireHostRequest::class
        override val id: RdId get() = RdId(-2676024516763561580)
        
        @Suppress("UNCHECKED_CAST")
        override fun read(ctx: SerializationCtx, buffer: AbstractBuffer): StopAspireHostRequest  {
            val unitTestRunId = buffer.readString()
            return StopAspireHostRequest(unitTestRunId)
        }
        
        override fun write(ctx: SerializationCtx, buffer: AbstractBuffer, value: StopAspireHostRequest)  {
            value.write(ctx, buffer)
        }
        
        
    }
    //fields
    //methods
    //initializer
    //secondary constructor
    //equals trait
    override fun equals(other: Any?): Boolean  {
        if (this === other) return true
        if (other == null || other::class != this::class) return false
        
        other as StopAspireHostRequest
        
        if (unitTestRunId != other.unitTestRunId) return false
        
        return true
    }
    //hash code trait
    override fun hashCode(): Int  {
        var __r = 0
        __r = __r*31 + unitTestRunId.hashCode()
        return __r
    }
    //pretty print
    override fun print(printer: PrettyPrinter)  {
        printer.println("StopAspireHostRequest (")
        printer.indent {
            print("unitTestRunId = "); unitTestRunId.print(printer); println()
        }
        printer.print(")")
    }
    //deepClone
    //contexts
    //threading
}
