package modernmods.Shimmerstep.neoforge;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.Supplier;

/** Compact client config UI registered on the NeoForge Mods screen. */
final class ShimmerstepConfigScreen extends Screen {
    private final Screen parent;
    private final Draft draft;
    private Tab tab = Tab.TRAIL;

    ShimmerstepConfigScreen(Screen parent) {
        super(Component.literal("Shimmerstep Options"));
        this.parent = parent;
        this.draft = new Draft(ShimmerstepConfig.settings());
    }

    @Override
    protected void init() {
        int left = width / 2 - 180;
        int top = 30;
        addRenderableWidget(Button.builder(Component.literal("Trail"), button -> select(Tab.TRAIL))
                .bounds(left, top, 85, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Rendering"), button -> select(Tab.RENDERING))
                .bounds(left + 90, top, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Colors"), button -> select(Tab.COLORS))
                .bounds(left + 195, top, 85, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Accessibility"), button -> select(Tab.ACCESSIBILITY))
                .bounds(left + 285, top, 75, 20).build());

        switch (tab) {
            case TRAIL -> buildTrail(left, 62);
            case RENDERING -> buildRendering(left, 62);
            case COLORS -> buildColors(left, 62);
            case ACCESSIBILITY -> buildAccessibility(left, 62);
        }

        int buttonY = height - 28;
        addRenderableWidget(Button.builder(Component.literal("Done"), button -> applyAndClose())
                .bounds(width / 2 - 155, buttonY, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), button -> onClose())
                .bounds(width / 2 + 55, buttonY, 100, 20).build());
    }

    private void buildTrail(int left, int y) {
        addToggle(left, y, "Enabled", () -> draft.enabled, value -> draft.enabled = value);
        addDouble(left, y + 24, 0.25D, 32.0D, draft.sampleDistance,
                value -> "Sample distance: " + format(value, 2) + " blocks",
                value -> draft.sampleDistance = value);
        addInt(left, y + 48, 1, 1440, draft.trailAgeMinutes,
                value -> "Trail age: " + Math.round(value) + " minutes",
                value -> draft.trailAgeMinutes = (int) Math.round(value));
        addInt(left, y + 72, 2, 10000, draft.trailLength,
                value -> "Trail length: " + Math.round(value) + " points",
                value -> draft.trailLength = (int) Math.round(value));
        addDouble(left, y + 96, 1.0D, 512.0D, draft.teleportBreakDistance,
                value -> "Teleport break: " + format(value, 1) + " blocks",
                value -> draft.teleportBreakDistance = value);
        addToggle(left, y + 120, "Persist trail locally", () -> draft.persistTrail,
                value -> draft.persistTrail = value);
    }

    private void buildRendering(int left, int y) {
        addDouble(left, y, 4.0D, 64.0D, draft.renderDistance,
                value -> "Render distance: " + format(value, 1) + " blocks",
                value -> draft.renderDistance = value);
        addDouble(left, y + 21, 0.05D, 1.0D, draft.particleDensity,
                value -> "Particle density: " + format(value * 100.0D, 0) + "%",
                value -> draft.particleDensity = value);
        addDouble(left, y + 42, 0.0D, 1.0D, draft.opacity,
                value -> "Opacity: " + format(value * 100.0D, 0) + "%",
                value -> draft.opacity = value);
        addDouble(left, y + 63, 0.25D, 2.0D, draft.brightness,
                value -> "Brightness: " + format(value, 2) + "x",
                value -> draft.brightness = value);
        addDouble(left, y + 84, 0.0D, 0.5D, draft.directionalDrift,
                value -> "Directional drift: " + format(value, 3) + " blocks",
                value -> draft.directionalDrift = value);
        addPreset(left, y + 105, List.of(ShimmerstepConfig.SizePreset.values()), draft.sizePreset,
                value -> "Size preset: " + value.name(), value -> draft.sizePreset = value);
        addPreset(left, y + 126, List.of(ShimmerstepConfig.PerformanceMode.values()), draft.performanceMode,
                value -> "Performance mode: " + value.name(), value -> draft.performanceMode = value);
    }

    private void buildColors(int left, int y) {
        addPreset(left, y, List.of(ShimmerstepConfig.ColorPreset.values()), draft.colorPreset,
                value -> "Color preset: " + value.name(), value -> draft.colorPreset = value);
        addToggle(left, y + 24, "Use custom RGB colors", () -> draft.customColors,
                value -> draft.customColors = value);
        addRenderableWidget(Button.builder(Component.literal("Open color picker"), button ->
                        minecraft.setScreen(new ShimmerstepColorPickerScreen(this, draft)))
                .bounds(left, y + 48, 360, 20).build());
    }

    private void buildAccessibility(int left, int y) {
        addToggle(left, y, "Reduced motion", () -> draft.reducedMotion,
                value -> draft.reducedMotion = value);
        addToggle(left, y + 24, "High contrast", () -> draft.highContrast,
                value -> draft.highContrast = value);
    }

    private void addToggle(int left, int y, String label, Supplier<Boolean> getter, Consumer<Boolean> setter) {
        addRenderableWidget(Button.builder(toggleMessage(label, getter.get()), button -> {
                    boolean next = !getter.get();
                    setter.accept(next);
                    button.setMessage(toggleMessage(label, next));
                }).bounds(left, y, 360, 20).build());
    }

    private void addDouble(int left, int y, double min, double max, double value,
                           DoubleFunction<String> message, DoubleConsumer setter) {
        addRenderableWidget(new ValueSlider(left, y, 360, 20, min, max, value, message, setter));
    }

    private void addInt(int left, int y, int min, int max, int value,
                        DoubleFunction<String> message, DoubleConsumer setter) {
        addDouble(left, y, min, max, value, message, setter);
    }

    private <T> void addPreset(int left, int y, List<T> values, T value,
                               java.util.function.Function<T, String> message, Consumer<T> setter) {
        addRenderableWidget(new PresetSlider<>(left, y, 360, 20, values, value, message, setter));
    }

    private static Component toggleMessage(String label, boolean value) {
        return Component.literal(label + ": " + (value ? "ON" : "OFF"));
    }

    private static String format(double value, int decimals) {
        return String.format(Locale.ROOT, "%." + decimals + "f", value);
    }

    private void select(Tab next) {
        if (tab != next) {
            tab = next;
            rebuildWidgets();
        }
    }

    private void applyAndClose() {
        ShimmerstepConfig.apply(draft.toSettings());
        ShimmerstepClient.refreshConfiguration();
        minecraft.setScreen(parent);
    }

    void refreshAfterColorPicker() {
        rebuildWidgets();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 12, 0xFFFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private enum Tab {
        TRAIL,
        RENDERING,
        COLORS,
        ACCESSIBILITY
    }

    private static final class ValueSlider extends AbstractSliderButton {
        private final double min;
        private final double max;
        private final DoubleFunction<String> message;
        private final DoubleConsumer setter;

        private ValueSlider(int x, int y, int width, int height, double min, double max, double value,
                            DoubleFunction<String> message, DoubleConsumer setter) {
            super(x, y, width, height, Component.empty(), normalize(value, min, max));
            this.min = min;
            this.max = max;
            this.message = message;
            this.setter = setter;
            updateMessage();
        }

        private double actualValue() {
            return min + value * (max - min);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(message.apply(actualValue())));
        }

        @Override
        protected void applyValue() {
            setter.accept(actualValue());
        }

        private static double normalize(double value, double min, double max) {
            return Math.max(0.0D, Math.min(1.0D, (value - min) / (max - min)));
        }
    }

    private static final class PresetSlider<T> extends AbstractSliderButton {
        private final List<T> values;
        private final java.util.function.Function<T, String> message;
        private final Consumer<T> setter;

        private PresetSlider(int x, int y, int width, int height, List<T> values, T selected,
                             java.util.function.Function<T, String> message, Consumer<T> setter) {
            super(x, y, width, height, Component.empty(), normalize(values, selected));
            this.values = values;
            this.message = message;
            this.setter = setter;
            updateMessage();
        }

        private int selectedIndex() {
            return Math.max(0, Math.min(values.size() - 1,
                    (int) Math.round(value * (values.size() - 1))));
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(message.apply(values.get(selectedIndex()))));
        }

        @Override
        protected void applyValue() {
            setter.accept(values.get(selectedIndex()));
        }

        private static <T> double normalize(List<T> values, T selected) {
            int index = Math.max(0, values.indexOf(selected));
            return values.size() <= 1 ? 0.0D : (double) index / (double) (values.size() - 1);
        }
    }

    private static final class Draft {
        private boolean enabled;
        private double sampleDistance;
        private int trailAgeMinutes;
        private int trailLength;
        private double teleportBreakDistance;
        private boolean persistTrail;
        private double renderDistance;
        private double particleDensity;
        private double opacity;
        private double brightness;
        private double directionalDrift;
        private ShimmerstepConfig.ColorPreset colorPreset;
        private ShimmerstepConfig.SizePreset sizePreset;
        private ShimmerstepConfig.PerformanceMode performanceMode;
        private boolean customColors;
        private int orbColorRed;
        private int orbColorGreen;
        private int orbColorBlue;
        private int shimmerColorRed;
        private int shimmerColorGreen;
        private int shimmerColorBlue;
        private boolean reducedMotion;
        private boolean highContrast;

        private Draft(ShimmerstepConfig.Settings settings) {
            enabled = settings.enabled();
            sampleDistance = settings.sampleDistance();
            trailAgeMinutes = settings.trailAgeMinutes();
            trailLength = settings.trailLength();
            teleportBreakDistance = settings.teleportBreakDistance();
            persistTrail = settings.persistTrail();
            renderDistance = settings.renderDistance();
            particleDensity = settings.particleDensity();
            opacity = settings.opacity();
            brightness = settings.brightness();
            directionalDrift = settings.directionalDrift();
            colorPreset = settings.colorPreset();
            sizePreset = settings.sizePreset();
            performanceMode = settings.performanceMode();
            customColors = settings.customColors();
            orbColorRed = settings.orbColorRed();
            orbColorGreen = settings.orbColorGreen();
            orbColorBlue = settings.orbColorBlue();
            shimmerColorRed = settings.shimmerColorRed();
            shimmerColorGreen = settings.shimmerColorGreen();
            shimmerColorBlue = settings.shimmerColorBlue();
            reducedMotion = settings.reducedMotion();
            highContrast = settings.highContrast();
        }

        private Draft(Draft other) {
            this(other.toSettings());
        }

        private ShimmerstepConfig.Settings toSettings() {
            return new ShimmerstepConfig.Settings(enabled, sampleDistance, trailAgeMinutes, trailLength,
                    teleportBreakDistance, persistTrail, renderDistance, particleDensity, opacity, brightness,
                    directionalDrift, colorPreset, sizePreset, performanceMode, customColors,
                    orbColorRed, orbColorGreen, orbColorBlue, shimmerColorRed, shimmerColorGreen, shimmerColorBlue,
                    reducedMotion, highContrast);
        }

        private void copyFrom(Draft other) {
            Draft copy = new Draft(other);
            enabled = copy.enabled;
            sampleDistance = copy.sampleDistance;
            trailAgeMinutes = copy.trailAgeMinutes;
            trailLength = copy.trailLength;
            teleportBreakDistance = copy.teleportBreakDistance;
            persistTrail = copy.persistTrail;
            renderDistance = copy.renderDistance;
            particleDensity = copy.particleDensity;
            opacity = copy.opacity;
            brightness = copy.brightness;
            directionalDrift = copy.directionalDrift;
            colorPreset = copy.colorPreset;
            sizePreset = copy.sizePreset;
            performanceMode = copy.performanceMode;
            customColors = copy.customColors;
            orbColorRed = copy.orbColorRed;
            orbColorGreen = copy.orbColorGreen;
            orbColorBlue = copy.orbColorBlue;
            shimmerColorRed = copy.shimmerColorRed;
            shimmerColorGreen = copy.shimmerColorGreen;
            shimmerColorBlue = copy.shimmerColorBlue;
            reducedMotion = copy.reducedMotion;
            highContrast = copy.highContrast;
        }
    }

    private static final class ShimmerstepColorPickerScreen extends Screen {
        private final ShimmerstepConfigScreen parent;
        private final Draft draft;

        private ShimmerstepColorPickerScreen(ShimmerstepConfigScreen parent, Draft parentDraft) {
            super(Component.literal("Shimmerstep Color Picker"));
            this.parent = parent;
            this.draft = new Draft(parentDraft);
            if (!draft.customColors) {
                ShimmerstepConfig.RgbColor orb = draft.colorPreset.orbColor();
                ShimmerstepConfig.RgbColor shimmer = draft.colorPreset.shimmerColor();
                draft.orbColorRed = orb.red();
                draft.orbColorGreen = orb.green();
                draft.orbColorBlue = orb.blue();
                draft.shimmerColorRed = shimmer.red();
                draft.shimmerColorGreen = shimmer.green();
                draft.shimmerColorBlue = shimmer.blue();
            }
        }

        @Override
        protected void init() {
            int left = width / 2 - 180;
            addColorSlider(left, 62, "Orb red", () -> draft.orbColorRed,
                    value -> { draft.orbColorRed = value; draft.customColors = true; });
            addColorSlider(left, 81, "Orb green", () -> draft.orbColorGreen,
                    value -> { draft.orbColorGreen = value; draft.customColors = true; });
            addColorSlider(left, 100, "Orb blue", () -> draft.orbColorBlue,
                    value -> { draft.orbColorBlue = value; draft.customColors = true; });
            addColorSlider(left, 139, "Shimmer red", () -> draft.shimmerColorRed,
                    value -> { draft.shimmerColorRed = value; draft.customColors = true; });
            addColorSlider(left, 158, "Shimmer green", () -> draft.shimmerColorGreen,
                    value -> { draft.shimmerColorGreen = value; draft.customColors = true; });
            addColorSlider(left, 177, "Shimmer blue", () -> draft.shimmerColorBlue,
                    value -> { draft.shimmerColorBlue = value; draft.customColors = true; });
            addRenderableWidget(Button.builder(Component.literal("Done"), button -> {
                        parent.draft.copyFrom(draft);
                        parent.refreshAfterColorPicker();
                        minecraft.setScreen(parent);
                    }).bounds(width / 2 - 155, height - 28, 100, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Cancel"), button -> minecraft.setScreen(parent))
                    .bounds(width / 2 + 55, height - 28, 100, 20).build());
        }

        private void addColorSlider(int left, int y, String label, Supplier<Integer> getter, Consumer<Integer> setter) {
            addRenderableWidget(new ValueSlider(left, y, 360, 18, 0.0D, 255.0D, getter.get(),
                    value -> label + ": " + Math.round(value), value -> setter.accept((int) Math.round(value))));
        }

        @Override
        public void onClose() {
            minecraft.setScreen(parent);
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            renderBackground(graphics, mouseX, mouseY, partialTick);
            int left = width / 2 - 180;
            graphics.drawCenteredString(font, title, width / 2, 12, 0xFFFFFFFF);
            graphics.drawString(font, Component.literal("Orb color"), left, 42, 0xFFFFFFFF);
            graphics.fill(left + 100, 40, left + 360, 56, 0xFF000000 | color(draft.orbColorRed, draft.orbColorGreen, draft.orbColorBlue));
            graphics.drawString(font, Component.literal("Shimmer color"), left, 116, 0xFFFFFFFF);
            graphics.fill(left + 100, 114, left + 360, 130, 0xFF000000 | color(draft.shimmerColorRed, draft.shimmerColorGreen, draft.shimmerColorBlue));
            super.render(graphics, mouseX, mouseY, partialTick);
        }

        private static int color(int red, int green, int blue) {
            return (red << 16) | (green << 8) | blue;
        }
    }
}
