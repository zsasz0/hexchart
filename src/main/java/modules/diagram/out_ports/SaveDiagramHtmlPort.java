package modules.diagram.out_ports;

import modules.diagram.domain.DiagramModel;
import modules.diagram.domain.RenderStyle;

/** Outbound port (needed by diagram): saves the rendered HTML diagram to a destination. */
public interface SaveDiagramHtmlPort {
    String saveHtml(DiagramModel model, String outputPath, RenderStyle style);
}
