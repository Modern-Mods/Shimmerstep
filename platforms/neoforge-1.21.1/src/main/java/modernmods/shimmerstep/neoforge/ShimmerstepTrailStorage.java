package modernmods.Shimmerstep.neoforge;

import modernmods.Shimmerstep.core.TrailHistory;
import modernmods.Shimmerstep.core.TrailPoint;
import modernmods.Shimmerstep.core.TrailSnapshot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.world.level.storage.LevelResource;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/** Best-effort client-local storage for one world/server identity. */
final class ShimmerstepTrailStorage {
    private static final int MAGIC = 0x53544C31;
    private static final int VERSION = 1;
    private static final int MAX_DIMENSIONS = 64;
    private static final int MAX_POINTS_IN_FILE = 100_000;

    private ShimmerstepTrailStorage() {
    }

    static String worldKey(Minecraft minecraft) {
        try {
            if (minecraft.hasSingleplayerServer() && minecraft.getSingleplayerServer() != null) {
                Path worldPath = minecraft.getSingleplayerServer()
                        .getWorldPath(LevelResource.ROOT)
                        .toAbsolutePath()
                        .normalize();
                return "singleplayer:" + worldPath;
            }
        } catch (RuntimeException ignored) {
            // World startup can briefly expose an incomplete integrated-server state.
        }

        ServerData server = minecraft.getCurrentServer();
        if (server != null && server.ip != null && !server.ip.isBlank()) {
            return "multiplayer:" + server.ip + ":" + minecraft.getUser().getName();
        }

        try {
            if (minecraft.getConnection() != null) {
                return "connection:" + minecraft.getConnection().getConnection().getRemoteAddress();
            }
        } catch (RuntimeException ignored) {
            // Fall through to a session-scoped key if the connection is closing.
        }
        return "session:" + minecraft.getUser().getName();
    }

    static void load(Path gameDirectory, String worldKey, TrailHistory history, long nowTick) {
        Path path = path(gameDirectory, worldKey);
        if (!Files.isRegularFile(path)) {
            return;
        }

        List<TrailSnapshot> loaded = new ArrayList<>();
        try (DataInputStream input = new DataInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            if (input.readInt() != MAGIC || input.readInt() != VERSION) {
                return;
            }

            int dimensionCount = input.readInt();
            if (dimensionCount < 0 || dimensionCount > MAX_DIMENSIONS) {
                return;
            }

            int totalPoints = 0;
            for (int dimensionIndex = 0; dimensionIndex < dimensionCount; dimensionIndex++) {
                String dimensionId = input.readUTF();
                if (dimensionId.isBlank() || dimensionId.length() > 256) {
                    return;
                }
                int pointCount = input.readInt();
                if (pointCount < 0 || pointCount > history.config().maxPointsPerDimension()
                        || pointCount > MAX_POINTS_IN_FILE - totalPoints) {
                    return;
                }

                List<TrailPoint> points = new ArrayList<>(pointCount);
                for (int pointIndex = 0; pointIndex < pointCount; pointIndex++) {
                    double x = input.readDouble();
                    double y = input.readDouble();
                    double z = input.readDouble();
                    long age = input.readLong();
                    long segmentId = input.readLong();
                    if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                            || age < 0L || age >= history.config().maxAgeTicks() || segmentId <= 0L) {
                        continue;
                    }
                    points.add(new TrailPoint(x, y, z, nowTick - age, segmentId));
                }
                totalPoints += pointCount;
                loaded.add(new TrailSnapshot(dimensionId, points));
            }
        } catch (IOException | RuntimeException ignored) {
            return;
        }

        for (TrailSnapshot snapshot : loaded) {
            history.restore(snapshot, nowTick);
        }
    }

    static void save(Path gameDirectory, String worldKey, TrailHistory history, long nowTick) {
        List<TrailSnapshot> snapshots = history.snapshots(nowTick);
        Path directory = gameDirectory.resolve("config").resolve("shimmerstep");
        Path target = path(gameDirectory, worldKey);
        Path temporary = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            Files.createDirectories(directory);
            try (DataOutputStream output = new DataOutputStream(
                    new BufferedOutputStream(Files.newOutputStream(temporary)))) {
                output.writeInt(MAGIC);
                output.writeInt(VERSION);
                int dimensionCount = Math.min(snapshots.size(), MAX_DIMENSIONS);
                output.writeInt(dimensionCount);
                int totalPoints = 0;
                for (int dimensionIndex = 0; dimensionIndex < dimensionCount; dimensionIndex++) {
                    TrailSnapshot snapshot = snapshots.get(dimensionIndex);
                    output.writeUTF(snapshot.dimensionId());
                    int remaining = MAX_POINTS_IN_FILE - totalPoints;
                    int pointCount = Math.min(snapshot.points().size(), remaining);
                    output.writeInt(pointCount);
                    for (int pointIndex = 0; pointIndex < pointCount; pointIndex++) {
                        TrailPoint point = snapshot.points().get(pointIndex);
                        output.writeDouble(point.x());
                        output.writeDouble(point.y());
                        output.writeDouble(point.z());
                        output.writeLong(Math.max(0L, nowTick - point.recordedTick()));
                        output.writeLong(point.segmentId());
                    }
                    totalPoints += pointCount;
                }
            }
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException ignored) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException ignoredCleanup) {
                // Keep the last complete save if cleanup itself is unavailable.
            }
        }
    }

    private static Path path(Path gameDirectory, String worldKey) {
        return gameDirectory.resolve("config").resolve("shimmerstep")
                .resolve(hash(worldKey) + ".trail");
    }

    private static String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            return Integer.toHexString(value.hashCode());
        }
    }
}
