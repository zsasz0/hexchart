package modules.diagram.domain;

public record DiagramNode(
        String id,
        String name,
        String cssClass,
        String subtitle,
        java.util.List<String> methods
) {
    public DiagramNode {
        methods = java.util.List.copyOf(methods);
    }
}
