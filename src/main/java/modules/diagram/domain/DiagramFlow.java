package modules.diagram.domain;

import java.util.List;

public record DiagramFlow(List<Step> steps) {
    public DiagramFlow {
        steps = List.copyOf(steps);
    }

    public record Step(String label, String cssClass) {
    }
}
