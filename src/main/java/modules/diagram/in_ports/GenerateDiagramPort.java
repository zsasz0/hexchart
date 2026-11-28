package modules.diagram.in_ports;

import modules.diagram.domain.GenerationResult;
import modules.diagram.domain.RenderStyle;

/** Inbound port: generates an interactive HTML architecture diagram for a project. */
public interface GenerateDiagramPort {
    GenerationResult generate(
            String projectPath,
            String outputPath,
            String customTitle,
            RenderStyle style,
            String descriptionsPath,
            boolean initDescriptions
    );
}
