using Microsoft.AspNetCore.Components.Web;
using Microsoft.AspNetCore.Components.WebAssembly.Hosting;
using Microsoft.Extensions.Hosting;
using BlazorWasmApp;

var builder = WebAssemblyHostBuilder.CreateDefault(args);
builder.RootComponents.Add<App>("#app");
builder.RootComponents.Add<HeadOutlet>("head::after");

builder.AddBlazorClientServiceDefaults();

builder.Services.AddHttpClient<WeatherApiClient>(client =>
{
    // "weatherapi" is resolved with service discovery from the configuration provided by the gateway
    client.BaseAddress = new Uri("https+http://weatherapi");
});

var host = builder.Build();

host.StartBlazorClientTelemetry();

await host.RunAsync();
