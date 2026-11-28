package modules.diagram.adapters.analysis;

import modules.analysis.domain.ArchComponent;
import modules.analysis.domain.ArchEdge;
import modules.analysis.domain.ArchitectureSnapshot;
import modules.analysis.domain.ArchitectureStyle;
import modules.analysis.domain.ComponentRole;
import modules.analysis.domain.EdgeKind;
import modules.analysis.domain.FlowStep;
import modules.analysis.domain.Hexagon;
import modules.diagram.domain.DiagramFlow;
import modules.diagram.domain.DiagramHexagon;
import modules.diagram.domain.DiagramLink;
import modules.diagram.domain.DiagramModel;
import modules.diagram.domain.DiagramNode;

import java.util.List;

/** Maps analysis domain types into diagram-owned DiagramModel (ACL boundary). */
public final class AnalysisDiagramMapper {

    public DiagramModel toDiagramModel(ArchitectureSnapshot snap, String customTitle) {
        int count = snap.hexagons().size();
        String title = (customTitle != null && !customTitle.isBlank())
                ? customTitle
                : snap.projectName() + " hexagons";
        String heading = count + " hexagon" + (count == 1 ? "" : "s") + " in "
                + (snap.style() == ArchitectureStyle.MICROSERVICES ? "separate services" : "one program");
        String lede = "Auto-generated from " + snap.projectName() + " (" + formatStyle(snap.style()) + "): "
                + count + " hexagon" + (count == 1 ? "" : "s") + ", "
                + snap.edges().size() + " links. Solid lines show calls, dashed lines show port implementations, "
                + "and purple lines show cross-hexagon calls.";

        List<DiagramHexagon> hexagons = snap.hexagons().stream()
                .map(AnalysisDiagramMapper::mapHexagon)
                .toList();
        List<DiagramLink> links = snap.edges().stream()
                .map(AnalysisDiagramMapper::mapEdge)
                .toList();
        List<DiagramFlow> flows = snap.flows().stream()
                .map(flow -> new DiagramFlow(flow.stream()
                        .map(s -> new DiagramFlow.Step(s.label(), cssForRole(s.role())))
                        .toList()))
                .toList();

        return new DiagramModel(title, heading, lede, formatStyle(snap.style()), hexagons, links, flows);
    }

    private static DiagramHexagon mapHexagon(Hexagon h) {
        return new DiagramHexagon(
                h.name(),
                h.roleLabel(),
                h.drivingAdapters().stream().map(AnalysisDiagramMapper::mapNode).toList(),
                h.inboundPorts().stream().map(AnalysisDiagramMapper::mapNode).toList(),
                h.core().stream().map(AnalysisDiagramMapper::mapNode).toList(),
                h.outboundPorts().stream().map(AnalysisDiagramMapper::mapNode).toList(),
                h.drivenAdapters().stream().map(AnalysisDiagramMapper::mapNode).toList()
        );
    }

    private static DiagramNode mapNode(ArchComponent c) {
        return new DiagramNode(c.id(), c.name(), cssForRole(c.role()), c.subtitle(), c.methods());
    }

    private static DiagramLink mapEdge(ArchEdge e) {
        String kind = switch (e.kind()) {
            case CALL -> "call";
            case IMPL -> "impl";
            case CROSS -> "cross";
        };
        return new DiagramLink(e.sourceId(), e.targetId(), kind);
    }

    private static String cssForRole(ComponentRole role) {
        return switch (role) {
            case DRIVING_ADAPTER, DRIVEN_ADAPTER -> "ad";
            case INBOUND_PORT, OUTBOUND_PORT -> "pt";
            case CORE -> "cl";
            case ACL_ADAPTER -> "lk acl";
            case PLACEHOLDER -> "dim";
        };
    }

    private static String formatStyle(ArchitectureStyle style) {
        return switch (style) {
            case SINGLE -> "single hexagon";
            case MODULAR_MONOLITH -> "modular monolith";
            case MICROSERVICES -> "microservices";
        };
    }
}
