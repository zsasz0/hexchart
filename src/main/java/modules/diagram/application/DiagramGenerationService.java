package modules.diagram.application;

import modules.diagram.domain.ArchitectureLoadResult;
import modules.diagram.domain.DiagramModel;
import modules.diagram.domain.GenerationResult;
import modules.diagram.domain.ProjectDescriptions;
import modules.diagram.domain.RenderStyle;
import modules.diagram.in_ports.GenerateDiagramPort;
import modules.diagram.out_ports.LoadDescriptionsPort;
import modules.diagram.out_ports.LoadDiagramModelPort;
import modules.diagram.out_ports.SaveDescriptionsTemplatePort;
import modules.diagram.out_ports.SaveDiagramHtmlPort;

/** Use case: orchestrates loading a diagram model, merging developer descriptions, and saving its HTML diagram. */
public final class DiagramGenerationService implements GenerateDiagramPort {

    private final LoadDiagramModelPort loadModelPort;
    private final SaveDiagramHtmlPort saveHtmlPort;
    private final LoadDescriptionsPort loadDescriptionsPort;
    private final SaveDescriptionsTemplatePort saveDescriptionsTemplatePort;

    public DiagramGenerationService(
            LoadDiagramModelPort loadModelPort,
            SaveDiagramHtmlPort saveHtmlPort
    ) {
        this(loadModelPort, saveHtmlPort, (p, d) -> ProjectDescriptions.EMPTY, (p, m, d) -> "");
    }

    public DiagramGenerationService(
            LoadDiagramModelPort loadModelPort,
            SaveDiagramHtmlPort saveHtmlPort,
            LoadDescriptionsPort loadDescriptionsPort,
            SaveDescriptionsTemplatePort saveDescriptionsTemplatePort
    ) {
        this.loadModelPort = loadModelPort;
        this.saveHtmlPort = saveHtmlPort;
        this.loadDescriptionsPort = loadDescriptionsPort;
        this.saveDescriptionsTemplatePort = saveDescriptionsTemplatePort;
    }

    @Override
    public GenerationResult generate(
            String projectPath,
            String outputPath,
            String customTitle,
            RenderStyle style,
            String descriptionsPath,
            boolean initDescriptions
    ) {
        if (projectPath == null || projectPath.isBlank()) {
            return new GenerationResult.NotFound(String.valueOf(projectPath));
        }
        ArchitectureLoadResult loaded = loadModelPort.loadDiagramModel(projectPath, customTitle);
        if (loaded instanceof ArchitectureLoadResult.NotFound nf) {
            return new GenerationResult.NotFound(nf.path());
        }
        if (loaded instanceof ArchitectureLoadResult.Unavailable un) {
            return new GenerationResult.Failed(un.reason());
        }
        DiagramModel baseModel = ((ArchitectureLoadResult.Loaded) loaded).model();
        try {
            ProjectDescriptions descriptions = loadDescriptionsPort.load(projectPath, descriptionsPath);
            DiagramModel model = baseModel.withDescriptions(descriptions);
            if (initDescriptions) {
                saveDescriptionsTemplatePort.saveTemplate(projectPath, model, descriptionsPath);
            }
            String writtenPath = saveHtmlPort.saveHtml(model, outputPath, style == null ? RenderStyle.MODERN : style);
            return new GenerationResult.Generated(
                    writtenPath,
                    model.hexagons().size(),
                    model.links().size()
            );
        } catch (RuntimeException ex) {
            return new GenerationResult.Failed(ex.getMessage());
        }
    }
}
