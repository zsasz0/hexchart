package modules.diagram.adapters.descriptions;

import modules.diagram.domain.ComponentDescription;
import modules.diagram.domain.DiagramHexagon;
import modules.diagram.domain.DiagramModel;
import modules.diagram.domain.DiagramNode;
import modules.diagram.domain.ProjectDescriptions;
import modules.diagram.out_ports.LoadDescriptionsPort;
import modules.diagram.out_ports.SaveDescriptionsTemplatePort;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Driven adapter: reads and writes developer-authored descriptions in
 * {@code hexagonal-descriptions.json} without external JSON dependencies.
 */
public final class JsonDescriptionsAdapter implements LoadDescriptionsPort, SaveDescriptionsTemplatePort {

    public static final String DEFAULT_FILE_NAME = "hexagonal-descriptions.json";

    @Override
    public ProjectDescriptions load(String projectPath, String customDescriptionsPath) {
        Path file = resolvePath(projectPath, customDescriptionsPath);
        if (!Files.isRegularFile(file)) {
            return ProjectDescriptions.EMPTY;
        }
        try {
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            return parse(raw);
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to read descriptions file " + file, ex);
        }
    }

    @Override
    public String saveTemplate(String projectPath, DiagramModel model, String customDescriptionsPath) {
        Path file = resolvePath(projectPath, customDescriptionsPath);
        ProjectDescriptions existing = model.descriptions();

        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"hexagons\": {\n");
        List<DiagramHexagon> hexagons = model.hexagons();
        for (int i = 0; i < hexagons.size(); i++) {
            DiagramHexagon h = hexagons.get(i);
            ComponentDescription d = existing.forHexagon(h.name());
            sb.append("    \"").append(esc(h.name())).append("\": {\n");
            sb.append("      \"role\": \"").append(esc(d.role())).append("\",\n");
            sb.append("      \"description\": \"").append(esc(d.description())).append("\",\n");
            sb.append("      \"offers\": \"").append(esc(d.offers())).append("\",\n");
            sb.append("      \"requests\": \"").append(esc(d.requests())).append("\"\n");
            sb.append("    }").append(i < hexagons.size() - 1 ? "," : "").append("\n");
        }
        sb.append("  },\n");
        sb.append("  \"components\": {\n");

        Map<String, ComponentEntry> ordered = new LinkedHashMap<>();
        for (DiagramHexagon h : hexagons) {
            collect(ordered, h.name(), "Driving Adapter", h.driving());
            collect(ordered, h.name(), "Inbound Port", h.inbound());
            collect(ordered, h.name(), "Hexagon Core", h.core());
            collect(ordered, h.name(), "Outbound Port", h.outbound());
            collect(ordered, h.name(), "Driven Adapter", h.driven());
        }

        int idx = 0;
        int total = ordered.size();
        for (ComponentEntry entry : ordered.values()) {
            ComponentDescription d = existing.forComponent(entry.node.id());
            sb.append("    \"").append(esc(entry.node.id())).append("\": {\n");
            sb.append("      \"name\": \"").append(esc(entry.node.name())).append("\",\n");
            sb.append("      \"hexagon\": \"").append(esc(entry.hexagon)).append("\",\n");
            sb.append("      \"kind\": \"").append(esc(entry.kind)).append("\",\n");
            sb.append("      \"role\": \"").append(esc(d.role())).append("\",\n");
            sb.append("      \"description\": \"").append(esc(d.description())).append("\",\n");
            sb.append("      \"offers\": \"").append(esc(d.offers())).append("\",\n");
            sb.append("      \"requests\": \"").append(esc(d.requests())).append("\"\n");
            sb.append("    }").append(++idx < total ? "," : "").append("\n");
        }
        sb.append("  }\n");
        sb.append("}\n");

        try {
            Path parent = file.toAbsolutePath().normalize().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
            return file.toAbsolutePath().normalize().toString();
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to write descriptions template " + file, ex);
        }
    }

    private static void collect(Map<String, ComponentEntry> out, String hex, String defaultKind, List<DiagramNode> nodes) {
        for (DiagramNode n : nodes) {
            String kind = n.cssClass().contains("acl") ? "ACL Adapter"
                    : n.cssClass().contains("dim") ? "Placeholder"
                    : defaultKind;
            out.put(n.id(), new ComponentEntry(hex, kind, n));
        }
    }

    private static Path resolvePath(String projectPath, String customDescriptionsPath) {
        if (customDescriptionsPath != null && !customDescriptionsPath.isBlank()) {
            return Path.of(customDescriptionsPath).toAbsolutePath().normalize();
        }
        return Path.of(projectPath).toAbsolutePath().normalize().resolve(DEFAULT_FILE_NAME);
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
    }

    private record ComponentEntry(String hexagon, String kind, DiagramNode node) {
    }

    static ProjectDescriptions parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return ProjectDescriptions.EMPTY;
        }
        Object root = new MiniJsonParser(raw).parseValue();
        if (!(root instanceof Map<?, ?> rootMap)) {
            return ProjectDescriptions.EMPTY;
        }
        Map<String, ComponentDescription> hexagons = readDescriptionMap(rootMap.get("hexagons"));
        Map<String, ComponentDescription> components = readDescriptionMap(rootMap.get("components"));
        return new ProjectDescriptions(hexagons, components);
    }

    private static Map<String, ComponentDescription> readDescriptionMap(Object section) {
        if (!(section instanceof Map<?, ?> map)) {
            return Map.of();
        }
        Map<String, ComponentDescription> out = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String key = String.valueOf(entry.getKey());
            if (entry.getValue() instanceof Map<?, ?> item) {
                out.put(key, new ComponentDescription(
                        str(item.get("role")),
                        str(item.get("description")),
                        str(item.get("offers")),
                        str(item.get("requests"))
                ));
            }
        }
        return out;
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    /** Minimal recursive-descent JSON parser for string/object/array/boolean/null values. */
    private static final class MiniJsonParser {
        private final String s;
        private int pos;

        MiniJsonParser(String s) {
            this.s = s;
        }

        Object parseValue() {
            skipWs();
            if (pos >= s.length()) return null;
            char c = s.charAt(pos);
            if (c == '{') return parseObject();
            if (c == '[') return parseArray();
            if (c == '"') return parseString();
            if (c == 't' && s.startsWith("true", pos)) { pos += 4; return Boolean.TRUE; }
            if (c == 'f' && s.startsWith("false", pos)) { pos += 5; return Boolean.FALSE; }
            if (c == 'n' && s.startsWith("null", pos)) { pos += 4; return null; }
            int start = pos;
            while (pos < s.length() && ",}] \t\r\n".indexOf(s.charAt(pos)) < 0) pos++;
            return s.substring(start, pos);
        }

        private Map<String, Object> parseObject() {
            Map<String, Object> map = new LinkedHashMap<>();
            pos++; // '{'
            skipWs();
            if (pos < s.length() && s.charAt(pos) == '}') { pos++; return map; }
            while (pos < s.length()) {
                skipWs();
                String key = parseString();
                skipWs();
                if (pos < s.length() && s.charAt(pos) == ':') pos++;
                Object val = parseValue();
                map.put(key, val);
                skipWs();
                if (pos < s.length() && s.charAt(pos) == ',') { pos++; continue; }
                if (pos < s.length() && s.charAt(pos) == '}') { pos++; break; }
                break;
            }
            return map;
        }

        private java.util.List<Object> parseArray() {
            java.util.List<Object> list = new java.util.ArrayList<>();
            pos++; // '['
            skipWs();
            if (pos < s.length() && s.charAt(pos) == ']') { pos++; return list; }
            while (pos < s.length()) {
                list.add(parseValue());
                skipWs();
                if (pos < s.length() && s.charAt(pos) == ',') { pos++; continue; }
                if (pos < s.length() && s.charAt(pos) == ']') { pos++; break; }
                break;
            }
            return list;
        }

        private String parseString() {
            if (pos >= s.length() || s.charAt(pos) != '"') return "";
            pos++;
            StringBuilder sb = new StringBuilder();
            while (pos < s.length()) {
                char c = s.charAt(pos++);
                if (c == '"') return sb.toString();
                if (c == '\\' && pos < s.length()) {
                    char esc = s.charAt(pos++);
                    switch (esc) {
                        case '"', '\\', '/' -> sb.append(esc);
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'u' -> {
                            if (pos + 4 <= s.length()) {
                                sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
                                pos += 4;
                            }
                        }
                        default -> sb.append(esc);
                    }
                } else {
                    sb.append(c);
                }
            }
            return sb.toString();
        }

        private void skipWs() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++;
        }
    }
}
