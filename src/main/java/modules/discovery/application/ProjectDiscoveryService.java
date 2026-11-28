package modules.discovery.application;

import modules.discovery.domain.ArchitectureKind;
import modules.discovery.domain.DiscoveryResult;
import modules.discovery.domain.ModuleRoot;
import modules.discovery.domain.ProjectSources;
import modules.discovery.domain.SourceFile;
import modules.discovery.in_ports.DiscoverProjectPort;
import modules.discovery.out_ports.ReadJavaFilesPort;
import modules.discovery.out_ports.ReadProjectModulesPort;

import java.util.ArrayList;
import java.util.List;

/** Use case: discovers all Java sources across single or multi-module Maven projects. */
public final class ProjectDiscoveryService implements DiscoverProjectPort {

    private final ReadJavaFilesPort javaFilesPort;
    private final ReadProjectModulesPort projectModulesPort;

    public ProjectDiscoveryService(ReadJavaFilesPort javaFilesPort, ReadProjectModulesPort projectModulesPort) {
        this.javaFilesPort = javaFilesPort;
        this.projectModulesPort = projectModulesPort;
    }

    @Override
    public DiscoveryResult discover(String rootPath) {
        if (rootPath == null || rootPath.isBlank() || !javaFilesPort.directoryExists(rootPath)) {
            return new DiscoveryResult.NotFound(String.valueOf(rootPath));
        }
        try {
            List<ModuleRoot> modules = projectModulesPort.readModules(rootPath);
            if (modules.isEmpty()) {
                modules = List.of(new ModuleRoot("", rootPath));
            }
            List<SourceFile> files = new ArrayList<>();
            for (ModuleRoot mod : modules) {
                files.addAll(javaFilesPort.readJavaFiles(mod.name(), mod.path()));
            }
            if (files.isEmpty()) {
                return new DiscoveryResult.Empty(rootPath);
            }
            ArchitectureKind kind = modules.size() > 1
                    ? ArchitectureKind.MICROSERVICES
                    : ArchitectureKind.SINGLE;
            ProjectSources sources = new ProjectSources(
                    javaFilesPort.directoryName(rootPath),
                    rootPath,
                    kind,
                    modules,
                    files
            );
            return new DiscoveryResult.Found(sources);
        } catch (RuntimeException ex) {
            return new DiscoveryResult.Failed(ex.getMessage());
        }
    }
}
