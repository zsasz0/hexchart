package integration;

import main.CompositionRoot;
import modules.diagram.adapters.cli.CliCommandAdapter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiagramGenerationIntegrationTest {

    @TempDir
    Path tempDir;

    @Test
    void generates_diagram_for_self_prj3_in_both_styles() throws Exception {
        Path selfRoot = Path.of("").toAbsolutePath().normalize();
        CliCommandAdapter cli = new CompositionRoot().createCli();

        Path outNew = tempDir.resolve("prj3-new.html");
        assertEquals(0, cli.run(new String[]{selfRoot.toString(), "-o", outNew.toString(), "--style", "new"}));
        String htmlNew = Files.readString(outNew);
        assertTrue(htmlNew.contains("Discovery hexagon"));
        assertTrue(htmlNew.contains("id=\"searchBox\""));
        assertTrue(htmlNew.contains("id=\"fCross\""));
        assertTrue(htmlNew.contains("id=\"inspectBtn\""));
        assertTrue(htmlNew.contains("id=\"inspectorPanel\""));
        assertTrue(htmlNew.contains("class=\"info-btn hex-info\""));
        assertTrue(htmlNew.contains("class=\"info-btn card-info\""));
        assertTrue(htmlNew.contains("What it offers"));
        assertTrue(htmlNew.contains("What it requests"));
        assertTrue(htmlNew.contains("No description provided yet."));

        Path descFile = tempDir.resolve("custom-descriptions.json");
        assertEquals(0, cli.run(new String[]{
                selfRoot.toString(), "-o", outNew.toString(), "--descriptions", descFile.toString(), "--init-descriptions"
        }));
        assertTrue(Files.isRegularFile(descFile));
        String templateJson = Files.readString(descFile);
        assertTrue(templateJson.contains("\"discovery\""));
        assertTrue(templateJson.contains("\"analysis_AnalyzeArchitecturePort\""));

        String filled = templateJson.replaceFirst(
                "\"description\": \"\"",
                "\"description\": \"Custom hexagon description from developer\""
        );
        Files.writeString(descFile, filled);
        assertEquals(0, cli.run(new String[]{
                selfRoot.toString(), "-o", outNew.toString(), "--descriptions", descFile.toString()
        }));
        String htmlWithDesc = Files.readString(outNew);
        assertTrue(htmlWithDesc.contains("Custom hexagon description from developer"));

        Path outOld = tempDir.resolve("prj3-old.html");
        assertEquals(0, cli.run(new String[]{selfRoot.toString(), "-o", outOld.toString(), "--style", "old"}));
        String htmlOld = Files.readString(outOld);
        assertTrue(htmlOld.contains("Discovery hexagon"));
        assertTrue(htmlOld.contains("AnalysisToDiagramAdapter"));
    }

    @Test
    void generates_diagrams_for_prj1_and_prj2_if_present() throws Exception {
        CliCommandAdapter cli = new CompositionRoot().createCli();
        Path prj1 = Path.of("..", "prj1", "checkers-hexagonal").toAbsolutePath().normalize();
        if (Files.isDirectory(prj1)) {
            Path out1 = tempDir.resolve("prj1.html");
            assertEquals(0, cli.run(new String[]{prj1.toString(), "-o", out1.toString()}));
            String html1 = Files.readString(out1);
            assertTrue(html1.contains("Game hexagon"));
            assertTrue(html1.contains("Ai hexagon") || html1.contains("UI hexagon") || html1.contains("Ui hexagon"));
        }

        Path prj2Mono = Path.of("..", "prj2", "user-payment-hexagonal_Addon_Modular_Monolith").toAbsolutePath().normalize();
        if (Files.isDirectory(prj2Mono)) {
            Path out2 = tempDir.resolve("prj2-mono.html");
            assertEquals(0, cli.run(new String[]{prj2Mono.toString(), "-o", out2.toString()}));
            String html2 = Files.readString(out2);
            assertTrue(html2.contains("Payment hexagon"));
            assertTrue(html2.contains("User hexagon"));
            assertTrue(html2.contains("UserAclAdapter"));
        }

        Path prj2Micro = Path.of("..", "prj2", "user-payment-hexagonal_Addon_microservices").toAbsolutePath().normalize();
        if (Files.isDirectory(prj2Micro)) {
            Path out3 = tempDir.resolve("prj2-micro.html");
            assertEquals(0, cli.run(new String[]{prj2Micro.toString(), "-o", out3.toString()}));
            String html3 = Files.readString(out3);
            assertTrue(html3.contains("UserHttpClientAdapter"));
            assertTrue(html3.contains("\"cross\""));
        }
    }
}
