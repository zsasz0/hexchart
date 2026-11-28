package modules.analysis.domain;

import java.util.List;

public record ArchitectureSnapshot(
        String projectName,
        ArchitectureStyle style,
        List<Hexagon> hexagons,
        List<ArchEdge> edges,
        List<List<FlowStep>> flows
) {
    public ArchitectureSnapshot {
        hexagons = List.copyOf(hexagons);
        edges = List.copyOf(edges);
        flows = flows.stream().map(List::copyOf).toList();
    }
}
