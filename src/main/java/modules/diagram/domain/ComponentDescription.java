package modules.diagram.domain;

/** Developer-authored description fields for a hexagon, port, adapter, or core component. */
public record ComponentDescription(
        String role,
        String description,
        String offers,
        String requests
) {
    public static final ComponentDescription EMPTY = new ComponentDescription("", "", "", "");

    public ComponentDescription {
        role = role == null ? "" : role.trim();
        description = description == null ? "" : description.trim();
        offers = offers == null ? "" : offers.trim();
        requests = requests == null ? "" : requests.trim();
    }

    public boolean isEmpty() {
        return role.isEmpty() && description.isEmpty() && offers.isEmpty() && requests.isEmpty();
    }
}
