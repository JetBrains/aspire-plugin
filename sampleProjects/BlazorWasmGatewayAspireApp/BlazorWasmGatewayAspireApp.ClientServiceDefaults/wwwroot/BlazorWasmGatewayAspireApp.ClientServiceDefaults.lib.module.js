// Loads the configuration exposed by the Blazor Gateway (service URLs and OTLP settings)
// and passes it to the .NET runtime as environment variables.
export async function onRuntimeConfigLoaded(config) {
    try {
        // Resolve relative to <base href>, so it works under the app path prefix (/app/_blazor/_configuration)
        const configUrl = new URL('_blazor/_configuration', document.baseURI).href;
        const response = await fetch(configUrl);
        if (!response.ok) {
            return;
        }

        const serverConfig = await response.json();
        const environment = serverConfig?.webAssembly?.environment;
        if (environment) {
            config.environmentVariables ??= {};
            Object.assign(config.environmentVariables, environment);
        }
    } catch (error) {
        console.warn('Failed to load Aspire client configuration:', error);
    }
}
