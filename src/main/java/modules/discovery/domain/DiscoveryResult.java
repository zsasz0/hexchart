package modules.discovery.domain;

public sealed interface DiscoveryResult permits
        DiscoveryResult.Found,
        DiscoveryResult.NotFound,
        DiscoveryResult.Empty,
        DiscoveryResult.Failed {

    record Found(ProjectSources sources) implements DiscoveryResult {}
    record NotFound(String path) implements DiscoveryResult {}
    record Empty(String path) implements DiscoveryResult {}
    record Failed(String reason) implements DiscoveryResult {}
}
