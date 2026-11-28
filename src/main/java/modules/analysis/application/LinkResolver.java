package modules.analysis.application;

import modules.analysis.application.JavaSourceParser.ParsedType;
import modules.analysis.domain.ArchEdge;
import modules.analysis.domain.ComponentRole;
import modules.analysis.domain.EdgeKind;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Resolves IMPL, CALL, and CROSS edges among parsed hexagonal components. */
public final class LinkResolver {

    public record Resolution(
            List<ArchEdge> edges,
            Map<String, List<String>> crossTargetNamesByAdapter
    ) {
    }

    public Resolution resolve(List<ParsedType> visible, Map<ParsedType, String> idByType) {
        Map<String, ParsedType> byHexAndName = new HashMap<>();
        Map<String, ParsedType> portsByHexAndName = new HashMap<>();
        List<Map.Entry<String, ParsedType>> endpointControllers = new ArrayList<>();

        for (ParsedType p : visible) {
            String key = p.hexagon() + "::" + p.name();
            byHexAndName.put(key, p);
            if (p.role() == ComponentRole.INBOUND_PORT || p.role() == ComponentRole.OUTBOUND_PORT) {
                portsByHexAndName.put(key, p);
            }
            for (String ep : p.endpoints()) {
                String[] parts = ep.split(" ", 2);
                if (parts.length == 2) {
                    endpointControllers.add(Map.entry(parts[1], p));
                }
            }
        }

        Set<ArchEdge> edgeSet = new LinkedHashSet<>();
        Map<String, List<String>> crossTargets = new HashMap<>();

        // 1. Implements edges
        for (ParsedType p : visible) {
            String srcId = idByType.get(p);
            for (String iface : p.implementsList()) {
                ParsedType port = portsByHexAndName.get(p.hexagon() + "::" + iface);
                if (port != null) {
                    edgeSet.add(new ArchEdge(srcId, idByType.get(port), EdgeKind.IMPL));
                }
            }
        }

        // 2. Cross-module / cross-service and intra-module call edges
        for (ParsedType p : visible) {
            String srcId = idByType.get(p);

            for (String imp : p.imports()) {
                int dot = imp.lastIndexOf('.');
                if (dot <= 0) {
                    continue;
                }
                String impPkg = imp.substring(0, dot);
                String impCls = imp.substring(dot + 1);
                String impHex = JavaSourceParser.detectHexagon(impPkg, p.moduleName());
                if (!impHex.equals(p.hexagon())) {
                    ParsedType target = portsByHexAndName.get(impHex + "::" + impCls);
                    if (target != null && target.role() == ComponentRole.INBOUND_PORT) {
                        edgeSet.add(new ArchEdge(srcId, idByType.get(target), EdgeKind.CROSS));
                        crossTargets.computeIfAbsent(srcId, k -> new ArrayList<>()).add(target.name());
                    }
                }
            }

            for (String uri : p.uriCalls()) {
                String normUri = uri.replaceAll("\\{[^}]+}", "{id}");
                for (Map.Entry<String, ParsedType> entry : endpointControllers) {
                    ParsedType ctrl = entry.getValue();
                    if (ctrl.hexagon().equals(p.hexagon())) {
                        continue;
                    }
                    String normEp = entry.getKey().replaceAll("\\{[^}]+}", "{id}");
                    if (normUri.equals(normEp)) {
                        ParsedType target = findInboundPortUsedByController(ctrl, visible);
                        ParsedType resolvedTarget = target != null ? target : ctrl;
                        edgeSet.add(new ArchEdge(srcId, idByType.get(resolvedTarget), EdgeKind.CROSS));
                        crossTargets.computeIfAbsent(srcId, k -> new ArrayList<>()).add(resolvedTarget.name());
                    }
                }
            }

            for (ParsedType target : visible) {
                if (!target.hexagon().equals(p.hexagon()) || target == p) {
                    continue;
                }
                boolean isCall =
                        (p.role() == ComponentRole.DRIVING_ADAPTER && target.role() == ComponentRole.INBOUND_PORT)
                                || (p.role() == ComponentRole.CORE && target.role() == ComponentRole.OUTBOUND_PORT)
                                || (p.role() == ComponentRole.DRIVING_ADAPTER && target.role() == ComponentRole.OUTBOUND_PORT);
                if (isCall && Pattern.compile("\\b" + Pattern.quote(target.name()) + "\\b").matcher(p.cleanText()).find()) {
                    edgeSet.add(new ArchEdge(srcId, idByType.get(target), EdgeKind.CALL));
                }
            }
        }

        return new Resolution(List.copyOf(edgeSet), crossTargets);
    }

    private static ParsedType findInboundPortUsedByController(ParsedType ctrl, List<ParsedType> visible) {
        for (ParsedType cand : visible) {
            if (cand.hexagon().equals(ctrl.hexagon()) && cand.role() == ComponentRole.INBOUND_PORT) {
                if (Pattern.compile("\\b" + Pattern.quote(cand.name()) + "\\b").matcher(ctrl.cleanText()).find()) {
                    return cand;
                }
            }
        }
        return null;
    }
}
