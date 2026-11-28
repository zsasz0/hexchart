package modules.diagram.domain;

import java.util.List;

public record DiagramHexagon(
        String name,
        String roleLabel,
        List<DiagramNode> driving,
        List<DiagramNode> inbound,
        List<DiagramNode> core,
        List<DiagramNode> outbound,
        List<DiagramNode> driven
) {
    public DiagramHexagon {
        driving = List.copyOf(driving);
        inbound = List.copyOf(inbound);
        core = List.copyOf(core);
        outbound = List.copyOf(outbound);
        driven = List.copyOf(driven);
    }
}
