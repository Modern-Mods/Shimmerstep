package modernmods.Shimmerstep.core;

/**
 * Loader-agnostic trail tuning values.
 *
 * <p>The common module intentionally has no Minecraft imports so the same logic can be compiled
 * into Forge 1.20.1 (Java 17), NeoForge 1.21.1 (Java 21), and NeoForge 26.1.2 (Java 25).</p>
 */
public record TrailConfig(
        double sampleDistance,
        double teleportBreakDistance,
        int maxPointsPerDimension,
        long maxAgeTicks
) {
    public static final TrailConfig DEFAULT = new TrailConfig(
            2.25D,
            48.0D,
            1_200,
            20L * 60L * 12L
    );

    public TrailConfig {
        if (sampleDistance <= 0.0D) {
            throw new IllegalArgumentException("sampleDistance must be > 0");
        }
        if (teleportBreakDistance <= sampleDistance) {
            throw new IllegalArgumentException("teleportBreakDistance must be greater than sampleDistance");
        }
        if (maxPointsPerDimension < 2) {
            throw new IllegalArgumentException("maxPointsPerDimension must be >= 2");
        }
        if (maxAgeTicks <= 0L) {
            throw new IllegalArgumentException("maxAgeTicks must be > 0");
        }
    }
}
