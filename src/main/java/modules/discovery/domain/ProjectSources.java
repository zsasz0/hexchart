package modules.discovery.domain;

import java.util.List;

public record ProjectSources(
        String projectName,
        String rootPath,
        ArchitectureKind kind,
        List<ModuleRoot> modules,
        List<SourceFile> javaFiles
) {
    public ProjectSources {
        modules = List.copyOf(modules);
        javaFiles = List.copyOf(javaFiles);
    }
}
