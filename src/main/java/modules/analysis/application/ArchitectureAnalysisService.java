package modules.analysis.application;

import modules.analysis.application.JavaSourceParser.ParsedType;
import modules.analysis.domain.AnalysisResult;
import modules.analysis.domain.ArchComponent;
import modules.analysis.domain.ArchEdge;
import modules.analysis.domain.ArchitectureSnapshot;
import modules.analysis.domain.ArchitectureStyle;
import modules.analysis.domain.ComponentRole;
import modules.analysis.domain.EdgeKind;
import modules.analysis.domain.FlowStep;
import modules.analysis.domain.Hexagon;
import modules.analysis.domain.RawProjectInput;
import modules.analysis.domain.RawProjectInput.RawSourceUnit;
import modules.analysis.domain.SourceLoadResult;
import modules.analysis.in_ports.AnalyzeArchitecturePort;
import modules.analysis.out_ports.LoadRawSourcesPort;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Use case: classifies hexagonal roles, resolves links, and traces end-to-end flows. */
public final class ArchitectureAnalysisService implements AnalyzeArchitecturePort {

    private final LoadRawSourcesPort rawSourcesPort;
    private final JavaSourceParser parser;
    private final LinkResolver linkResolver;
    private final FlowTracer flowTracer;

    public ArchitectureAnalysisService(
            LoadRawSourcesPort rawSourcesPort,
            JavaSourceParser parser,
            LinkResolver linkResolver,
            FlowTracer flowTracer
    ) {
        this.rawSourcesPort = rawSourcesPort;
        this.parser = parser;
        this.linkResolver = linkResolver;
        this.flowTracer = flowTracer;
    }

    @Override
    public AnalysisResult analyze(String projectPath) {
        SourceLoadResult loaded = rawSourcesPort.loadRawSources(projectPath);
        if (loaded instanceof SourceLoadResult.NotFound nf) {
            return new AnalysisResult.NotFound(nf.path());
        }
        if (loaded instanceof SourceLoadResult.Unavailable un) {
            return new AnalysisResult.Unavailable(un.reason());
        }
        RawProjectInput input = ((SourceLoadResult.Loaded) loaded).input();

        List<ParsedType> allParsed = new ArrayList<>();
        for (RawSourceUnit unit : input.units()) {
            ParsedType parsed = parser.parse(unit.moduleName(), unit.content());
            if (parsed != null) {
                allParsed.add(parsed);
            }
        }

        String mainText = allParsed.stream()
                .filter(ParsedType::isMain)
                .map(ParsedType::cleanText)
                .collect(Collectors.joining("\n"));

        List<ParsedType> visible = allParsed.stream()
                .filter(p -> !p.isMain())
                .filter(p -> !p.isDto() && !p.isEntity() && !p.isRepository())
                .filter(p -> !(p.isMapper() && p.implementsList().isEmpty()))
                .toList();

        if (visible.isEmpty()) {
            return new AnalysisResult.Unavailable("No hexagonal Java components found in " + projectPath);
        }

        Map<ParsedType, String> idByType = assignIds(visible);
        LinkResolver.Resolution resolution = linkResolver.resolve(visible, idByType);

        Map<String, ArchComponent> compById = new LinkedHashMap<>();
        Map<String, List<ArchComponent>> groupedByHex = new LinkedHashMap<>();

        for (ParsedType p : visible) {
            String cid = idByType.get(p);
            ComponentRole role = p.role();
            if (resolution.crossTargetNamesByAdapter().containsKey(cid)) {
                role = ComponentRole.ACL_ADAPTER;
            } else if (role == ComponentRole.DRIVEN_ADAPTER
                    && p.implementsList().isEmpty()
                    && !mainText.contains(p.name())) {
                role = ComponentRole.PLACEHOLDER;
            }

            String subtitle = buildSubtitle(p, role, resolution.crossTargetNamesByAdapter().get(cid));
            ArchComponent comp = new ArchComponent(cid, p.name(), p.hexagon(), role, subtitle, p.methods());
            compById.put(cid, comp);
            groupedByHex.computeIfAbsent(p.hexagon(), k -> new ArrayList<>()).add(comp);
        }

        Set<String> providers = new HashSet<>();
        Set<String> consumers = new HashSet<>();
        for (ArchEdge e : resolution.edges()) {
            if (e.kind() == EdgeKind.CROSS) {
                ArchComponent src = compById.get(e.sourceId());
                ArchComponent dst = compById.get(e.targetId());
                if (src != null) consumers.add(src.hexagon());
                if (dst != null) providers.add(dst.hexagon());
            }
        }

        List<Hexagon> hexagons = new ArrayList<>();
        for (Map.Entry<String, List<ArchComponent>> entry : groupedByHex.entrySet()) {
            String hname = entry.getKey();
            String roleLabel = input.multiModule() ? "service"
                    : (providers.contains(hname) && !consumers.contains(hname)) ? "provider"
                    : (consumers.contains(hname) && !providers.contains(hname)) ? "consumer"
                    : "hexagon";

            List<ArchComponent> driving = new ArrayList<>();
            List<ArchComponent> inbound = new ArrayList<>();
            List<ArchComponent> core = new ArrayList<>();
            List<ArchComponent> outbound = new ArrayList<>();
            List<ArchComponent> driven = new ArrayList<>();

            for (ArchComponent c : entry.getValue()) {
                switch (c.role()) {
                    case DRIVING_ADAPTER -> driving.add(c);
                    case INBOUND_PORT -> inbound.add(c);
                    case CORE -> core.add(c);
                    case OUTBOUND_PORT -> outbound.add(c);
                    case DRIVEN_ADAPTER, ACL_ADAPTER, PLACEHOLDER -> driven.add(c);
                }
            }
            core = compactCore(hname, core);
            hexagons.add(new Hexagon(hname, roleLabel, driving, inbound, core, outbound, driven));
        }

        hexagons.sort(Comparator
                .comparingInt((Hexagon h) -> "consumer".equals(h.roleLabel()) ? 0 : "provider".equals(h.roleLabel()) ? 1 : 2)
                .thenComparing(Hexagon::name));

        ArchitectureStyle style = input.multiModule()
                ? ArchitectureStyle.MICROSERVICES
                : (hexagons.size() > 1 ? ArchitectureStyle.MODULAR_MONOLITH : ArchitectureStyle.SINGLE);

        List<List<FlowStep>> flows = flowTracer.trace(resolution.edges(), compById);
        return new AnalysisResult.Analyzed(
                new ArchitectureSnapshot(input.projectName(), style, hexagons, resolution.edges(), flows)
        );
    }

    private static Map<ParsedType, String> assignIds(List<ParsedType> visible) {
        Map<ParsedType, String> ids = new HashMap<>();
        Set<String> used = new HashSet<>();
        for (ParsedType p : visible) {
            String base = (p.hexagon() + "_" + p.name()).replaceAll("[^A-Za-z0-9_]", "_");
            String cid = base;
            int i = 2;
            while (!used.add(cid)) {
                cid = base + "_" + i++;
            }
            ids.put(p, cid);
        }
        return ids;
    }

    private static String buildSubtitle(ParsedType p, ComponentRole role, List<String> crossTargets) {
        if (!p.endpoints().isEmpty()) {
            return String.join("\n", p.endpoints());
        }
        if (p.isAdvice()) {
            return "errors to HTTP status codes";
        }
        if (role == ComponentRole.PLACEHOLDER) {
            return "not wired to any port yet";
        }
        if (crossTargets != null && !crossTargets.isEmpty()) {
            return "calls " + crossTargets.stream().distinct().sorted().collect(Collectors.joining(", "));
        }
        return "";
    }

    private static List<ArchComponent> compactCore(String hexagon, List<ArchComponent> core) {
        if (core.size() <= 5) {
            return core;
        }
        List<ArchComponent> primary = new ArrayList<>();
        List<ArchComponent> models = new ArrayList<>();
        for (ArchComponent c : core) {
            if (c.name().endsWith("Service") || c.name().endsWith("Controller")
                    || c.name().endsWith("Player") || c.name().endsWith("Rules")
                    || c.name().endsWith("Search") || c.name().endsWith("Resolver")
                    || c.name().endsWith("Parser") || c.name().endsWith("Tracer")) {
                primary.add(c);
            } else {
                models.add(c);
            }
        }
        if (models.isEmpty()) {
            return core;
        }
        String names = models.stream().limit(10).map(ArchComponent::name).collect(Collectors.joining(", "));
        if (models.size() > 10) {
            names += "...";
        }
        primary.add(new ArchComponent(
                hexagon + "_domain_types",
                names,
                hexagon,
                ComponentRole.CORE,
                "domain & model types",
                List.of()
        ));
        return primary;
    }
}
