package modules.diagram.adapters.cli;

import modules.diagram.domain.GenerationResult;
import modules.diagram.domain.RenderStyle;
import modules.diagram.in_ports.GenerateDiagramPort;

import java.nio.file.Path;

/** Driving adapter: parses CLI arguments and invokes GenerateDiagramPort. */
public final class CliCommandAdapter {

    private final GenerateDiagramPort generatePort;

    public CliCommandAdapter(GenerateDiagramPort generatePort) {
        this.generatePort = generatePort;
    }

    public int run(String[] args) {
        if (args == null || args.length == 0) {
            System.err.println("Usage: hexagonal-diagram-generator <project-dir> [-o <output.html>] [--title <title>] [--style new|old] [--descriptions <file.json>] [--init-descriptions]");
            return 2;
        }
        String projectDir = null;
        String outputPath = null;
        String title = null;
        RenderStyle style = RenderStyle.MODERN;
        String descriptionsPath = null;
        boolean initDescriptions = false;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if ("-o".equals(arg) || "--output".equals(arg)) {
                if (i + 1 < args.length) {
                    outputPath = args[++i];
                }
            } else if ("--title".equals(arg)) {
                if (i + 1 < args.length) {
                    title = args[++i];
                }
            } else if ("--descriptions".equals(arg)) {
                if (i + 1 < args.length) {
                    descriptionsPath = args[++i];
                }
            } else if ("--init-descriptions".equals(arg)) {
                initDescriptions = true;
            } else if ("--style".equals(arg)) {
                if (i + 1 < args.length) {
                    try {
                        style = RenderStyle.parse(args[++i]);
                    } catch (IllegalArgumentException ex) {
                        System.err.println(ex.getMessage());
                        return 2;
                    }
                }
            } else if (projectDir == null) {
                projectDir = arg;
            }
        }

        if (projectDir == null || projectDir.isBlank()) {
            System.err.println("Error: missing <project-dir>");
            return 2;
        }
        if (outputPath == null || outputPath.isBlank()) {
            Path p = Path.of(projectDir).toAbsolutePath().normalize();
            String name = p.getFileName() != null ? p.getFileName().toString() : "project";
            outputPath = name + "-hexagons.html";
        }

        GenerationResult result = generatePort.generate(projectDir, outputPath, title, style, descriptionsPath, initDescriptions);
        if (result instanceof GenerationResult.Generated gen) {
            System.out.printf("Generated %s [%s] (%d hexagon(s), %d link(s))%n",
                    gen.outputPath(), style.name().toLowerCase(), gen.hexagonCount(), gen.linkCount());
            return 0;
        }
        if (result instanceof GenerationResult.NotFound nf) {
            System.err.println("Project directory not found: " + nf.projectPath());
            return 1;
        }
        if (result instanceof GenerationResult.Failed failed) {
            System.err.println("Generation failed: " + failed.reason());
            return 1;
        }
        return 1;
    }
}
