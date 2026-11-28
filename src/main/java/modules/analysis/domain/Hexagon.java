package modules.analysis.domain;

import java.util.List;

public record Hexagon(
        String name,
        String roleLabel,
        List<ArchComponent> drivingAdapters,
        List<ArchComponent> inboundPorts,
        List<ArchComponent> core,
        List<ArchComponent> outboundPorts,
        List<ArchComponent> drivenAdapters
) {
    public Hexagon {
        drivingAdapters = List.copyOf(drivingAdapters);
        inboundPorts = List.copyOf(inboundPorts);
        core = List.copyOf(core);
        outboundPorts = List.copyOf(outboundPorts);
        drivenAdapters = List.copyOf(drivenAdapters);
    }
}
