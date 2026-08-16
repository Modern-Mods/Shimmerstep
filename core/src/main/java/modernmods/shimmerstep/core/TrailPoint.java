package modernmods.Shimmerstep.core;

/** A sampled point in a player's recent route. */
public record TrailPoint(
        double x,
        double y,
        double z,
        long recordedTick,
        long segmentId
) {
    public double distanceSquaredTo(double otherX, double otherY, double otherZ) {
        double dx = x - otherX;
        double dy = y - otherY;
        double dz = z - otherZ;
        return dx * dx + dy * dy + dz * dz;
    }

    /** Returns 1 for a fresh breadcrumb and trends toward 0 as it reaches max age. */
    public double ageAlpha(long nowTick, long maxAgeTicks) {
        long age = Math.max(0L, nowTick - recordedTick);
        if (age >= maxAgeTicks) {
            return 0.0D;
        }
        return 1.0D - ((double) age / (double) maxAgeTicks);
    }
}
