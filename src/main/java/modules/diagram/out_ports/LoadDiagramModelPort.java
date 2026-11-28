package modules.diagram.out_ports;

import modules.diagram.domain.ArchitectureLoadResult;

/** Outbound port (needed by diagram): loads a DiagramModel for the target project. */
public interface LoadDiagramModelPort {
    ArchitectureLoadResult loadDiagramModel(String projectPath, String customTitle);
}
