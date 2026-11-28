package modules.analysis.domain;

import java.util.List;

/** Analysis-owned representation of discovered raw Java sources. */
public record RawProjectInput(
        String projectName,
        boolean multiModule,
        List<RawSourceUnit> units
) {
    public RawProjectInput {
        units = List.copyOf(units);
    }

    public record RawSourceUnit(String moduleName, String relativePath, String content) {
    }
}
