package modernmods.Shimmerstep.core;

import java.util.ArrayList;
import java.util.List;

/** Utility methods for creating smooth visual samples between sparse recorded points. */
public final class TrailInterpolator {
    private TrailInterpolator() {}

    public static List<RenderPoint> interpolate(TrailSnapshot snapshot, double spacing, long nowTick, long maxAgeTicks) {
        if (spacing <= 0.0D) {
            throw new IllegalArgumentException("spacing must be > 0");
        }

        List<TrailPoint> points = snapshot.points();
        List<RenderPoint> result = new ArrayList<>();
        if (points.isEmpty()) {
            return result;
        }

        for (int i = 0; i < points.size(); i++) {
            TrailPoint current = points.get(i);
            double alpha = current.ageAlpha(nowTick, maxAgeTicks);
            if (alpha <= 0.0D) {
                continue;
            }

            result.add(new RenderPoint(current.x(), current.y(), current.z(), alpha, 0.0D, 0.0D, 0.0D));

            if (i + 1 >= points.size()) {
                continue;
            }

            TrailPoint next = points.get(i + 1);
            if (current.segmentId() != next.segmentId()) {
                continue;
            }

            double dx = next.x() - current.x();
            double dy = next.y() - current.y();
            double dz = next.z() - current.z();
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance <= spacing) {
                continue;
            }

            int steps = (int) Math.floor(distance / spacing);
            double invDistance = distance == 0.0D ? 0.0D : 1.0D / distance;
            double dirX = dx * invDistance;
            double dirY = dy * invDistance;
            double dirZ = dz * invDistance;

            for (int step = 1; step < steps; step++) {
                double t = (step * spacing) / distance;
                double x = current.x() + dx * t;
                double y = current.y() + dy * t;
                double z = current.z() + dz * t;
                double pointAlpha = current.ageAlpha(nowTick, maxAgeTicks) * (1.0D - t)
                        + next.ageAlpha(nowTick, maxAgeTicks) * t;
                result.add(new RenderPoint(x, y, z, pointAlpha, dirX, dirY, dirZ));
            }
        }

        return result;
    }

    /** Direction values point from older breadcrumbs toward newer breadcrumbs. */
    public record RenderPoint(
            double x,
            double y,
            double z,
            double alpha,
            double directionX,
            double directionY,
            double directionZ
    ) {}
}
