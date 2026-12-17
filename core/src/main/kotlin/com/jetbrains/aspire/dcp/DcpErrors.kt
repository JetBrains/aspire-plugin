package com.jetbrains.aspire.dcp

import com.jetbrains.aspire.sessions.ErrorCode

internal enum class DcpErrorKind {
    CLIENT,
    SERVER,
}

internal data class DcpError(
    val kind: DcpErrorKind,
    val detail: ErrorDetail,
)

internal object DcpErrors {
    val ProtocolVersionIsNotSupported = DcpError(
        DcpErrorKind.CLIENT,
        ErrorDetail(
            "ProtocolVersionIsNotSupported",
            "The current protocol version is not supported by the plugin. Probably you should update either Aspire or the plugin.",
        ),
    )

    val AspireAppHostNotFound = DcpError(
        DcpErrorKind.CLIENT,
        ErrorDetail(
            "AspireAppHostNotFound",
            "Unable to find an Aspire AppHost. Please make sure that Aspire is running."
        ),
    )

    val AspireSessionNotFound = DcpError(
        DcpErrorKind.CLIENT,
        ErrorDetail(
            "AspireSessionNotFound",
            "Unable to find an Aspire session. Please make sure that the session exists."
        ),
    )

    val InvalidAspireHostId = DcpError(
        DcpErrorKind.CLIENT,
        ErrorDetail(
            "InvalidAspireHostId",
            "Aspire Host id is not specified",
        ),
    )

    val UnableToFindSupportedLaunchConfiguration = DcpError(
        DcpErrorKind.CLIENT,
        ErrorDetail(
            "UnableToFindSupportedLaunchConfiguration",
            "Unable to find any supported launch configuration.",
        ),
    )

    val UnsupportedLaunchConfigurationType = DcpError(
        DcpErrorKind.CLIENT,
        ErrorDetail(
            "UnsupportedLaunchConfigurationType",
            "The provided launch configuration type is not supported.",
        ),
    )

    val DotNetProjectNotFound = DcpError(
        DcpErrorKind.CLIENT,
        ErrorDetail(
            "DotNetProjectNotFound",
            "Unable to find a .NET project. Please make sure that the project exists."
        ),
    )

    val UnsupportedBrowserDebugTarget = DcpError(
        DcpErrorKind.CLIENT,
        ErrorDetail(
            "UnsupportedBrowserDebugTarget",
            "The plugin can debug only Blazor WebAssembly apps in a browser. Browser debugging of JavaScript apps is not supported yet."
        ),
    )

    val Unexpected = DcpError(
        DcpErrorKind.SERVER,
        ErrorDetail(
            "UnexpectedError",
            "An unexpected error occurred.",
        ),
    )

    fun fromErrorCode(code: ErrorCode): DcpError = when (code) {
        ErrorCode.AspireAppHostNotFound -> AspireAppHostNotFound
        ErrorCode.UnsupportedLaunchConfigurationType -> UnsupportedLaunchConfigurationType
        ErrorCode.AspireSessionNotFound -> AspireSessionNotFound
        ErrorCode.DotNetProjectNotFound -> DotNetProjectNotFound
        ErrorCode.UnableToFindSupportedLaunchConfiguration -> UnableToFindSupportedLaunchConfiguration
        ErrorCode.UnsupportedBrowserDebugTarget -> UnsupportedBrowserDebugTarget
        ErrorCode.Unexpected -> Unexpected
    }
}
