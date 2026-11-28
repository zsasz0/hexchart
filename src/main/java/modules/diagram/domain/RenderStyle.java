package modules.diagram.domain;

public enum RenderStyle {
    CLASSIC,
    MODERN;

    public static RenderStyle parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return MODERN;
        }
        return switch (raw.trim().toLowerCase()) {
            case "old", "classic" -> CLASSIC;
            case "new", "modern" -> MODERN;
            default -> throw new IllegalArgumentException(
                    "Unknown style '" + raw + "'. Use 'old' (classic) or 'new' (modern).");
        };
    }
}
