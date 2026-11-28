package modules.analysis.application;

import modules.analysis.domain.ArchComponent;
import modules.analysis.domain.ArchEdge;
import modules.analysis.domain.ComponentRole;
import modules.analysis.domain.EdgeKind;
import modules.analysis.domain.FlowStep;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Traces representative end-to-end request chains across hexagons. */
public final class FlowTracer {

    public List<List<FlowStep>> trace(List<ArchEdge> edges, Map<String, ArchComponent> compById) {
        Map<String, List<String>> calls = new HashMap<>();
        Map<String, List<String>> implByPort = new HashMap<>();
        Map<String, List<String>> cross = new HashMap<>();

        for (ArchEdge e : edges) {
            if (e.kind() == EdgeKind.CALL) {
                calls.computeIfAbsent(e.sourceId(), k -> new ArrayList<>()).add(e.targetId());
            } else if (e.kind() == EdgeKind.IMPL) {
                implByPort.computeIfAbsent(e.targetId(), k -> new ArrayList<>()).add(e.sourceId());
            } else if (e.kind() == EdgeKind.CROSS) {
                cross.computeIfAbsent(e.sourceId(), k -> new ArrayList<>()).add(e.targetId());
            }
        }

        List<List<FlowStep>> flows = new ArrayList<>();
        for (Map.Entry<String, ArchComponent> entry : compById.entrySet()) {
            String startId = entry.getKey();
            ArchComponent start = entry.getValue();
            if (start.role() != ComponentRole.DRIVING_ADAPTER || !calls.containsKey(startId)) {
                continue;
            }
            List<FlowStep> chain = new ArrayList<>();
            chain.add(new FlowStep(start.name(), start.role()));
            String cur = calls.get(startId).get(0);
            Set<String> visited = new HashSet<>();
            visited.add(startId);

            for (int hop = 0; hop < 8; hop++) {
                if (visited.contains(cur) || !compById.containsKey(cur)) {
                    break;
                }
                visited.add(cur);
                ArchComponent c = compById.get(cur);
                chain.add(new FlowStep(c.name(), c.role()));
                if ((c.role() == ComponentRole.INBOUND_PORT || c.role() == ComponentRole.OUTBOUND_PORT)
                        && implByPort.containsKey(cur)) {
                    cur = implByPort.get(cur).get(0);
                } else if (c.role() == ComponentRole.ACL_ADAPTER && cross.containsKey(cur)) {
                    cur = cross.get(cur).get(0);
                } else if (c.role() == ComponentRole.CORE && calls.containsKey(cur)) {
                    cur = calls.get(cur).get(0);
                } else {
                    break;
                }
            }
            if (chain.size() >= 3) {
                flows.add(List.copyOf(chain));
            }
            if (flows.size() >= 3) {
                break;
            }
        }
        return List.copyOf(flows);
    }
}
