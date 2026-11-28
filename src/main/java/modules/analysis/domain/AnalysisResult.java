package modules.analysis.domain;

public sealed interface AnalysisResult permits
        AnalysisResult.Analyzed,
        AnalysisResult.NotFound,
        AnalysisResult.Unavailable {

    record Analyzed(ArchitectureSnapshot snapshot) implements AnalysisResult {}
    record NotFound(String path) implements AnalysisResult {}
    record Unavailable(String reason) implements AnalysisResult {}
}
