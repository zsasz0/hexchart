package modules.analysis.adapters.discovery;

import modules.analysis.domain.RawProjectInput;
import modules.analysis.domain.RawProjectInput.RawSourceUnit;
import modules.discovery.domain.ArchitectureKind;
import modules.discovery.domain.ProjectSources;

/** Maps discovery domain types into analysis-owned RawProjectInput (ACL boundary). */
public final class DiscoveryAnalysisMapper {

    public RawProjectInput toAnalysisInput(ProjectSources sources) {
        boolean multi = sources.kind() == ArchitectureKind.MICROSERVICES;
        return new RawProjectInput(
                sources.projectName(),
                multi,
                sources.javaFiles().stream()
                        .map(f -> new RawSourceUnit(f.moduleName(), f.relativePath(), f.content()))
                        .toList()
        );
    }
}
