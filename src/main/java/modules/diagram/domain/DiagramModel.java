package modules.diagram.domain;

import java.util.List;

public record DiagramModel(
        String title,
        String heading,
        String lede,
        String architectureKind,
        List<DiagramHexagon> hexagons,
        List<DiagramLink> links,
        List<DiagramFlow> flows,
        ProjectDescriptions descriptions
) {
    public DiagramModel(
            String title,
            String heading,
            String lede,
            String architectureKind,
            List<DiagramHexagon> hexagons,
            List<DiagramLink> links,
            List<DiagramFlow> flows
    ) {
        this(title, heading, lede, architectureKind, hexagons, links, flows, ProjectDescriptions.EMPTY);
    }

    public DiagramModel {
        hexagons = List.copyOf(hexagons);
        links = List.copyOf(links);
        flows = List.copyOf(flows);
        descriptions = descriptions == null ? ProjectDescriptions.EMPTY : descriptions;
    }

    public DiagramModel withDescriptions(ProjectDescriptions newDescriptions) {
        return new DiagramModel(title, heading, lede, architectureKind, hexagons, links, flows, newDescriptions);
    }
}
