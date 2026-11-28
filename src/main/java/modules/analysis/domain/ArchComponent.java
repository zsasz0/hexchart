package modules.analysis.domain;

import java.util.List;

public record ArchComponent(
        String id,
        String name,
        String hexagon,
        ComponentRole role,
        String subtitle,
        List<String> methods
) {
    public ArchComponent {
        methods = List.copyOf(methods);
    }
}
