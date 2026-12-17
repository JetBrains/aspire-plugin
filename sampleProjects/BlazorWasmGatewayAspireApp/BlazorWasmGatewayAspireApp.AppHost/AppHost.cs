#pragma warning disable ASPIREBLAZOR001

var builder = DistributedApplication.CreateBuilder(args);

var weatherApi = builder.AddDotnetProject("weatherapi", "../BlazorWasmGatewayAspireApp.ApiService/BlazorWasmGatewayAspireApp.ApiService.csproj")
    .WithHttpHealthCheck("/health");

// The WASM app is not launched as a process; the gateway serves it at /app/
var blazorApp = builder.AddBlazorWasmApp("app", "../BlazorWasmApp/BlazorWasmApp.csproj")
    .WithReference(weatherApi);

builder.AddDotnetProjectBlazorGateway("gateway")
    .WithExternalHttpEndpoints()
    .WithBlazorClientApp(blazorApp);

builder.Build().Run();

#pragma warning restore ASPIREBLAZOR001
