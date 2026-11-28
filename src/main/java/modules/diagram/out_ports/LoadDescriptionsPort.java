package modules.diagram.out_ports;

import modules.diagram.domain.ProjectDescriptions;

/** Outbound port: loads developer-authored descriptions (e.g. hexagonal-descriptions.json). */
public interface LoadDescriptionsPort {
    ProjectDescriptions load(String projectPath, String customDescriptionsPath);
}
