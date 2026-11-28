package modules.diagram.domain;

import java.util.Map;

/** Collection of developer-authored descriptions keyed by hexagon name and component ID. */
public record ProjectDescriptions(
        Map<String, ComponentDescription> hexagons,
        Map<String, ComponentDescription> components
) {
    public static final ProjectDescriptions EMPTY = new ProjectDescriptions(Map.of(), Map.of());

    public ProjectDescriptions {
        hexagons = hexagons == null ? Map.of() : Map.copyOf(hexagons);
        components = components == null ? Map.of() : Map.copyOf(components);
    }

    public ComponentDescription forHexagon(String hexagonName) {
        return hexagons.getOrDefault(hexagonName, ComponentDescription.EMPTY);
    }

    public ComponentDescription forComponent(String componentId) {
        return components.getOrDefault(componentId, ComponentDescription.EMPTY);
    }
}
