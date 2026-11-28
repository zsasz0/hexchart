package modules.diagram.out_ports;

import modules.diagram.domain.DiagramModel;

/** Outbound port: creates or updates a developer descriptions template file. */
public interface SaveDescriptionsTemplatePort {
    String saveTemplate(String projectPath, DiagramModel model, String customDescriptionsPath);
}
