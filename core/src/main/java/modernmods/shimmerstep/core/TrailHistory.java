package modernmods.Shimmerstep.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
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
    private TrailConfig config;
    private final Map<String, Deque<TrailPoint>> trails = new HashMap<>();
    private long nextSegmentId = 1L;

    public TrailHistory(TrailConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    public TrailConfig config() {
        return config;
    }

    /** Applies live client settings while retaining the already sampled route. */
    public void reconfigure(TrailConfig config, long gameTick) {
        this.config = Objects.requireNonNull(config, "config");
        for (Deque<TrailPoint> trail : trails.values()) {
            prune(trail, gameTick);
        }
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

    /** Returns all non-empty dimension histories after pruning them at the supplied tick. */
    public List<TrailSnapshot> snapshots(long gameTick) {
        List<TrailSnapshot> snapshots = new ArrayList<>(trails.size());
        for (String dimensionId : new ArrayList<>(trails.keySet())) {
            TrailSnapshot snapshot = snapshot(dimensionId, gameTick);
            if (!snapshot.points().isEmpty()) {
                snapshots.add(snapshot);
            } else {
                trails.remove(dimensionId);
            }
        }
        return List.copyOf(snapshots);
    }

    /** Restores one persisted dimension without exposing a loader or storage format to the core. */
    public void restore(TrailSnapshot snapshot, long gameTick) {
        Objects.requireNonNull(snapshot, "snapshot");
        Deque<TrailPoint> trail = new ArrayDeque<>();
        for (TrailPoint point : snapshot.points()) {
            if (!Double.isFinite(point.x()) || !Double.isFinite(point.y()) || !Double.isFinite(point.z())
                    || point.segmentId() <= 0L) {
                continue;
            }
            long age = Math.max(0L, gameTick - point.recordedTick());
            if (age >= config.maxAgeTicks()) {
                continue;
            }
            trail.addLast(point);
            if (point.segmentId() < Long.MAX_VALUE) {
                nextSegmentId = Math.max(nextSegmentId, point.segmentId() + 1L);
            }
        }
        prune(trail, gameTick);
        if (trail.isEmpty()) {
            trails.remove(snapshot.dimensionId());
        } else {
            trails.put(snapshot.dimensionId(), trail);
        }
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
