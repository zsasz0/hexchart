package modules.analysis.in_ports;

import modules.analysis.domain.AnalysisResult;

/** Inbound port (offered by analysis): analyzes a project into a hexagonal architecture snapshot. */
public interface AnalyzeArchitecturePort {
    AnalysisResult analyze(String projectPath);
}
