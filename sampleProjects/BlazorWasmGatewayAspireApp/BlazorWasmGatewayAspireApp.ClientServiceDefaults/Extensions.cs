using Microsoft.AspNetCore.Components.WebAssembly.Hosting;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using OpenTelemetry.Logs;
using OpenTelemetry.Metrics;
using OpenTelemetry.Resources;
using OpenTelemetry.Trace;

namespace Microsoft.Extensions.Hosting;

// Adds Aspire services for a Blazor WebAssembly client served by the Blazor Gateway:
// service discovery and OpenTelemetry exported through the gateway's OTLP proxy.
// The gateway configuration is loaded by the JS initializer in wwwroot.
public static class Extensions
{
    public static WebAssemblyHostBuilder AddBlazorClientServiceDefaults(this WebAssemblyHostBuilder builder)
    {
        // The JS initializer passes the gateway configuration as environment variables,
        // but WebAssembly doesn't add them to IConfiguration by default.
        builder.Configuration.AddEnvironmentVariables();

        builder.ConfigureOpenTelemetry();

        builder.Services.AddServiceDiscovery();

        builder.Services.ConfigureHttpClientDefaults(http =>
        {
            http.AddServiceDiscovery();
        });

        return builder;
    }

    // WebAssembly doesn't start IHostedService, so the OpenTelemetry providers have to be created manually.
    public static WebAssemblyHost StartBlazorClientTelemetry(this WebAssemblyHost host)
    {
        _ = host.Services.GetService<MeterProvider>();
        _ = host.Services.GetService<TracerProvider>();

        return host;
    }

    private static WebAssemblyHostBuilder ConfigureOpenTelemetry(this WebAssemblyHostBuilder builder)
    {
        var otlpPathBase = builder.Configuration["OTEL_EXPORTER_OTLP_ENDPOINT"];
        if (string.IsNullOrEmpty(otlpPathBase))
        {
            return builder;
        }

        var serviceName = builder.Configuration["OTEL_SERVICE_NAME"] ?? "app";
        var otlpEndpoint = new Uri(new Uri(builder.HostEnvironment.BaseAddress), $"{otlpPathBase.TrimEnd('/')}/");

        builder.Services.AddOpenTelemetry()
            .ConfigureResource(resource => resource.AddService(serviceName, serviceInstanceId: serviceName))
            .WithLogging(
                logging => logging.AddOtlpExporter(options => options.Endpoint = new Uri(otlpEndpoint, "v1/logs")),
                options =>
                {
                    options.IncludeFormattedMessage = true;
                    options.IncludeScopes = true;
                })
            .WithMetrics(metrics => metrics
                .AddHttpClientInstrumentation()
                .AddOtlpExporter(options => options.Endpoint = new Uri(otlpEndpoint, "v1/metrics")))
            .WithTracing(tracing => tracing
                .AddHttpClientInstrumentation()
                .AddOtlpExporter(options => options.Endpoint = new Uri(otlpEndpoint, "v1/traces")));

        return builder;
    }
}
