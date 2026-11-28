package modules.analysis.application;

import modules.analysis.domain.ComponentRole;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses a single Java source file into structural metadata for hexagonal analysis. */
public final class JavaSourceParser {

    private static final Pattern PACKAGE_RE = Pattern.compile("(?:^|\\s)package\\s+([\\w.]+)\\s*;");
    private static final Pattern IMPORT_RE = Pattern.compile("(?:^|[;\\s])import\\s+(?:static\\s+)?([\\w.*]+)\\s*;");
    private static final Pattern TYPE_DECL_RE = Pattern.compile(
            "(?:public\\s+|final\\s+|abstract\\s+|sealed\\s+|non-sealed\\s+)*"
                    + "(class|interface|record|enum)\\s+(\\w+)"
                    + "(?:<[^>]+>)?"
                    + "(?:\\s*\\([^)]*\\))?"
                    + "(?:\\s+extends\\s+([\\w.<>,\\s]+?))?"
                    + "(?:\\s+implements\\s+([\\w.<>,\\s]+?))?"
                    + "(?:\\s+permits\\s+[\\w.<>,\\s]+?)?\\s*\\{",
            Pattern.DOTALL
    );
    private static final Pattern REQ_MAPPING_RE = Pattern.compile(
            "@RequestMapping\\s*\\(\\s*(?:value\\s*=\\s*)?[\"']([^\"']+)[\"']"
    );
    private static final Pattern HTTP_METHOD_RE = Pattern.compile(
            "@(Get|Post|Put|Delete|Patch)Mapping(?:\\s*\\(\\s*(?:(?:value|path)\\s*=\\s*)?[\"']([^\"']*)[\"']\\s*\\))?"
    );
    private static final Pattern URI_CALL_RE = Pattern.compile("\\.uri\\s*\\(\\s*[\"']([^\"']+)[\"']");
    private static final Pattern INTERFACE_METHOD_RE = Pattern.compile(
            "(?:^|\\n)\\s*(?:public\\s+)?(?:default\\s+)?[\\w<>?\\[\\],\\s]+\\s+(\\w+)\\s*\\(([^)]*)\\)\\s*;"
    );

    public ParsedType parse(String moduleName, String rawContent) {
        String clean = stripComments(rawContent);
        Matcher pm = PACKAGE_RE.matcher(clean);
        if (!pm.find()) {
            return null;
        }
        String pkg = pm.group(1);
        List<String> imports = new ArrayList<>();
        Matcher im = IMPORT_RE.matcher(clean);
        while (im.find()) {
            imports.add(im.group(1));
        }

        Matcher tm = TYPE_DECL_RE.matcher(clean);
        if (!tm.find()) {
            return null;
        }
        String kind = tm.group(1);
        String name = tm.group(2);
        List<String> implementsList = splitTypeList(tm.group(4));
        String hexagon = detectHexagon(pkg, moduleName);
        boolean isMain = isMainPackage(pkg);
        ComponentRole role = classifyRole(pkg);

        boolean isRestController = clean.contains("@RestController");
        boolean isAdvice = clean.contains("@RestControllerAdvice") || clean.contains("@ControllerAdvice");
        boolean isRepository = clean.contains("extends JpaRepository")
                || clean.contains("extends CrudRepository")
                || pkg.toLowerCase().contains(".repository");
        boolean isEntity = clean.contains("@Entity") || pkg.toLowerCase().contains(".entity");
        boolean isDto = pkg.toLowerCase().contains(".dto");
        boolean isMapper = name.endsWith("Mapper") || pkg.toLowerCase().contains(".mapper");

        List<String> methods = (role == ComponentRole.INBOUND_PORT || role == ComponentRole.OUTBOUND_PORT)
                ? extractInterfaceMethods(clean, kind)
                : List.of();
        List<String> endpoints = isRestController ? extractEndpoints(clean) : List.of();
        List<String> uriCalls = extractMatches(URI_CALL_RE, clean);

        return new ParsedType(
                moduleName,
                hexagon,
                pkg,
                imports,
                kind,
                name,
                implementsList,
                role,
                isMain,
                isRestController,
                isAdvice,
                isRepository,
                isEntity,
                isDto,
                isMapper,
                methods,
                endpoints,
                uriCalls,
                clean
        );
    }

    public static String detectHexagon(String pkg, String moduleName) {
        String[] parts = pkg.split("\\.");
        for (int i = 0; i < parts.length - 1; i++) {
            if ("modules".equals(parts[i])) {
                return parts[i + 1];
            }
        }
        if (moduleName != null && !moduleName.isBlank()) {
            return moduleName;
        }
        return parts.length >= 2 ? parts[parts.length - 2] : "app";
    }

    private static boolean isMainPackage(String pkg) {
        String p = pkg.toLowerCase();
        return "main".equals(p) || p.endsWith(".main");
    }

    private static ComponentRole classifyRole(String pkg) {
        String p = pkg.toLowerCase();
        if (p.contains(".in_ports") || p.contains(".port.inbound") || p.contains(".ports.inbound")) {
            return ComponentRole.INBOUND_PORT;
        }
        if (p.contains(".out_ports") || p.contains(".port.outbound") || p.contains(".ports.outbound")) {
            return ComponentRole.OUTBOUND_PORT;
        }
        if (p.contains(".adapters.inbound") || p.contains(".adapter.inbound")) {
            return ComponentRole.DRIVING_ADAPTER;
        }
        if (p.contains(".adapters.") || p.contains(".adapter.")) {
            return ComponentRole.DRIVEN_ADAPTER;
        }
        return ComponentRole.CORE;
    }

    private static String stripComments(String src) {
        String noBlock = src.replaceAll("(?s)/\\*.*?\\*/", " ");
        return noBlock.replaceAll("//[^\\n]*", " ");
    }

    private static List<String> splitTypeList(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        String cleaned = raw.replaceAll("<[^<>]*>", "").replaceAll("<[^<>]*>", "");
        List<String> out = new ArrayList<>();
        for (String item : cleaned.split(",")) {
            String trimmed = item.trim();
            if (!trimmed.isEmpty()) {
                int dot = trimmed.lastIndexOf('.');
                out.add(dot >= 0 ? trimmed.substring(dot + 1) : trimmed);
            }
        }
        return out;
    }

    private static List<String> extractInterfaceMethods(String clean, String kind) {
        if (!"interface".equals(kind)) {
            return List.of();
        }
        List<String> methods = new ArrayList<>();
        Matcher m = INTERFACE_METHOD_RE.matcher(clean);
        while (m.find() && methods.size() < 5) {
            String mname = m.group(1);
            if ("equals".equals(mname) || "hashCode".equals(mname) || "toString".equals(mname)) {
                continue;
            }
            methods.add(mname + "(" + formatParams(m.group(2)) + ")");
        }
        return methods;
    }

    private static String formatParams(String params) {
        if (params == null || params.isBlank()) {
            return "";
        }
        List<String> names = new ArrayList<>();
        for (String p : params.split(",")) {
            String[] tokens = p.trim().split("\\s+");
            if (tokens.length > 0 && !tokens[tokens.length - 1].isEmpty()) {
                names.add(tokens[tokens.length - 1]);
            }
        }
        return String.join(", ", names);
    }

    private static List<String> extractEndpoints(String clean) {
        String base = "";
        Matcher bm = REQ_MAPPING_RE.matcher(clean);
        if (bm.find()) {
            base = bm.group(1).replaceAll("/+$", "");
        }
        List<String> endpoints = new ArrayList<>();
        Matcher m = HTTP_METHOD_RE.matcher(clean);
        while (m.find()) {
            String verb = m.group(1).toUpperCase();
            String sub = m.group(2) == null ? "" : m.group(2).trim();
            if (!sub.isEmpty() && !sub.startsWith("/")) {
                sub = "/" + sub;
            }
            String full = (base + sub).isEmpty() ? "/" : (base + sub);
            endpoints.add(verb + " " + full);
        }
        return endpoints;
    }

    private static List<String> extractMatches(Pattern pattern, String text) {
        List<String> out = new ArrayList<>();
        Matcher m = pattern.matcher(text);
        while (m.find()) {
            out.add(m.group(1));
        }
        return out;
    }

    public record ParsedType(
            String moduleName,
            String hexagon,
            String pkg,
            List<String> imports,
            String kind,
            String name,
            List<String> implementsList,
            ComponentRole role,
            boolean isMain,
            boolean isRestController,
            boolean isAdvice,
            boolean isRepository,
            boolean isEntity,
            boolean isDto,
            boolean isMapper,
            List<String> methods,
            List<String> endpoints,
            List<String> uriCalls,
            String cleanText
    ) {
    }
}
