var builder = DistributedApplication.CreateBuilder(args);

builder.AddDotnetProject("blazor-wasm", "../BlazorWasmApp/BlazorWasmApp.csproj");

builder.Build().Run();
