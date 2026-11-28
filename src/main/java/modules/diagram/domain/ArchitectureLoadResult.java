package modules.diagram.domain;

public sealed interface ArchitectureLoadResult permits
        ArchitectureLoadResult.Loaded,
        ArchitectureLoadResult.NotFound,
        ArchitectureLoadResult.Unavailable {

    record Loaded(DiagramModel model) implements ArchitectureLoadResult {}
    record NotFound(String path) implements ArchitectureLoadResult {}
    record Unavailable(String reason) implements ArchitectureLoadResult {}
}
