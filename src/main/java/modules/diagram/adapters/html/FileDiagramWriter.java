package modules.diagram.adapters.html;

import modules.diagram.domain.DiagramModel;
import modules.diagram.domain.RenderStyle;
import modules.diagram.out_ports.SaveDiagramHtmlPort;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class FileDiagramWriter implements SaveDiagramHtmlPort {

    private final HtmlDiagramRenderer classicRenderer;
    private final ModernHtmlDiagramRenderer modernRenderer;

    public FileDiagramWriter(HtmlDiagramRenderer classicRenderer, ModernHtmlDiagramRenderer modernRenderer) {
        this.classicRenderer = classicRenderer;
        this.modernRenderer = modernRenderer;
    }

    @Override
    public String saveHtml(DiagramModel model, String outputPath, RenderStyle style) {
        String html = (style == RenderStyle.CLASSIC)
                ? classicRenderer.render(model)
                : modernRenderer.render(model);
        Path target = Path.of(outputPath).toAbsolutePath().normalize();
        try {
            if (target.getParent() != null) {
                Files.createDirectories(target.getParent());
            }
            Files.writeString(target, html, StandardCharsets.UTF_8);
            return target.toString();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed writing diagram to " + target, e);
        }
    }
}
