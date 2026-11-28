package main;

import modules.analysis.adapters.discovery.DiscoveryAnalysisMapper;
import modules.analysis.adapters.discovery.DiscoveryToAnalysisAdapter;
import modules.analysis.application.ArchitectureAnalysisService;
import modules.analysis.application.FlowTracer;
import modules.analysis.application.JavaSourceParser;
import modules.analysis.application.LinkResolver;
import modules.analysis.in_ports.AnalyzeArchitecturePort;
import modules.diagram.adapters.analysis.AnalysisDiagramMapper;
import modules.diagram.adapters.analysis.AnalysisToDiagramAdapter;
import modules.diagram.adapters.cli.CliCommandAdapter;
import modules.diagram.adapters.descriptions.JsonDescriptionsAdapter;
import modules.diagram.adapters.html.FileDiagramWriter;
import modules.diagram.adapters.html.HtmlDiagramRenderer;
import modules.diagram.adapters.html.ModernHtmlDiagramRenderer;
import modules.diagram.application.DiagramGenerationService;
import modules.diagram.in_ports.GenerateDiagramPort;
import modules.discovery.adapters.filesystem.FileSystemTreeAdapter;
import modules.discovery.adapters.filesystem.MavenPomAdapter;
import modules.discovery.application.ProjectDiscoveryService;
import modules.discovery.in_ports.DiscoverProjectPort;

/** Composition root: wires the three hexagons (discovery -> analysis -> diagram) and their ACLs. */
public final class CompositionRoot {

    public CliCommandAdapter createCli() {
        // Hexagon 1: discovery (provider)
        DiscoverProjectPort discoverPort = new ProjectDiscoveryService(
                new FileSystemTreeAdapter(),
                new MavenPomAdapter()
        );

        // Hexagon 2: analysis (consumes discovery via ACL, provides to diagram)
        AnalyzeArchitecturePort analyzePort = new ArchitectureAnalysisService(
                new DiscoveryToAnalysisAdapter(discoverPort, new DiscoveryAnalysisMapper()),
                new JavaSourceParser(),
                new LinkResolver(),
                new FlowTracer()
        );

        // Hexagon 3: diagram (consumes analysis via ACL, renders HTML, exposes CLI)
        JsonDescriptionsAdapter descriptionsAdapter = new JsonDescriptionsAdapter();
        GenerateDiagramPort generatePort = new DiagramGenerationService(
                new AnalysisToDiagramAdapter(analyzePort, new AnalysisDiagramMapper()),
                new FileDiagramWriter(new HtmlDiagramRenderer(), new ModernHtmlDiagramRenderer()),
                descriptionsAdapter,
                descriptionsAdapter
        );

        return new CliCommandAdapter(generatePort);
    }
}
