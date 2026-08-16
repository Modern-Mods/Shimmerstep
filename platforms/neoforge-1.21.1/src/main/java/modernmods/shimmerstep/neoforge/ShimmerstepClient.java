package modernmods.Shimmerstep.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import modernmods.Shimmerstep.core.TrailConfig;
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
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.util.List;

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
            GLFW.GLFW_KEY_UNKNOWN,
            "key.categories.shimmerstep"
    );
    private static final TrailHistory HISTORY = new TrailHistory(TrailConfig.DEFAULT);
    private static final double INTERPOLATION_SPACING = 2.5D;
    private static List<TrailInterpolator.RenderPoint> RENDER_POINTS = List.of();
    private static String ACTIVE_DIMENSION_ID = "";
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
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (TOGGLE.consumeClick()) {
            visible = !visible;
        }

        if (!visible) {
            RENDER_POINTS = List.of();
        }

        if (minecraft.player == null
                || minecraft.level == null
                || minecraft.getConnection() == null) {
            RENDER_POINTS = List.of();
            ACTIVE_DIMENSION_ID = "";
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }

        ClientLevel level = minecraft.level;
        long gameTick = level.getGameTime();
        String dimensionId = level.dimension().location().toString();
        HISTORY.record(dimensionId, minecraft.player.getX(), minecraft.player.getY(), minecraft.player.getZ(), gameTick);
        ACTIVE_DIMENSION_ID = dimensionId;

        if (!visible) {
            return;
        }

        RENDER_POINTS = TrailInterpolator.interpolate(
                HISTORY.snapshot(dimensionId, gameTick),
                INTERPOLATION_SPACING,
                gameTick,
                TrailConfig.DEFAULT.maxAgeTicks()
        );
    }

    private static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (!visible
                || event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES
                || RENDER_POINTS.isEmpty()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null
                || minecraft.player == null
                || !minecraft.level.dimension().location().toString().equals(ACTIVE_DIMENSION_ID)) {
            return;
        }

        ShimmerstepOrbRenderer.render(RENDER_POINTS, event);
    }
}
