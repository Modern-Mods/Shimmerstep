package modernmods.Shimmerstep.core;

import java.util.List;

/** Immutable render-friendly view of one dimension's trail. */
public record TrailSnapshot(String dimensionId, List<TrailPoint> points) {
    public TrailSnapshot {
        points = List.copyOf(points);
    }

    public static TrailSnapshot empty(String dimensionId) {
        return new TrailSnapshot(dimensionId, List.of());
    }
}
