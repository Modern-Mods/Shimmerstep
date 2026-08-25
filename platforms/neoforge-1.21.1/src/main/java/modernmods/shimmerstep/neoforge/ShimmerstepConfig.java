package modernmods.Shimmerstep.neoforge;

import modernmods.Shimmerstep.core.TrailConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Native NeoForge client settings; no client-only classes are loaded from the common entrypoint. */
public final class ShimmerstepConfig {
    public enum ColorPreset {
        AMBER(255, 194, 72),
        AZURE(96, 204, 255),
        VIOLET(202, 132, 255),
        MINT(108, 255, 193);

        private final int red;
        private final int green;
        private final int blue;

        ColorPreset(int red, int green, int blue) {
            this.red = red;
            this.green = green;
            this.blue = blue;
        }

        public int red() {
            return red;
        }

        public int green() {
            return green;
        }

        public int blue() {
            return blue;
        }

        public RgbColor orbColor() {
            return new RgbColor(red, green, blue);
        }

        public RgbColor shimmerColor() {
            return new RgbColor(scale(red, 0.72D), scale(green, 0.72D), scale(blue, 0.72D));
        }

        private static int scale(int value, double multiplier) {
            return Math.max(0, Math.min(255, (int) Math.round(value * multiplier)));
        }
    }

    public enum SizePreset {
        TINY(0.72D),
        SMALL(0.88D),
        STANDARD(1.0D),
        LARGE(1.24D);

        private final double scale;

        SizePreset(double scale) {
            this.scale = scale;
        }

        public double scale() {
            return scale;
        }
    }

    public enum PerformanceMode {
        QUALITY(24, 6),
        BALANCED(12, 4),
        LOW(6, 2);

        private final int maxOrbs;
        private final int coronaParticles;

        PerformanceMode(int maxOrbs, int coronaParticles) {
            this.maxOrbs = maxOrbs;
            this.coronaParticles = coronaParticles;
        }

        public int maxOrbs() {
            return maxOrbs;
        }

        public int coronaParticles() {
            return coronaParticles;
        }
    }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.DoubleValue SAMPLE_DISTANCE;
    public static final ModConfigSpec.IntValue TRAIL_AGE_MINUTES;
    public static final ModConfigSpec.IntValue TRAIL_LENGTH;
    public static final ModConfigSpec.DoubleValue TELEPORT_BREAK_DISTANCE;
    public static final ModConfigSpec.BooleanValue PERSIST_TRAIL;
    public static final ModConfigSpec.DoubleValue RENDER_DISTANCE;
    public static final ModConfigSpec.DoubleValue PARTICLE_DENSITY;
    public static final ModConfigSpec.DoubleValue OPACITY;
    public static final ModConfigSpec.DoubleValue BRIGHTNESS;
    public static final ModConfigSpec.DoubleValue DIRECTIONAL_DRIFT;
    public static final ModConfigSpec.EnumValue<ColorPreset> COLOR_PRESET;
    public static final ModConfigSpec.EnumValue<SizePreset> SIZE_PRESET;
    public static final ModConfigSpec.EnumValue<PerformanceMode> PERFORMANCE_MODE;
    public static final ModConfigSpec.BooleanValue CUSTOM_COLORS;
    public static final ModConfigSpec.IntValue ORB_COLOR_RED;
    public static final ModConfigSpec.IntValue ORB_COLOR_GREEN;
    public static final ModConfigSpec.IntValue ORB_COLOR_BLUE;
    public static final ModConfigSpec.IntValue SHIMMER_COLOR_RED;
    public static final ModConfigSpec.IntValue SHIMMER_COLOR_GREEN;
    public static final ModConfigSpec.IntValue SHIMMER_COLOR_BLUE;
    public static final ModConfigSpec.BooleanValue REDUCED_MOTION;
    public static final ModConfigSpec.BooleanValue HIGH_CONTRAST;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.translation("shimmerstep.configuration.trail").push("trail");
        ENABLED = builder.translation("shimmerstep.configuration.trail.enabled")
                .comment("Enable local route sampling and rendering.")
                .define("enabled", true);
        SAMPLE_DISTANCE = builder.translation("shimmerstep.configuration.trail.sample_distance")
                .comment("Minimum movement in blocks before another breadcrumb is recorded.")
                .defineInRange("sampleDistance", 2.25D, 0.25D, 32.0D);
        TRAIL_AGE_MINUTES = builder.translation("shimmerstep.configuration.trail.age_minutes")
                .comment("Minutes before a breadcrumb fades completely and is removed.")
                .defineInRange("trailAgeMinutes", 12, 1, 1440);
        TRAIL_LENGTH = builder.translation("shimmerstep.configuration.trail.length")
                .comment("Maximum stored breadcrumbs per dimension.")
                .defineInRange("trailLength", 1200, 2, 10000);
        TELEPORT_BREAK_DISTANCE = builder.translation("shimmerstep.configuration.trail.teleport_break_distance")
                .comment("Movement at or above this distance starts a new visual trail segment.")
                .defineInRange("teleportBreakDistance", 48.0D, 1.0D, 512.0D);
        PERSIST_TRAIL = builder.translation("shimmerstep.configuration.trail.persist")
                .comment("Keep recent client-only breadcrumbs in a local per-world file between sessions.")
                .define("persistTrail", true);
        builder.pop();

        builder.translation("shimmerstep.configuration.rendering").push("rendering");
        RENDER_DISTANCE = builder.translation("shimmerstep.configuration.rendering.render_distance")
                .comment("Maximum distance in blocks at which motes are rendered.")
                .defineInRange("renderDistance", 24.0D, 4.0D, 64.0D);
        PARTICLE_DENSITY = builder.translation("shimmerstep.configuration.rendering.particle_density")
                .comment("Fraction of the selected performance mode's visible mote budget to use.")
                .defineInRange("particleDensity", 0.75D, 0.05D, 1.0D);
        OPACITY = builder.translation("shimmerstep.configuration.rendering.opacity")
                .comment("Overall trail opacity.")
                .defineInRange("opacity", 0.78D, 0.0D, 1.0D);
        BRIGHTNESS = builder.translation("shimmerstep.configuration.rendering.brightness")
                .comment("Trail color brightness multiplier.")
                .defineInRange("brightness", 1.0D, 0.25D, 2.0D);
        DIRECTIONAL_DRIFT = builder.translation("shimmerstep.configuration.rendering.directional_drift")
                .comment("Maximum gentle movement along the route direction in blocks.")
                .defineInRange("directionalDrift", 0.10D, 0.0D, 0.5D);
        COLOR_PRESET = builder.translation("shimmerstep.configuration.rendering.color_preset")
                .comment("Color palette used by the magical motes.")
                .defineEnum("colorPreset", ColorPreset.AMBER);
        SIZE_PRESET = builder.translation("shimmerstep.configuration.rendering.size_preset")
                .comment("Base mote size preset.")
                .defineEnum("sizePreset", SizePreset.STANDARD);
        PERFORMANCE_MODE = builder.translation("shimmerstep.configuration.rendering.performance_mode")
                .comment("Caps visible motes and corona particles for the selected hardware budget.")
                .defineEnum("performanceMode", PerformanceMode.BALANCED);
        CUSTOM_COLORS = builder.translation("shimmerstep.configuration.rendering.custom_colors")
                .comment("Use the RGB colors below instead of the selected color preset.")
                .define("customColors", false);
        ORB_COLOR_RED = builder.translation("shimmerstep.configuration.rendering.orb_color_red")
                .comment("Custom orb red channel.")
                .defineInRange("orbColorRed", 255, 0, 255);
        ORB_COLOR_GREEN = builder.translation("shimmerstep.configuration.rendering.orb_color_green")
                .comment("Custom orb green channel.")
                .defineInRange("orbColorGreen", 194, 0, 255);
        ORB_COLOR_BLUE = builder.translation("shimmerstep.configuration.rendering.orb_color_blue")
                .comment("Custom orb blue channel.")
                .defineInRange("orbColorBlue", 72, 0, 255);
        SHIMMER_COLOR_RED = builder.translation("shimmerstep.configuration.rendering.shimmer_color_red")
                .comment("Custom shimmer red channel.")
                .defineInRange("shimmerColorRed", 184, 0, 255);
        SHIMMER_COLOR_GREEN = builder.translation("shimmerstep.configuration.rendering.shimmer_color_green")
                .comment("Custom shimmer green channel.")
                .defineInRange("shimmerColorGreen", 140, 0, 255);
        SHIMMER_COLOR_BLUE = builder.translation("shimmerstep.configuration.rendering.shimmer_color_blue")
                .comment("Custom shimmer blue channel.")
                .defineInRange("shimmerColorBlue", 52, 0, 255);
        builder.pop();

        builder.translation("shimmerstep.configuration.accessibility").push("accessibility");
        REDUCED_MOTION = builder.translation("shimmerstep.configuration.accessibility.reduced_motion")
                .comment("Reduce hovering, orbiting, and directional animation.")
                .define("reducedMotion", false);
        HIGH_CONTRAST = builder.translation("shimmerstep.configuration.accessibility.high_contrast")
                .comment("Increase contrast and opacity for easier visual tracking.")
                .define("highContrast", false);
        builder.pop();

        SPEC = builder.build();
    }

    private ShimmerstepConfig() {
    }

    public static TrailConfig trailConfig() {
        double sampleDistance = safeGet(SAMPLE_DISTANCE);
        return new TrailConfig(
                sampleDistance,
                Math.max(safeGet(TELEPORT_BREAK_DISTANCE), sampleDistance * 2.0D),
                safeGet(TRAIL_LENGTH),
                safeGet(TRAIL_AGE_MINUTES) * 20L * 60L
        );
    }

    public static RenderSettings renderSettings() {
        ColorPreset preset = safeGet(COLOR_PRESET);
        boolean customColors = safeGet(CUSTOM_COLORS);
        RgbColor orbColor = customColors
                ? new RgbColor(safeGet(ORB_COLOR_RED), safeGet(ORB_COLOR_GREEN), safeGet(ORB_COLOR_BLUE))
                : preset.orbColor();
        RgbColor shimmerColor = customColors
                ? new RgbColor(safeGet(SHIMMER_COLOR_RED), safeGet(SHIMMER_COLOR_GREEN), safeGet(SHIMMER_COLOR_BLUE))
                : preset.shimmerColor();
        return new RenderSettings(
                safeGet(RENDER_DISTANCE),
                safeGet(PARTICLE_DENSITY),
                safeGet(OPACITY),
                safeGet(BRIGHTNESS),
                safeGet(DIRECTIONAL_DRIFT),
                orbColor,
                shimmerColor,
                safeGet(SIZE_PRESET),
                safeGet(PERFORMANCE_MODE),
                safeGet(REDUCED_MOTION),
                safeGet(HIGH_CONTRAST)
        );
    }

    public static boolean enabled() {
        return safeGet(ENABLED);
    }

    public static boolean persistTrail() {
        return safeGet(PERSIST_TRAIL);
    }

    public static Settings settings() {
        return new Settings(
                safeGet(ENABLED),
                safeGet(SAMPLE_DISTANCE),
                safeGet(TRAIL_AGE_MINUTES),
                safeGet(TRAIL_LENGTH),
                safeGet(TELEPORT_BREAK_DISTANCE),
                safeGet(PERSIST_TRAIL),
                safeGet(RENDER_DISTANCE),
                safeGet(PARTICLE_DENSITY),
                safeGet(OPACITY),
                safeGet(BRIGHTNESS),
                safeGet(DIRECTIONAL_DRIFT),
                safeGet(COLOR_PRESET),
                safeGet(SIZE_PRESET),
                safeGet(PERFORMANCE_MODE),
                safeGet(CUSTOM_COLORS),
                safeGet(ORB_COLOR_RED),
                safeGet(ORB_COLOR_GREEN),
                safeGet(ORB_COLOR_BLUE),
                safeGet(SHIMMER_COLOR_RED),
                safeGet(SHIMMER_COLOR_GREEN),
                safeGet(SHIMMER_COLOR_BLUE),
                safeGet(REDUCED_MOTION),
                safeGet(HIGH_CONTRAST)
        );
    }

    public static void apply(Settings settings) {
        ENABLED.set(settings.enabled());
        SAMPLE_DISTANCE.set(settings.sampleDistance());
        TRAIL_AGE_MINUTES.set(settings.trailAgeMinutes());
        TRAIL_LENGTH.set(settings.trailLength());
        TELEPORT_BREAK_DISTANCE.set(settings.teleportBreakDistance());
        PERSIST_TRAIL.set(settings.persistTrail());
        RENDER_DISTANCE.set(settings.renderDistance());
        PARTICLE_DENSITY.set(settings.particleDensity());
        OPACITY.set(settings.opacity());
        BRIGHTNESS.set(settings.brightness());
        DIRECTIONAL_DRIFT.set(settings.directionalDrift());
        COLOR_PRESET.set(settings.colorPreset());
        SIZE_PRESET.set(settings.sizePreset());
        PERFORMANCE_MODE.set(settings.performanceMode());
        CUSTOM_COLORS.set(settings.customColors());
        ORB_COLOR_RED.set(settings.orbColorRed());
        ORB_COLOR_GREEN.set(settings.orbColorGreen());
        ORB_COLOR_BLUE.set(settings.orbColorBlue());
        SHIMMER_COLOR_RED.set(settings.shimmerColorRed());
        SHIMMER_COLOR_GREEN.set(settings.shimmerColorGreen());
        SHIMMER_COLOR_BLUE.set(settings.shimmerColorBlue());
        REDUCED_MOTION.set(settings.reducedMotion());
        HIGH_CONTRAST.set(settings.highContrast());
        SPEC.save();
    }

    private static <T> T safeGet(ModConfigSpec.ConfigValue<T> value) {
        try {
            return value.get();
        } catch (IllegalStateException exception) {
            return value.getDefault();
        }
    }

    public record RenderSettings(
            double renderDistance,
            double particleDensity,
            double opacity,
            double brightness,
            double directionalDrift,
            RgbColor orbColor,
            RgbColor shimmerColor,
            SizePreset sizePreset,
            PerformanceMode performanceMode,
            boolean reducedMotion,
            boolean highContrast
    ) {
    }

    public record RgbColor(int red, int green, int blue) {
        public int packed() {
            return (red << 16) | (green << 8) | blue;
        }
    }

    public record Settings(
            boolean enabled,
            double sampleDistance,
            int trailAgeMinutes,
            int trailLength,
            double teleportBreakDistance,
            boolean persistTrail,
            double renderDistance,
            double particleDensity,
            double opacity,
            double brightness,
            double directionalDrift,
            ColorPreset colorPreset,
            SizePreset sizePreset,
            PerformanceMode performanceMode,
            boolean customColors,
            int orbColorRed,
            int orbColorGreen,
            int orbColorBlue,
            int shimmerColorRed,
            int shimmerColorGreen,
            int shimmerColorBlue,
            boolean reducedMotion,
            boolean highContrast
    ) {
    }
}
