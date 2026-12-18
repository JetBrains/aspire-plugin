<!-- Keep a Changelog guide -> https://keepachangelog.com -->

# aspire-plugin Changelog

## [Unreleased]

## [2.10.4] - 2026-12-18

### Fixed

- `PluginException` on IDE startup: the "Aspire CLI Configuration..." action cannot be added to the `ServiceView.AddService` group
- "Configuration ... already exists" exception when an Aspire AppHost is run from the gutter and an Aspire run configuration with the same name already exists
- `NullPointerException` and no resources in the Services tool window when the `ASPIRE_RESOURCE_SERVICE_ENDPOINT_URL` environment variable lists several URLs or contains a URL the IDE cannot parse

## [2.10.3] - 2026-12-17

### Fixed

- [RIDER-146335](https://youtrack.jetbrains.com/issue/RIDER-146335) Blazor WebAssembly debugger does not attach in Aspire project registered with AddDotnetProject
- Blazor WebAssembly debugger does not attach to a standalone Blazor WebAssembly project on .NET 11
- Blazor WebAssembly resource registered with `AddBlazorWasmApp` is shown with an unknown icon

## [2.10.2] - 2026-12-10

### Added

- Generate an Aspire CLI run configuration for a non-.NET AppHost (for example, `apphost.ts`) from `aspire.config.json`

### Fixed

- [RIDER-146138](https://youtrack.jetbrains.com/issue/RIDER-146138) Aspire run configuration can be created with an empty target framework
- `ClassCastException` in the Aspire AppHost run configuration producer when a solution has file-based Aspire run configurations
- `NullPointerException` in the session log buffer when an Aspire resource project starts

## [2.10.1] - 2026-12-08

### Added

- Action to attach to the interactive terminal of an Aspire resource with `WithTerminal()`

### Changed

- [RIDER-145975](https://youtrack.jetbrains.com/issue/RIDER-145975) Open the Aspire secrets of an AppHost directly when only one environment is available

### Fixed

- The environment popup of the Aspire secrets action opens next to the action instead of at the console caret
- [RIDER-145870](https://youtrack.jetbrains.com/issue/RIDER-145870) The plugin doesn't load in Remote Development (including WSL)
- [RIDER-146121](https://youtrack.jetbrains.com/issue/RIDER-146121) The command popup of the Execute Custom Command resource action opens next to the action

## [2.10.0] - 2026-11-26

### Added

- Warning and update action for outdated Aspire project templates when adding orchestration in Rider
- Support for .NET projects built by the AppHost (`project-with-external-build.v1` launch configuration)
- [RIDER-145731](https://youtrack.jetbrains.com/issue/RIDER-145731) Action to open the per-environment Aspire secrets of an AppHost from the Services view and the Solution Explorer

### Changed

- Choose target frameworks for generated Aspire AppHost and ServiceDefaults projects based on the selected projects
- Update Aspire version to 17.0
- Add Azure Functions projects to the Aspire AppHost by relative path when adding orchestration
- Install the `Aspire.Hosting.Dotnet` package into the Aspire AppHost when adding .NET projects to orchestration

## [2.9.11] - 2026-11-20

### Fixed

- [RIDER-145539](https://youtrack.jetbrains.com/issue/RIDER-145539) Blazor WASM debugging fails with NoSuchMethodError when running Aspire config

## [2.9.10] - 2026-11-16

### Added

- Debugging of the AppHost launched by the Aspire CLI run configuration
- Configurable timeout for attaching the debugger to the AppHost of an Aspire CLI run, and a notification when the attach fails
- TLS connections to local Aspire MongoDB and Redis resources using the development certificate
- Install Aspire CLI action
- Check for Aspire CLI updates action
- Update Aspire CLI action
- Setting to disable Aspire CLI update checks

## [2.9.9] - 2026-11-11

### Added

- Publish and deploy Aspire AppHosts actions

### Changed

- Update Rider SDK version to stable 2026.3 release

### Removed

- Aspire manifest generation actions and service

### Fixed

- Missing AppHost project references when adding Aspire orchestration to multiple projects
- [RIDER-144901](https://youtrack.jetbrains.com/issue/RIDER-144901) Exit code is missing when stopping a service from the Services tool window

## [2.9.8] - 2026-10-28

### Changed

- Update Aspire version to 13.6.4
- Improve resource monitoring for Aspire CLI run configuration
- Update platform version to 2026.3-EAP8

## [2.9.7] - 2026-10-20

### Added

- Resource watching for the Aspire CLI run configuration

### Changed

- Update platform version to 2026.3-EAP7

## [2.9.6] - 2026-10-14

### Fixed

- PsiNavigationSupport verification error

## [2.9.5] - 2026-10-13

### Changed

- Update platform version to 2026.3-EAP6
- Use a new icon for Aspire resource gutter marks

### Fixed

- [RIDER-143704](https://youtrack.jetbrains.com/issue/RIDER-143704) Freeze in AspireProjectResourceUiDataRule.uiDataSnapshot

## [2.9.4] - 2026-10-02

### Changed

- Update platform version to 2026.3-EAP5
- Update Aspire version to 13.6.0
- Update JUnit library versions

### Fixed

- Ensure the dashboard gRPC channel is forcibly closed when graceful shutdown times out

## [2.9.3] - 2026-09-23

### Fixed

- Exception caused by registering service view models while their parent is being disposed

## [2.9.2] - 2026-09-21

### Fixed

- Slow operation during the `TerminalProcessHandler` construction

### Changed

- Update platform version to 2026.3-EAP3-SNAPSHOT

## [2.9.1] - 2026-09-09

### Fixed

- [RIDER-137293](https://youtrack.jetbrains.com/issue/RIDER-137293) Aspire Run and Debug has different outcomes in ExitCode

## [2.9.0] - 2026-09-03

### Changed

- Update platform version to 2026.3-SNAPSHOT
- Update Aspire version to 13.5.3

## [2.8.1] - 2026-08-28

### Fixed

- [RIDER-141696](https://youtrack.jetbrains.com/issue/RIDER-141696) Add Aspire Orchestration action isn't available for WPF projects

## [2.8.0] - 2026-08-03

### Added

- Support file-based projects for the session launch
- [#704](https://github.com/JetBrains/aspire-plugin/issues/704) Setting to disable building of external .NET projects
- [#703](https://github.com/JetBrains/aspire-plugin/issues/703) Support for WPF projects in Aspire sessions

### Fixed

- Run gutter marks behavior for apphost host configuration
- Debug session was not started for tests executed with Microsoft.Testing.Platform (MSTest runner, xUnit v3, TUnit), so breakpoints in Aspire resource projects were not hit when debugging such tests

## [2.7.5] - 2026-07-16

### Changed

- Update platform version to 2026.2-RC1-SNAPSHOT

## [2.7.4] - 2026-06-17

### Fixed

- [RIDER-138483](https://youtrack.jetbrains.com/issue/RIDER-138483) Running Aspire integration tests stuck in `pending` state

## [2.7.3] - 2026-05-29

### Fixed

- [RIDER-138670](https://youtrack.jetbrains.com/issue/RIDER-138670) Show `restartWithDebugger` and `restartWithoutDebugger` actions in the gutter

## [2.7.2] - 2026-05-22

### Changed

- Internal changes

## [2.7.1] - 2026-05-19

### Fixed

- [DEXP-940635](https://youtrack.jetbrains.com/issue/DEXP-940635) Component CodeInsightsHost construction has failed

## [2.7.0] - 2026-05-15

### Changed

- Connect to the Aspire Resource gRPC endpoint from the frontend part
- Change the supported Aspire version to 13.3

### Fixed

- Worker view model is not created for a created run configuration
- Run configuration can't be found for the file-based applications
- Return back Azure Functions support

## [2.6.0] - 2026-05-06

### Changed

- Update platform version to RD-2026.2-SNAPSHOT

## [2.5.3] - 2026-04-16

### Fixed

- Show resource commands in the dashboard for the previous resource command names

## [2.5.2] - 2026-04-13

### Added

- [RIDER-137693](https://youtrack.jetbrains.com/issue/RIDER-137693) A notification about a not trusted dev-certificate
- [RIDER-137694](https://youtrack.jetbrains.com/issue/RIDER-137694) Show resource health status and commands in the editor

### Changed

- [RIDER-137695](https://youtrack.jetbrains.com/issue/RIDER-137695) Improve Aspire resource health status presentation

### Fixed

- [#639](https://github.com/JetBrains/aspire-plugin/issues/639) Use `verifyServerCertificate=false` for Redis SSL connection

## [2.5.1] - 2026-03-30

### Fixed

- Some logs can be missing after the restart of an AppHost project 

## [2.5.0] - 2026-03-27

### Added

- [#584](https://github.com/JetBrains/aspire-plugin/issues/584) Launch profile and build support for Aspire file configurations
- Support for Aspire 13.2

## [2.4.3] - 2026-03-20

### Fixed

- [#607](https://github.com/JetBrains/aspire-plugin/issues/607) Do not recreate the database connections every time the ports are different

## [2.4.1] - 2026-03-13

### Changed

- Update platform version to RD-2026.1-EAP5 +

### Fixed

- [#613](https://github.com/JetBrains/aspire-plugin/issues/613) Aspire plugin takes too much time to start.

## [2.4.1] - 2026-02-13

### Changed

- Update platform version to RD-2026.1-EAP3 +

## [2.4.0] - 2026-02-03

### Changed

- Update to dotnet 10
- Bump libraries versions
- Update the Aspire IDE protocol version to `2025-10-01`

## [2.3.1] - 2026-01-20

### Changed

- Internal changes and fixes

## [2.3.0] - 2026-01-08

### Added

- Support Aspire orchestration for Azure Functions projects

## [2.2.1] - 2026-01-05

### Fixed

- [RIDER-129821](https://youtrack.jetbrains.com/issue/RIDER-129821/.NET10-Aspire-Orchestration-for-MAUI) Improve adding orchestration for MAUI projects

## [2.2.0] - 2025-12-22

### Changed

- Internal plugin structure

### Fixed

- [#431](https://github.com/JetBrains/aspire-plugin/issues/431) New connection appeared after restarting the database resource

## [2.1.0] - 2025-12-18

### Added

- A setting to control whether to build .NET projects before launching Aspire resources

## [2.0.1] - 2025-12-17

### Changed

- Plugin archive name

## [2.0.0] - 2025-12-16

### Added

- Basic support for single Aspire AppHost files 

### Changed

- Change the plugin structure to use plugin model version 2

## [1.9.5] - 2025-12-01

### Added

- Add batching support for session commands and optimize project builds

## [1.9.4] - 2025-11-20

### Changed

- [#483](https://github.com/JetBrains/aspire-plugin/issues/483) Select the first tfm or launch profile when the specified value is missing or invalid

## [1.9.3] - 2025-11-19

### Fixed

- [#533](https://github.com/JetBrains/aspire-plugin/issues/533) Incorrect formatting of console logs when running Aspire host

## [1.9.2] - 2025-11-03

### Changed

- Support for Rider 2025.3 EAP 8

## [1.9.1] - 2025-10-23

### Added

- [#514](https://github.com/JetBrains/aspire-plugin/issues/514) Actions to restart Project-based resources with or without debugger attached

## [1.9.0] - 2025-10-09

### Changed

- Support for Rider 2025.3 EAP 4

## [1.8.14] - 2025-09-30

### Added

- [#488](https://github.com/JetBrains/aspire-plugin/issues/488) Support for library projects with `Executable` launch profile

### Changed

- Improve presentation for parameter and external service resources

## [1.8.13] - 2025-09-24

### Changed

- Launching projects from an Aspire request in parallel

## [1.8.12] - 2025-09-14

### Added

- A setting to disable HTTPS connection with DCP

### Fixed

- [RIDER-129073](https://youtrack.jetbrains.com/issue/RIDER-129073) Fail to run an Aspire Test project

## [1.8.11] - 2025-09-04

### Fixed

- Issues with `Add .NET Aspire orchestration` action

## [1.8.10] - 2025-08-27

### Fixed

- [RIDER-129251](https://youtrack.jetbrains.com/issue/RIDER-129251) Process resource log records asynchronously with the default dispatcher

## [1.8.9] - 2025-08-26

### Fixed

- [#464](https://github.com/JetBrains/aspire-plugin/issues/464) Re-export dotnet dev certificate before each aspire worker run

## [1.8.8] - 2025-08-11

### Fixed

- Some actions are missing in the resource dashboard

## [1.8.7] - 2025-08-11

### Added

- [#262](https://github.com/JetBrains/aspire-plugin/issues/262) Better Notification When Docker Daemon is not started

### Changed

- Support for .NET Aspire 9.4
- Improve adding Aspire orchestration — generate default methods
- Show parent-child resource relations in the Services dashboard
- Automatically create data sources for the entire database resource, not the separate databases

### Fixed

- [#319](https://github.com/JetBrains/aspire-plugin/issues/319) BackgroundService `StopAsync` never called
- Logs can be empty if they are not in the proper format
- [#395](https://github.com/JetBrains/aspire-plugin/issues/395) Stop button not gracefully shutting down

## [1.8.6] - 2025-07-25

### Added

- [#148](https://github.com/JetBrains/aspire-plugin/issues/148) Actions to add .NET Aspire projects to the existing solution

## [1.8.5] - 2025-07-09

### Added

- Ability to identify a database driver by a resource name

### Fixed

- Setting does not disable automatic connection to the database
- Database connection duplication issue

## [1.8.4] - 2025-06-27

### Changed

- Support for Rider 2025.2 EAP 7

## [1.8.3] - 2025-06-23

### Changed

- Support for Rider 2025.2 EAP 6

## [1.8.2] - 2025-05-30

### Changed

- Upgrade dependencies

### Fixed

- [#411](https://github.com/JetBrains/aspire-plugin/issues/411) Set a dotnet root path to environment variables if it is not specified

## [1.8.1] - 2025-05-27

### Changed

- Support for Rider 2025.2 EAP 3

## [1.8.0] - 2025-05-20

### Changed

- Support for Rider 2025.2

## [1.7.10] - 2025-05-16

### Added

- Action to show Aspire resource diagram

### Changed

- Generate `aspire-manifest.json` manifest file instead of `manifest.json`

### Fixed

- [#399](https://github.com/JetBrains/aspire-plugin/issues/399) Show resources even if the `DOTNET_DASHBOARD_UNSECURED_ALLOW_ANONYMOUS` variable is set

## [1.7.9] - 2025-04-16

### Changed

- Support for .NET Aspire 9.2
- Support for Rider 2025.1

### Fixed

- Debugging Blazor WASM projects
- Database resource connection duplication

## [1.7.8] - 2025-03-27

### Fixed

- Do not recreate the dashboard component each time

### Added

- Resource action toolbar to the resource console view
- Setting to prefer resource console view

## [1.7.7] - 2025-03-07

### Fixed

- NavigateToDebugTab action text and description
- [#364](https://github.com/JetBrains/aspire-plugin/issues/364) Aspire does not start projects referenced by path

## [1.7.6] - 2025-03-03

### Added

- Action to navigate to the resource project debug tab
- Action to execute a custom command from the Services dashboard

## [1.7.5] - 2025-02-26

### Changed

- [#354](https://github.com/JetBrains/aspire-plugin/issues/354) Support for AWS lambda projects
- Use specialized icons for database resources 

### Fixed

- [#296](https://github.com/JetBrains/aspire-plugin/issues/296) Database containers whose Lifetime is Permanent should be kept in the Database panel

## [1.7.4] - 2025-02-19

### Fixed

- Various internal fixes

## [1.7.3] - 2025-02-03

### Fixed

- Improve Aspire service displaying

## [1.7.2] - 2025-01-31

### Fixed

- Sync `launchBrowser` flag from an AppHost `launchSettings` file with run configuration

### Changed

- Use a single SessionHost for all project run configurations and tests
- Support for Rider 2025.1 EAP 2

## [1.7.1] - 2025-01-17

### Removed

- Unused dependencies

## [1.7.0] - 2024-12-18

### Changed

- Support for Rider 2025.1

## [1.6.8] - 2024-12-16

### Fixed

- [RIDER-121087](https://youtrack.jetbrains.com/issue/RIDER-121087): Aspire suggests generating a run config on any project

## [1.6.7] - 2024-12-04

### Added

- Setting to hide sensitive property values on the dashboard

### Fixed

- [#119](https://github.com/JetBrains/aspire-plugin/issues/119): Colors in Aspire logs are missing
- [#306](https://github.com/JetBrains/aspire-plugin/issues/306): Can run AppHost under .NET 9
- [#304](https://github.com/JetBrains/aspire-plugin/issues/304): Starting console application project resource does not honor `workingDirectory` option of the launch profile

## [1.6.6] - 2024-11-22

### Changed

- Updated plugin configuration

## [1.6.5] - 2024-11-21

### Fixed

- [#298](https://github.com/JetBrains/aspire-plugin/issues/298) Build a resource project before launching it

### Added

- Attach debugger to a resource dashboard action

## [1.6.4] - 2024-11-14

### Fixed

- [#292](https://github.com/JetBrains/aspire-plugin/issues/292) Fix no runner found for execution type 'IDE' error

## [1.6.3] - 2024-11-13

### Fixed

- Fix resource icon when healthStatus is null

## [1.6.2] - 2024-10-30

### Fixed

- [#243](https://github.com/JetBrains/aspire-plugin/issues/243) Only one database gets added to database panel if multiple databases are present

## [1.6.1] - 2024-10-29

### Added

- Support for new resource properties

## [1.6.0] - 2024-10-24

### Changed

- Support for Rider 2024.3

## [1.5.2] - 2024-10-23

### Added

- Setting to disable browser launch for child projects

## [1.5.1] - 2024-10-21

### Fixed

- [#263](https://github.com/JetBrains/aspire-plugin/issues/263) Opening invalid project url

## [1.5.0] - 2024-10-01

### Added

- [#129](https://github.com/JetBrains/aspire-plugin/issues/129) Support for Blazor Wasm projects
- [#247](https://github.com/JetBrains/aspire-plugin/issues/247) Ability to debug Aspire host projects

## [1.4.1] - 2024-08-08

### Fixed

- [#226](https://github.com/JetBrains/aspire-plugin/issues/226): Cannot restart .NET project services

## [1.4.0] - 2024-07-24

### Added

- Unit testing support
- Target framework, arguments, working directory and podman runtime parameters to the run configuration
- Automatic introspection for the created database

## [1.3.1] - 2024-07-17

### Changed

- Plugin repository and vendor

## [1.3.0] - 2024-07-10

### Changed

- Support for Rider 2024.2

### Removed

- Experimental OpenTelemetry support

## [1.2.0] - 2024-06-06

### Added

- [#177](https://github.com/rafaelldi/aspire-plugin/issues/177): Support `commandLineArgs` for the host projects from `launchSettings.json`
- New actions to the dashboard to run, debug and stop the host project

## [1.0.1] - 2024-05-27

### Fixed

- [#168](https://github.com/rafaelldi/aspire-plugin/issues/168): Aspire plugin does not boot dashboard

## [1.0.0] - 2024-05-24

### Changed

- Support for .NET Aspire 8.0.1

### Fixed

- [#140](https://github.com/rafaelldi/aspire-plugin/issues/140): Console output is incorrectly formatted when debugging code

## [0.7.1] - 2024-05-14

### Added

- Stop and Restart Resource actions to the dashboard
- Hot reload while running

## [0.7.0] - 2024-05-08

### Changed

- Support for .NET Aspire preview 7

## [0.6.1] - 2024-04-30

### Added

- Selector for launch profile in the run configuration
- Generate Aspire Host run configuration for each launchSettings profile

### Fixed

- [#125](https://github.com/rafaelldi/aspire-plugin/issues/125): Start session request handling

## [0.6.0] - 2024-04-25

### Changed

- Support for .NET Aspire preview 6

## [0.5.0] - 2024-04-12

### Changed

- [#109](https://github.com/rafaelldi/aspire-plugin/issues/109): Support for .NET Aspire preview 5

### Fixed

- [111](https://github.com/rafaelldi/aspire-plugin/issues/111): After starting the Aspire configuration, nothing happens

## [0.4.3] - 2024-04-09

### Changed

- Support for Rider 2024.1

### Fixed

- Manifest generation action
- [#102](https://github.com/rafaelldi/aspire-plugin/issues/102): Timeout from DCP

## [0.4.2] - 2024-04-02

### Changed

- Run configurations are no longer used to launch child projects
- Aspire host logs are displayed in the services tree node

## [0.4.1] - 2024-03-18

### Added

- Automatic connection to the database

## [0.4.0] - 2024-03-13

### Changed

- Support for .NET Aspire preview 4

## [0.3.0] - 2024-02-29

### Changed

- Update Aspire dashboard
- Support for Rider 2024.1

### Removed

- Setting to show services

## [0.2.4] - 2024-02-13

### Added

- Generate Aspire manifest action
- Update Aspire version to 8.0.0-preview.3.24105.21

## [0.2.3] - 2024-01-22

### Fixed

- [#39](https://github.com/rafaelldi/aspire-plugin/issues/39): Trace diagram can be broken because of the deprecated span attributes
- Fixed show Aspire dashboard action.
- [#24](https://github.com/rafaelldi/aspire-plugin/issues/24): Substitute environment variables for all Aspire projects 

### Changed

- Improve traces for gRPC and PostgreSQL

## [0.2.2] - 2024-01-16

### Added

- [#37](https://github.com/rafaelldi/aspire-plugin/issues/37): Action to show a diagram based on distributed traces
- Added project urls to the Services view

### Changed

- [#24](https://github.com/rafaelldi/aspire-plugin/issues/24): Improved handling of environment variables from Aspire host launchSettings file

## [0.2.1] - 2024-01-05

### Fixed

- A possible NullReferenceException when calling API by Aspire host

## [0.2.0] - 2024-01-02

### Added

- Dashboard in the Services tool window
- Metrics table and chart
- Troubleshooting page in the docs

### Fixed

- [#23](https://github.com/rafaelldi/aspire-plugin/issues/23): Aspire workload update on macOS and Linux

## [0.1.2] - 2023-12-21

### Added

- Documentation: https://rafaelldi.github.io/aspire-plugin/starter-topic.html
- Suggest updating Aspire workload

### Fixed

- Fix an issue when the Aspire host can exceed the execution time of the run configuration

## [0.1.1] - 2023-12-12

### Changed

- Require restart after installing

### Added

- Plugin icon and run configuration icon

## [0.1.0] - 2023-12-08

### Added

- Support for running and debugging of Aspire projects

[Unreleased]: https://github.com/JetBrains/aspire-plugin/compare/2.10.4...HEAD
[2.10.4]: https://github.com/JetBrains/aspire-plugin/compare/2.10.3...2.10.4
[2.10.3]: https://github.com/JetBrains/aspire-plugin/compare/2.10.2...2.10.3
[2.10.2]: https://github.com/JetBrains/aspire-plugin/compare/2.10.1...2.10.2
[2.10.1]: https://github.com/JetBrains/aspire-plugin/compare/2.10.0...2.10.1
[2.10.0]: https://github.com/JetBrains/aspire-plugin/compare/2.9.11...2.10.0
[2.9.11]: https://github.com/JetBrains/aspire-plugin/compare/2.9.10...2.9.11
[2.9.10]: https://github.com/JetBrains/aspire-plugin/compare/2.9.9...2.9.10
[2.9.9]: https://github.com/JetBrains/aspire-plugin/compare/2.9.8...2.9.9
[2.9.8]: https://github.com/JetBrains/aspire-plugin/compare/2.9.7...2.9.8
[2.9.7]: https://github.com/JetBrains/aspire-plugin/compare/2.9.6...2.9.7
[2.9.6]: https://github.com/JetBrains/aspire-plugin/compare/2.9.5...2.9.6
[2.9.5]: https://github.com/JetBrains/aspire-plugin/compare/2.9.4...2.9.5
[2.9.4]: https://github.com/JetBrains/aspire-plugin/compare/2.9.3...2.9.4
[2.9.3]: https://github.com/JetBrains/aspire-plugin/compare/2.9.2...2.9.3
[2.9.2]: https://github.com/JetBrains/aspire-plugin/compare/2.9.1...2.9.2
[2.9.1]: https://github.com/JetBrains/aspire-plugin/compare/2.9.0...2.9.1
[2.9.0]: https://github.com/JetBrains/aspire-plugin/compare/2.8.1...2.9.0
[2.8.1]: https://github.com/JetBrains/aspire-plugin/compare/2.8.0...2.8.1
[2.8.0]: https://github.com/JetBrains/aspire-plugin/compare/2.7.5...2.8.0
[2.7.5]: https://github.com/JetBrains/aspire-plugin/compare/2.7.4...2.7.5
[2.7.4]: https://github.com/JetBrains/aspire-plugin/compare/2.7.3...2.7.4
[2.7.3]: https://github.com/JetBrains/aspire-plugin/compare/2.7.2...2.7.3
[2.7.2]: https://github.com/JetBrains/aspire-plugin/compare/2.7.1...2.7.2
[2.7.1]: https://github.com/JetBrains/aspire-plugin/compare/2.7.0...2.7.1
[2.7.0]: https://github.com/JetBrains/aspire-plugin/compare/2.6.0...2.7.0
[2.6.0]: https://github.com/JetBrains/aspire-plugin/compare/2.5.3...2.6.0
[2.5.3]: https://github.com/JetBrains/aspire-plugin/compare/2.5.2...2.5.3
[2.5.2]: https://github.com/JetBrains/aspire-plugin/compare/2.5.1...2.5.2
[2.5.1]: https://github.com/JetBrains/aspire-plugin/compare/2.5.0...2.5.1
[2.5.0]: https://github.com/JetBrains/aspire-plugin/compare/2.4.3...2.5.0
[2.4.3]: https://github.com/JetBrains/aspire-plugin/compare/2.4.2...2.4.3
[2.4.2]: https://github.com/JetBrains/aspire-plugin/compare/2.4.1...2.4.2
[2.4.1]: https://github.com/JetBrains/aspire-plugin/compare/2.4.0...2.4.1
[2.4.0]: https://github.com/JetBrains/aspire-plugin/compare/2.3.1...2.4.0
[2.3.1]: https://github.com/JetBrains/aspire-plugin/compare/2.3.0...2.3.1
[2.3.0]: https://github.com/JetBrains/aspire-plugin/compare/2.2.1...2.3.0
[2.2.1]: https://github.com/JetBrains/aspire-plugin/compare/2.2.0...2.2.1
[2.2.0]: https://github.com/JetBrains/aspire-plugin/compare/2.1.0...2.2.0
[2.1.0]: https://github.com/JetBrains/aspire-plugin/compare/2.0.1...2.1.0
[2.0.1]: https://github.com/JetBrains/aspire-plugin/compare/2.0.0...2.0.1
[2.0.0]: https://github.com/JetBrains/aspire-plugin/compare/1.9.5...2.0.0
[1.9.5]: https://github.com/JetBrains/aspire-plugin/compare/1.9.4...1.9.5
[1.9.4]: https://github.com/JetBrains/aspire-plugin/compare/1.9.3...1.9.4
[1.9.3]: https://github.com/JetBrains/aspire-plugin/compare/1.9.2...1.9.3
[1.9.2]: https://github.com/JetBrains/aspire-plugin/compare/1.9.1...1.9.2
[1.9.1]: https://github.com/JetBrains/aspire-plugin/compare/1.9.0...1.9.1
[1.9.0]: https://github.com/JetBrains/aspire-plugin/compare/1.8.14...1.9.0
[1.8.14]: https://github.com/JetBrains/aspire-plugin/compare/1.8.13...1.8.14
[1.8.13]: https://github.com/JetBrains/aspire-plugin/compare/1.8.12...1.8.13
[1.8.12]: https://github.com/JetBrains/aspire-plugin/compare/1.8.11...1.8.12
[1.8.11]: https://github.com/JetBrains/aspire-plugin/compare/1.8.10...1.8.11
[1.8.10]: https://github.com/JetBrains/aspire-plugin/compare/1.8.9...1.8.10
[1.8.9]: https://github.com/JetBrains/aspire-plugin/compare/v1.8.8...1.8.9
[1.8.8]: https://github.com/JetBrains/aspire-plugin/compare/v1.8.7...v1.8.8
[1.8.7]: https://github.com/JetBrains/aspire-plugin/compare/v1.8.6...v1.8.7
[1.8.6]: https://github.com/JetBrains/aspire-plugin/compare/v1.8.5...v1.8.6
[1.8.5]: https://github.com/JetBrains/aspire-plugin/compare/v1.8.4...v1.8.5
[1.8.4]: https://github.com/JetBrains/aspire-plugin/compare/v1.8.3...v1.8.4
[1.8.3]: https://github.com/JetBrains/aspire-plugin/compare/v1.8.2...v1.8.3
[1.8.2]: https://github.com/JetBrains/aspire-plugin/compare/v1.8.1...v1.8.2
[1.8.1]: https://github.com/JetBrains/aspire-plugin/compare/v1.8.0...v1.8.1
[1.8.0]: https://github.com/JetBrains/aspire-plugin/compare/v1.7.10...v1.8.0
[1.7.10]: https://github.com/JetBrains/aspire-plugin/compare/v1.7.9...v1.7.10
[1.7.9]: https://github.com/JetBrains/aspire-plugin/compare/v1.7.8...v1.7.9
[1.7.8]: https://github.com/JetBrains/aspire-plugin/compare/v1.7.7...v1.7.8
[1.7.7]: https://github.com/JetBrains/aspire-plugin/compare/v1.7.6...v1.7.7
[1.7.6]: https://github.com/JetBrains/aspire-plugin/compare/v1.7.5...v1.7.6
[1.7.5]: https://github.com/JetBrains/aspire-plugin/compare/v1.7.4...v1.7.5
[1.7.4]: https://github.com/JetBrains/aspire-plugin/compare/v1.7.3...v1.7.4
[1.7.3]: https://github.com/JetBrains/aspire-plugin/compare/v1.7.2...v1.7.3
[1.7.2]: https://github.com/JetBrains/aspire-plugin/compare/v1.7.1...v1.7.2
[1.7.1]: https://github.com/JetBrains/aspire-plugin/compare/v1.7.0...v1.7.1
[1.7.0]: https://github.com/JetBrains/aspire-plugin/compare/v1.6.8...v1.7.0
[1.6.8]: https://github.com/JetBrains/aspire-plugin/compare/v1.6.7...v1.6.8
[1.6.7]: https://github.com/JetBrains/aspire-plugin/compare/v1.6.6...v1.6.7
[1.6.6]: https://github.com/JetBrains/aspire-plugin/compare/v1.6.5...v1.6.6
[1.6.5]: https://github.com/JetBrains/aspire-plugin/compare/v1.6.4...v1.6.5
[1.6.4]: https://github.com/JetBrains/aspire-plugin/compare/v1.6.3...v1.6.4
[1.6.3]: https://github.com/JetBrains/aspire-plugin/compare/v1.6.2...v1.6.3
[1.6.2]: https://github.com/JetBrains/aspire-plugin/compare/v1.6.1...v1.6.2
[1.6.1]: https://github.com/JetBrains/aspire-plugin/compare/v1.6.0...v1.6.1
[1.6.0]: https://github.com/JetBrains/aspire-plugin/compare/v1.5.2...v1.6.0
[1.5.2]: https://github.com/JetBrains/aspire-plugin/compare/v1.5.1...v1.5.2
[1.5.1]: https://github.com/JetBrains/aspire-plugin/compare/v1.5.0...v1.5.1
[1.5.0]: https://github.com/JetBrains/aspire-plugin/compare/v1.4.1...v1.5.0
[1.4.1]: https://github.com/JetBrains/aspire-plugin/compare/v1.4.0...v1.4.1
[1.4.0]: https://github.com/JetBrains/aspire-plugin/compare/v1.3.1...v1.4.0
[1.3.1]: https://github.com/JetBrains/aspire-plugin/compare/v1.3.0...v1.3.1
[1.3.0]: https://github.com/JetBrains/aspire-plugin/compare/v1.2.0...v1.3.0
[1.2.0]: https://github.com/JetBrains/aspire-plugin/compare/v1.0.1...v1.2.0
[1.0.1]: https://github.com/JetBrains/aspire-plugin/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/JetBrains/aspire-plugin/compare/v0.7.1...v1.0.0
[0.7.1]: https://github.com/JetBrains/aspire-plugin/compare/v0.7.0...v0.7.1
[0.7.0]: https://github.com/JetBrains/aspire-plugin/compare/v0.6.1...v0.7.0
[0.6.1]: https://github.com/JetBrains/aspire-plugin/compare/v0.6.0...v0.6.1
[0.6.0]: https://github.com/JetBrains/aspire-plugin/compare/v0.5.0...v0.6.0
[0.5.0]: https://github.com/JetBrains/aspire-plugin/compare/v0.4.3...v0.5.0
[0.4.3]: https://github.com/JetBrains/aspire-plugin/compare/v0.4.2...v0.4.3
[0.4.2]: https://github.com/JetBrains/aspire-plugin/compare/v0.4.1...v0.4.2
[0.4.1]: https://github.com/JetBrains/aspire-plugin/compare/v0.4.0...v0.4.1
[0.4.0]: https://github.com/JetBrains/aspire-plugin/compare/v0.3.0...v0.4.0
[0.3.0]: https://github.com/JetBrains/aspire-plugin/compare/v0.2.4...v0.3.0
[0.2.4]: https://github.com/JetBrains/aspire-plugin/compare/v0.2.3...v0.2.4
[0.2.3]: https://github.com/JetBrains/aspire-plugin/compare/v0.2.2...v0.2.3
[0.2.2]: https://github.com/JetBrains/aspire-plugin/compare/v0.2.1...v0.2.2
[0.2.1]: https://github.com/JetBrains/aspire-plugin/compare/v0.2.0...v0.2.1
[0.2.0]: https://github.com/JetBrains/aspire-plugin/compare/v0.1.2...v0.2.0
[0.1.2]: https://github.com/JetBrains/aspire-plugin/compare/v0.1.1...v0.1.2
[0.1.1]: https://github.com/JetBrains/aspire-plugin/compare/v0.1.0...v0.1.1
[0.1.0]: https://github.com/JetBrains/aspire-plugin/commits/v0.1.0
