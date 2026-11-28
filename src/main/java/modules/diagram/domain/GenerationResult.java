package modules.diagram.domain;

public sealed interface GenerationResult permits
        GenerationResult.Generated,
        GenerationResult.NotFound,
        GenerationResult.Failed {

    record Generated(String outputPath, int hexagonCount, int linkCount) implements GenerationResult {}
    record NotFound(String projectPath) implements GenerationResult {}
    record Failed(String reason) implements GenerationResult {}
}
