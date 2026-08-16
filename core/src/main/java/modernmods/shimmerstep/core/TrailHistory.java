package modernmods.Shimmerstep.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Stores recent movement as sparse, dimension-specific breadcrumb points.
 *
 * <p>This class does not know about Minecraft levels, particles, networking, key mappings, or
 * persistence. Loader adapters translate game state into calls here and render the returned
 * snapshots however that Minecraft version expects.</p>
 */
public final class TrailHistory {
    private final TrailConfig config;
    private final Map<String, Deque<TrailPoint>> trails = new HashMap<>();
    private long nextSegmentId = 1L;

    public TrailHistory(TrailConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    public TrailConfig config() {
        return config;
    }

    /**
     * Attempts to record a player position.
     *
     * @return true when a new breadcrumb point was added, false when movement was below the
     * sampling threshold.
     */
    public boolean record(String dimensionId, double x, double y, double z, long gameTick) {
        Objects.requireNonNull(dimensionId, "dimensionId");
        Deque<TrailPoint> trail = trails.computeIfAbsent(dimensionId, ignored -> new ArrayDeque<>());
        TrailPoint previous = trail.peekLast();

        if (previous == null) {
            trail.addLast(new TrailPoint(x, y, z, gameTick, nextSegmentId++));
            return true;
        }

        double distanceSquared = previous.distanceSquaredTo(x, y, z);
        double sampleDistanceSquared = config.sampleDistance() * config.sampleDistance();
        if (distanceSquared < sampleDistanceSquared) {
            prune(trail, gameTick);
            return false;
        }

        long segment = previous.segmentId();
        double teleportDistanceSquared = config.teleportBreakDistance() * config.teleportBreakDistance();
        if (distanceSquared >= teleportDistanceSquared) {
            segment = nextSegmentId++;
        }

        trail.addLast(new TrailPoint(x, y, z, gameTick, segment));
        prune(trail, gameTick);
        return true;
    }

    public TrailSnapshot snapshot(String dimensionId, long gameTick) {
        Objects.requireNonNull(dimensionId, "dimensionId");
        Deque<TrailPoint> trail = trails.get(dimensionId);
        if (trail == null) {
            return TrailSnapshot.empty(dimensionId);
        }

        prune(trail, gameTick);
        return new TrailSnapshot(dimensionId, new ArrayList<>(trail));
    }

    public void clearDimension(String dimensionId) {
        trails.remove(dimensionId);
    }

    public void clearAll() {
        trails.clear();
    }

    private void prune(Deque<TrailPoint> trail, long gameTick) {
        long oldestAllowedTick = gameTick - config.maxAgeTicks();
        while (!trail.isEmpty() && trail.peekFirst().recordedTick() < oldestAllowedTick) {
            trail.removeFirst();
        }
        while (trail.size() > config.maxPointsPerDimension()) {
            trail.removeFirst();
        }
    }
}
