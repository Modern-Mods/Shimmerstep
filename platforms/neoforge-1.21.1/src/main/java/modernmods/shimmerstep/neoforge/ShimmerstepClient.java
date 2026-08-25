package modernmods.Shimmerstep.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import modernmods.Shimmerstep.core.TrailHistory;
import modernmods.Shimmerstep.core.TrailInterpolator;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.util.List;
import java.nio.file.Path;

/** NeoForge 1.21.1 client adapter for local trail sampling and motes. */
@EventBusSubscriber(
        modid = ShimmerstepNeoForge.MOD_ID,
        value = Dist.CLIENT,
        bus = EventBusSubscriber.Bus.MOD
)
public final class ShimmerstepClient {
    private static final KeyMapping TOGGLE = new KeyMapping(
            "key.shimmerstep.toggle",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            "key.categories.shimmerstep"
    );
    private static final TrailHistory HISTORY = new TrailHistory(ShimmerstepConfig.trailConfig());
    private static final double INTERPOLATION_SPACING = 2.5D;
    private static List<TrailInterpolator.RenderPoint> RENDER_POINTS = List.of();
    private static String ACTIVE_DIMENSION_ID = "";
    private static String ACTIVE_WORLD_KEY = "";
    private static long LAST_SAVE_TICK;
    private static long LAST_GAME_TICK;
    private static boolean visible = true;

    private ShimmerstepClient() {
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE);
    }

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(
                new ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(ShimmerstepNeoForge.MOD_ID, "breadcrumb_orb"),
                        DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL
                ),
                ShimmerstepOrbRenderer::setShader
        );
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        NeoForge.EVENT_BUS.addListener(ShimmerstepClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(ShimmerstepClient::onRenderLevelStage);
        ModLoadingContext.get().getActiveContainer().registerExtensionPoint(IConfigScreenFactory.class,
                (container, parent) -> new ShimmerstepConfigScreen(parent));
    }

    static void refreshConfiguration() {
        Minecraft minecraft = Minecraft.getInstance();
        long gameTick = minecraft.level == null ? 0L : minecraft.level.getGameTime();
        HISTORY.reconfigure(ShimmerstepConfig.trailConfig(), gameTick);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (TOGGLE.consumeClick()) {
            visible = !visible;
        }

        if (!ShimmerstepConfig.enabled()) {
            RENDER_POINTS = List.of();
            closeWorld(minecraft);
            return;
        }

        if (minecraft.player == null
                || minecraft.level == null
                || minecraft.getConnection() == null) {
            RENDER_POINTS = List.of();
            closeWorld(minecraft);
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }

        ClientLevel level = minecraft.level;
        long gameTick = level.getGameTime();
        String worldKey = ShimmerstepTrailStorage.worldKey(minecraft);
        if (!worldKey.equals(ACTIVE_WORLD_KEY)) {
            closeWorld(minecraft);
            HISTORY.clearAll();
            if (ShimmerstepConfig.persistTrail()) {
                ShimmerstepTrailStorage.load(minecraft.gameDirectory.toPath(), worldKey, HISTORY, gameTick);
            }
            ACTIVE_WORLD_KEY = worldKey;
            LAST_SAVE_TICK = gameTick;
        }

        String dimensionId = level.dimension().location().toString();
        LAST_GAME_TICK = gameTick;
        HISTORY.record(dimensionId, minecraft.player.getX(), minecraft.player.getY(), minecraft.player.getZ(), gameTick);
        ACTIVE_DIMENSION_ID = dimensionId;

        if (ShimmerstepConfig.persistTrail() && gameTick - LAST_SAVE_TICK >= 200L) {
            ShimmerstepTrailStorage.save(minecraft.gameDirectory.toPath(), ACTIVE_WORLD_KEY, HISTORY, gameTick);
            LAST_SAVE_TICK = gameTick;
        }

        if (!visible) {
            RENDER_POINTS = List.of();
            return;
        }

        RENDER_POINTS = TrailInterpolator.interpolate(
                HISTORY.snapshot(dimensionId, gameTick),
                INTERPOLATION_SPACING,
                gameTick,
                HISTORY.config().maxAgeTicks()
        );
    }

    private static void closeWorld(Minecraft minecraft) {
        if (ACTIVE_WORLD_KEY.isEmpty()) {
            return;
        }
        if (ShimmerstepConfig.persistTrail()) {
            Path gameDirectory = minecraft.gameDirectory.toPath();
            ShimmerstepTrailStorage.save(gameDirectory, ACTIVE_WORLD_KEY, HISTORY, LAST_GAME_TICK);
        }
        HISTORY.clearAll();
        ACTIVE_WORLD_KEY = "";
        ACTIVE_DIMENSION_ID = "";
        LAST_SAVE_TICK = 0L;
        LAST_GAME_TICK = 0L;
    }

    private static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (!visible || event.getStage() != ShimmerstepOrbRenderer.visibleStage()
                || RENDER_POINTS.isEmpty()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null
                || minecraft.player == null
                || !minecraft.level.dimension().location().toString().equals(ACTIVE_DIMENSION_ID)) {
            return;
        }

        ShimmerstepOrbRenderer.render(RENDER_POINTS, event, ShimmerstepConfig.renderSettings());
    }
}
