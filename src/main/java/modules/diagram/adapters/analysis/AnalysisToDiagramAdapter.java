package modules.diagram.adapters.analysis;

import modules.analysis.domain.AnalysisResult;
import modules.analysis.in_ports.AnalyzeArchitecturePort;
import modules.diagram.domain.ArchitectureLoadResult;
import modules.diagram.out_ports.LoadDiagramModelPort;

/**
 * Diagram-side ACL adapter: the ONLY package in modules.diagram allowed to import
 * modules.analysis (and only its public inbound port and domain types).
 */
public final class AnalysisToDiagramAdapter implements LoadDiagramModelPort {

    private final AnalyzeArchitecturePort analyzePort;
    private final AnalysisDiagramMapper mapper;

    public AnalysisToDiagramAdapter(AnalyzeArchitecturePort analyzePort, AnalysisDiagramMapper mapper) {
        this.analyzePort = analyzePort;
        this.mapper = mapper;
    }

    @Override
    public ArchitectureLoadResult loadDiagramModel(String projectPath, String customTitle) {
        try {
            AnalysisResult res = analyzePort.analyze(projectPath);
            if (res instanceof AnalysisResult.Analyzed analyzed) {
                return new ArchitectureLoadResult.Loaded(mapper.toDiagramModel(analyzed.snapshot(), customTitle));
            }
            if (res instanceof AnalysisResult.NotFound nf) {
                return new ArchitectureLoadResult.NotFound(nf.path());
            }
            if (res instanceof AnalysisResult.Unavailable un) {
                return new ArchitectureLoadResult.Unavailable(un.reason());
            }
            return new ArchitectureLoadResult.Unavailable("Unknown analysis result");
        } catch (RuntimeException ex) {
            return new ArchitectureLoadResult.Unavailable(ex.getMessage());
        }
    }
}
