package com.jetbrains.aspire.util

import com.jetbrains.aspire.worker.*

internal fun mapResourceKind(type: String): ResourceKind = when (type) {
    "Project" -> ResourceKind.Project
    "Container" -> ResourceKind.Container
    "Executable" -> ResourceKind.Executable
    "Parameter" -> ResourceKind.Parameter
    "ExternalService" -> ResourceKind.ExternalService
    "MongoDBDatabaseResource" -> ResourceKind.MongoDB
    "MySqlDatabaseResource" -> ResourceKind.MySql
    "PostgresDatabaseResource" -> ResourceKind.Postgres
    "SqlServerDatabaseResource" -> ResourceKind.SqlServer
    "AzureStorageResource" -> ResourceKind.AzureStorageResource
    "BlazorWasmApp" -> ResourceKind.BlazorWasmApp
    else -> ResourceKind.Unknown
}

internal fun mapResourceTerminalEnabled(enabled: String): Boolean =
    enabled.trim().equals("true", ignoreCase = true)

internal fun mapLaunchConfigurationType(type: String): ResourceLaunchConfigurationType = when (type) {
    "project" -> ResourceLaunchConfigurationType.Project
    "project-with-external-build.v1" -> ResourceLaunchConfigurationType.ProjectWithExternalBuild
    "azure-functions" -> ResourceLaunchConfigurationType.AzureFunctions
    else -> ResourceLaunchConfigurationType.Unknown
}

internal fun mapResourceState(state: String): ResourceState = when (state) {
    "Building" -> ResourceState.Building
    "Starting" -> ResourceState.Starting
    "Running" -> ResourceState.Running
    "FailedToStart" -> ResourceState.FailedToStart
    "RuntimeUnhealthy" -> ResourceState.RuntimeUnhealthy
    "Stopping" -> ResourceState.Stopping
    "Exited" -> ResourceState.Exited
    "Finished" -> ResourceState.Finished
    "Waiting" -> ResourceState.Waiting
    "NotStarted" -> ResourceState.NotStarted
    "Hidden" -> ResourceState.Hidden
    else -> ResourceState.Unknown
}

internal fun mapResourceStateStyle(style: String): ResourceStateStyle = when (style) {
    "success" -> ResourceStateStyle.Success
    "info" -> ResourceStateStyle.Info
    "warning" -> ResourceStateStyle.Warning
    "error" -> ResourceStateStyle.Error
    else -> ResourceStateStyle.Unknown
}
