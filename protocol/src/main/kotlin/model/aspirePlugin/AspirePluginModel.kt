package model.aspirePlugin

import com.jetbrains.rd.generator.nova.*
import com.jetbrains.rd.generator.nova.PredefinedType.*
import com.jetbrains.rd.generator.nova.csharp.CSharp50Generator
import com.jetbrains.rd.generator.nova.kotlin.Kotlin11Generator
import com.jetbrains.rider.model.nova.ide.IdeRoot.RdPath
import com.jetbrains.rider.model.nova.ide.SolutionModel

@Suppress("unused")
object AspirePluginModel : Ext(SolutionModel.Solution) {
    private val ReferenceProjectsFromAppHostRequest = structdef {
        field("hostProjectFilePath", RdPath)
        field("projectFilePaths", immutableList(RdPath))
    }

    private val ReferenceProjectsFromAppHostResponse = structdef {
        field("referencedProjectFilePaths", immutableList(RdPath))
    }

    private val ReferenceServiceDefaultsFromProjectsRequest = structdef {
        field("sharedProjectFilePath", RdPath)
        field("projectFilePaths", immutableList(RdPath))
    }

    private val ReferenceServiceDefaultsFromProjectsResponse = structdef {
        field("projectFilePathsWithReference", immutableList(RdPath))
    }

    private val GetReferencedProjectsFromAppHostRequest = structdef {
        field("hostProjectFilePath", RdPath)
        field("projectFilePaths", immutableList(RdPath))
    }

    private val GetReferencedProjectsFromAppHostResponse = structdef {
        field("referencedProjectFilePaths", immutableList(RdPath))
    }

    private val GetProjectsTargetFrameworksRequest = structdef {
        field("projectFilePaths", immutableList(RdPath))
    }

    private val ProjectTargetFrameworks = structdef {
        field("projectFilePath", RdPath)
        field("targetFrameworks", immutableList(string))
    }

    private val GetProjectsTargetFrameworksResponse = structdef {
        field("projects", immutableList(ProjectTargetFrameworks))
    }

    private val InstallNuGetPackageRequest = structdef {
        field("projectFilePath", RdPath)
        field("packageId", string)
        field("version", string)
    }

    private val StartAspireHostRequest = structdef {
        field("unitTestRunId", string)
        field("aspireHostProjectPath", RdPath)
        field("underDebugger", bool)
    }

    private val AspireHostEnvironmentVariable = structdef {
        field("key", string)
        field("value", string)
    }

    private val StartAspireHostResponse = structdef {
        field("environmentVariables", array(AspireHostEnvironmentVariable))
    }

    private val StopAspireHostRequest = structdef {
        field("unitTestRunId", string)
    }

    private val AspireRdSessionLaunchMode = enum("AspireRdSessionLaunchMode") {
        +"Run"
        +"Debug"
    }

    private val AspireRdResourceKind = enum("AspireRdResourceKind") {
        +"Project"
        +"Container"
        +"Executable"
        +"Parameter"
        +"ExternalService"
        +"MongoDB"
        +"MySql"
        +"Postgres"
        +"SqlServer"
        +"AzureStorageResource"
        +"BlazorWasmApp"
        +"Unknown"
    }

    private val ExecuteResourceCommandRequest = structdef {
        field("resourceName", string)
        field("commandName", string)
        field("launchMode", AspireRdSessionLaunchMode.nullable)
    }

    private val AspireRdResource = structdef {
        field("name", string)
        field("displayName", nlsSafeString)
        field("kind", AspireRdResourceKind)
        field("state", enum("AspireRdResourceState") {
            +"Building"
            +"Starting"
            +"Running"
            +"FailedToStart"
            +"RuntimeUnhealthy"
            +"Stopping"
            +"Exited"
            +"Finished"
            +"Waiting"
            +"NotStarted"
            +"Hidden"
            +"Unknown"
        }.nullable)
        field("stateStyle", enum("AspireRdResourceStateStyle") {
            +"Success"
            +"Info"
            +"Warning"
            +"Error"
            +"Unknown"
        }.nullable)
        field("healthStatus", enum("AspireRdResourceHealthStatus") {
            +"Healthy"
            +"Unhealthy"
            +"Degraded"
        }.nullable)
        field("exitCode", int.nullable)
        field("commands", immutableList(AspireRdResourceCommand))
    }

    private val AspireRdResourceCommand = structdef {
        field("name", string)
        field("displayName", nlsSafeString)
        field("state", enum("AspireRdResourceCommandState") {
            +"Enabled"
            +"Disabled"
            +"Hidden"
        })
    }

    init {
        setting(Kotlin11Generator.Namespace, "com.jetbrains.aspire.rider.generated")
        setting(CSharp50Generator.Namespace, "JetBrains.Rider.Aspire.Plugin.Generated")

        call("getProjectOutputType", RdPath, string.nullable)
        call(
            "referenceProjectsFromAppHost",
            ReferenceProjectsFromAppHostRequest,
            ReferenceProjectsFromAppHostResponse.nullable
        )
        call(
            "referenceServiceDefaultsFromProjects",
            ReferenceServiceDefaultsFromProjectsRequest,
            ReferenceServiceDefaultsFromProjectsResponse.nullable
        )
        call(
            "getReferencedProjectsFromAppHost",
            GetReferencedProjectsFromAppHostRequest,
            GetReferencedProjectsFromAppHostResponse.nullable
        )
        call(
            "getProjectsTargetFrameworks",
            GetProjectsTargetFrameworksRequest,
            GetProjectsTargetFrameworksResponse.nullable
        )
        call("installNuGetPackage", InstallNuGetPackageRequest, void).async
        callback("startAspireHost", StartAspireHostRequest, StartAspireHostResponse).async
        callback("stopAspireHost", StopAspireHostRequest, void).async
        sink("unitTestRunCancelled", string).async
        sink("executeResourceCommand", ExecuteResourceCommandRequest).async

        map("resources", string, AspireRdResource)
    }
}
