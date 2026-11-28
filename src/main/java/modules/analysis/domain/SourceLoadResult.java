package modules.analysis.domain;

public sealed interface SourceLoadResult permits
        SourceLoadResult.Loaded,
        SourceLoadResult.NotFound,
        SourceLoadResult.Unavailable {

    record Loaded(RawProjectInput input) implements SourceLoadResult {}
    record NotFound(String path) implements SourceLoadResult {}
    record Unavailable(String reason) implements SourceLoadResult {}
}
