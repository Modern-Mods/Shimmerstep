package modernmods.Shimmerstep.neoforge;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import modernmods.Shimmerstep.core.TrailInterpolator;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.lang.reflect.Method;
import java.util.List;

/** Procedural world-space orb renderer; the main breadcrumb never uses a billboard particle. */
final class ShimmerstepOrbRenderer {
    private static final double TWO_PI = Math.PI * 2.0D;
    private static final double CORE_RADIUS = 0.045D;
    private static final int SPHERE_SEGMENTS = 6;
    private static final int SPHERE_RINGS = 4;
    private static final UnitSphereMesh SPHERE = UnitSphereMesh.create(SPHERE_SEGMENTS, SPHERE_RINGS);
    private static final UnitSphereMesh PARTICLE_SPHERE = UnitSphereMesh.create(3, 2);
    private static volatile ShaderInstance shader;
    private static final RenderStateShard.ShaderStateShard ORB_SHADER =
            new RenderStateShard.ShaderStateShard(() -> shader);
    private static final RenderType ORB_RENDER_TYPE = RenderType.create(
            "shimmerstep_orb",
            DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL,
            com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLES,
            1536,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(ORB_SHADER)
                    .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false)
    );
    private static final ResourceLocation SHADERPACK_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");
    private static final RenderType SHADERPACK_VISIBLE_RENDER_TYPE =
            RenderType.entityTranslucent(SHADERPACK_TEXTURE);
    private static final RenderType SHADERPACK_RENDER_TYPE =
            RenderType.entityTranslucentEmissive(SHADERPACK_TEXTURE);
    private static final Method IRIS_BEGIN_ENTITIES = findIrisPhaseMethod("beginEntities");
    private static final Method IRIS_END_ENTITIES = findIrisPhaseMethod("endEntities");

    private ShimmerstepOrbRenderer() {
    }

    static void setShader(ShaderInstance shaderInstance) {
        shader = shaderInstance;
    }

    static RenderLevelStageEvent.Stage visibleStage() {
        return RenderLevelStageEvent.Stage.AFTER_ENTITIES;
    }

    static void render(List<TrailInterpolator.RenderPoint> points, RenderLevelStageEvent event,
                       ShimmerstepConfig.RenderSettings settings) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean shaderPackCompatible = hasShaderLoader();
        if ((!shaderPackCompatible && shader == null)
                || minecraft.level == null || minecraft.player == null) {
            return;
        }

        Camera camera = event.getCamera();
        double cameraX = camera.getPosition().x();
        double cameraY = camera.getPosition().y();
        double cameraZ = camera.getPosition().z();
        double maxDistanceSquared = settings.renderDistance() * settings.renderDistance();
        double time = minecraft.level.getGameTime()
                + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double animationTime = settings.reducedMotion() ? 0.0D : time;
        int maxOrbsPerFrame = Math.max(1, (int) Math.ceil(
                settings.performanceMode().maxOrbs() * settings.particleDensity()));
        int coronaParticlesPerOrb = settings.performanceMode().coronaParticles();
        int maxCoronaParticlesPerFrame = maxOrbsPerFrame * coronaParticlesPerOrb;
        int brightCoronaParticles = Math.max(1, (int) Math.ceil(coronaParticlesPerOrb * 0.30D));
        int mediumCoronaParticles = Math.max(1, (int) Math.ceil(coronaParticlesPerOrb * 0.38D));
        double brightness = settings.brightness() * (settings.highContrast() ? 1.10D : 1.0D);
        double opacity = settings.opacity() * (settings.highContrast() ? 1.12D : 1.0D);
        ShimmerstepConfig.RgbColor orbColor = settings.orbColor();
        ShimmerstepConfig.RgbColor shimmerColor = settings.shimmerColor();
        int haloRed = scaleColor(shimmerColor.red(), brightness);
        int haloGreen = scaleColor(shimmerColor.green(), brightness);
        int haloBlue = scaleColor(shimmerColor.blue(), brightness);
        int coreRed = scaleColor(orbColor.red(), brightness);
        int coreGreen = scaleColor(orbColor.green(), brightness);
        int coreBlue = scaleColor(orbColor.blue(), brightness);
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        RenderType emissiveRenderType = shaderPackCompatible ? SHADERPACK_RENDER_TYPE : ORB_RENDER_TYPE;
        RenderType visibleRenderType = shaderPackCompatible ? SHADERPACK_VISIBLE_RENDER_TYPE : null;
        PoseStack poseStack = event.getPoseStack();
        int rendered = 0;
        int coronaParticles = 0;
        boolean irisEntityPhase = shaderPackCompatible && beginIrisEntityPhase();
        VertexConsumer emissiveConsumer = buffers.getBuffer(emissiveRenderType);
        VertexConsumer visibleConsumer = shaderPackCompatible
                ? buffers.getBuffer(visibleRenderType)
                : emissiveConsumer;

        poseStack.pushPose();
        poseStack.translate(-cameraX, -cameraY, -cameraZ);
        try {
            for (int i = points.size() - 1; i >= 0 && rendered < maxOrbsPerFrame; i--) {
                TrailInterpolator.RenderPoint point = points.get(i);
                if (point.alpha() <= 0.0D) {
                    continue;
                }

                double dx = point.x() - cameraX;
                double dy = point.y() - cameraY;
                double dz = point.z() - cameraZ;
                if (dx * dx + dy * dy + dz * dz > maxDistanceSquared) {
                    continue;
                }

                long seed = seed(point);
                double phase = phase(seed);
                double shimmerFrequency = 0.08D + ((seed >>> 24) & 0xFFL) / 255.0D * 0.10D;
                double shimmer = settings.reducedMotion()
                        ? 1.0D
                        : 0.86D + 0.14D * Math.sin(animationTime * shimmerFrequency + phase);
                double pulse = settings.reducedMotion()
                        ? 1.0D
                        : 0.94D + 0.06D * Math.sin(animationTime * (0.11D + shimmerFrequency) + phase * 1.7D);
                double size = 0.95D + (settings.reducedMotion()
                        ? 0.0D
                        : 0.08D * Math.sin(animationTime * 0.09D + phase * 1.3D));
                size *= settings.sizePreset().scale();
                double ageScale = 0.92D + point.alpha() * 0.08D;
                double hover = settings.reducedMotion()
                        ? 0.08D
                        : 0.15D + 0.045D * Math.sin(animationTime * 0.12D + phase);
                double directionPhase = settings.reducedMotion()
                        ? 0.5D
                        : 0.5D + 0.5D * Math.sin(animationTime * (0.012D + shimmerFrequency * 0.018D) + phase);
                double directionalOffset = settings.reducedMotion()
                        ? 0.0D
                        : (0.20D + directionPhase * 0.80D) * settings.directionalDrift();
                double x = point.x() + point.directionX() * directionalOffset;
                double y = point.y() + hover + point.directionY() * directionalOffset;
                double z = point.z() + point.directionZ() * directionalOffset;
                double alpha = point.alpha() * shimmer * clamp(opacity);
                double coreAlpha = Math.min(1.0D, alpha * (1.05D + 0.08D * pulse) * Math.min(1.5D, brightness));
                double radius = CORE_RADIUS * size * ageScale;
                float phaseU = (float) (phase / TWO_PI);

                poseStack.pushPose();
                poseStack.translate(x, y, z);
                if (shaderPackCompatible) {
                    renderSphere(visibleConsumer, poseStack, SPHERE, radius * 1.2D, coreRed, coreGreen, coreBlue,
                            coreAlpha * 0.78D, phaseU, true, true);
                }
                renderSphere(emissiveConsumer, poseStack, SPHERE, radius * 2.65D, haloRed, haloGreen, haloBlue,
                        alpha * 0.12D, phaseU, false, shaderPackCompatible);
                renderSphere(emissiveConsumer, poseStack, SPHERE, radius * 1.55D, haloRed, haloGreen, haloBlue,
                        alpha * 0.18D, phaseU, false, shaderPackCompatible);
                renderSphere(emissiveConsumer, poseStack, SPHERE, radius, coreRed, coreGreen, coreBlue, coreAlpha,
                        phaseU, true, shaderPackCompatible);

                for (int particle = 0;
                     particle < coronaParticlesPerOrb && coronaParticles < maxCoronaParticlesPerFrame;
                     particle++) {
                    long particleSeed = seed ^ ((long) (particle + 1) * 0x9E3779B97F4A7C15L);
                    double particlePhase = phase(particleSeed);
                    double lifeRate = 0.055D + random01(particleSeed + 0x632BE59BD9B4E019L) * 0.095D;
                    double lifeCycle = settings.reducedMotion()
                            ? 0.5D
                            : 0.5D + 0.5D * Math.sin(animationTime * lifeRate
                            + random01(particleSeed ^ 0xD1B54A32D192ED03L) * TWO_PI);
                    double lifeFade = 0.35D + lifeCycle * 0.65D;

                    double random = random01(particleSeed + 0xA0F2EC75A1FE1575L);
                    double orbitRate = 0.012D + random * 0.026D;
                    double orbit = particlePhase + animationTime * orbitRate;
                    double verticalDirection = random01(particleSeed ^ 0xC6BC279692B5CC83L) * 2.0D - 1.0D;
                    double horizontalDirection = Math.sqrt(Math.max(0.0D, 1.0D - verticalDirection * verticalDirection));
                    double burstWave = settings.reducedMotion()
                            ? 0.5D
                            : 0.5D + 0.5D * Math.sin(
                            animationTime * (0.028D + random01(particleSeed ^ 0x94D049BB133111EBL) * 0.05D)
                                    + particlePhase * 3.0D);
                    double burst = 0.92D + 0.16D * Math.pow(burstWave, 6.0D);
                    double outward = settings.reducedMotion()
                            ? 0.0D
                            : lifeCycle * (0.018D + random01(particleSeed + 0x369DEA0F31A53F85L) * 0.045D);

                    double colorScale;
                    double distance;
                    double particleRadius;
                    double baseAlpha;
                    if (particle < brightCoronaParticles) {
                        colorScale = 1.12D;
                        distance = 0.038D + random * 0.055D + outward;
                        particleRadius = 0.0055D + random * 0.0035D;
                        baseAlpha = 0.92D;
                    } else if (particle < brightCoronaParticles + mediumCoronaParticles) {
                        colorScale = 0.82D;
                        distance = 0.078D + random * 0.095D + outward;
                        particleRadius = 0.004D + random * 0.003D;
                        baseAlpha = 0.64D;
                    } else {
                        colorScale = 0.58D;
                        distance = 0.13D + random * 0.14D + outward;
                        particleRadius = 0.0025D + random * 0.0025D;
                        baseAlpha = 0.34D;
                    }
                    particleRadius *= settings.sizePreset().scale();

                    int red = scaleColor(orbColor.red(), brightness * colorScale);
                    int green = scaleColor(orbColor.green(), brightness * colorScale);
                    int blue = scaleColor(orbColor.blue(), brightness * colorScale);

                    distance *= burst;
                    double sparkX = horizontalDirection * Math.cos(orbit) * distance;
                    double sparkY = verticalDirection * distance + (settings.reducedMotion()
                            ? 0.0D
                            : Math.sin(animationTime * (0.035D + random * 0.04D) + particlePhase * 1.9D) * 0.018D
                            + lifeCycle * (0.004D + random01(particleSeed ^ 0xDB4F0B9175AE2165L) * 0.01D));
                    double sparkZ = horizontalDirection * Math.sin(orbit) * distance;
                    double routeMotion = settings.reducedMotion()
                            ? 0.0D
                            : settings.directionalDrift() * 0.30D * lifeCycle;
                    sparkX += point.directionX() * routeMotion;
                    sparkY += point.directionY() * routeMotion;
                    sparkZ += point.directionZ() * routeMotion;
                    double scintillation = settings.reducedMotion()
                            ? 1.0D
                            : 0.58D + 0.42D * (0.5D + 0.5D * Math.sin(
                            animationTime * (0.12D + random * 0.18D) + particlePhase * 2.7D));
                    double particleAlpha = alpha * baseAlpha * Math.pow(lifeFade, 0.55D)
                            * (0.58D + 0.42D * scintillation);

                    poseStack.pushPose();
                    poseStack.translate(sparkX, sparkY, sparkZ);
                    renderSphere(emissiveConsumer, poseStack, PARTICLE_SPHERE, particleRadius, red, green, blue,
                            particleAlpha, phaseU, false, shaderPackCompatible);
                    poseStack.popPose();
                    coronaParticles++;
                }

                poseStack.popPose();
                rendered++;
            }
        } finally {
            poseStack.popPose();
            try {
                buffers.endBatch(emissiveRenderType);
                if (visibleRenderType != null) {
                    buffers.endBatch(visibleRenderType);
                }
            } finally {
                if (irisEntityPhase) {
                    endIrisEntityPhase();
                }
            }
        }
    }

    private static boolean beginIrisEntityPhase() {
        if (IRIS_BEGIN_ENTITIES == null || IRIS_END_ENTITIES == null) {
            return false;
        }
        try {
            IRIS_BEGIN_ENTITIES.invoke(null);
            return true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            return false;
        }
    }

    private static void endIrisEntityPhase() {
        try {
            IRIS_END_ENTITIES.invoke(null);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            // Optional Iris integration must never affect the client-only base renderer.
        }
    }

    private static Method findIrisPhaseMethod(String name) {
        try {
            return Class.forName("net.irisshaders.iris.layer.GbufferPrograms").getMethod(name);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    private static void renderSphere(VertexConsumer consumer, PoseStack poseStack, UnitSphereMesh sphere,
                                     double radius, int red, int green, int blue, double alpha, float phase,
                                     boolean coreLayer, boolean shaderPackCompatible) {
        int vertexAlpha = (int) (clamp(alpha) * 255.0D);
        if (vertexAlpha <= 0) {
            return;
        }

        Matrix4f matrix = poseStack.last().pose();
        for (int i = 0; i < sphere.indices().length; i += 3) {
            emitVertex(consumer, matrix, sphere, sphere.indices()[i], radius, red, green, blue, vertexAlpha, phase,
                    coreLayer, shaderPackCompatible);
            emitVertex(consumer, matrix, sphere, sphere.indices()[i + 1], radius, red, green, blue, vertexAlpha,
                    phase, coreLayer, shaderPackCompatible);
            emitVertex(consumer, matrix, sphere, sphere.indices()[i + 2], radius, red, green, blue, vertexAlpha,
                    phase, coreLayer, shaderPackCompatible);
            if (shaderPackCompatible) {
                // entityTranslucentEmissive uses QUADS; this degenerate quad preserves one triangle.
                emitVertex(consumer, matrix, sphere, sphere.indices()[i + 2], radius, red, green, blue, vertexAlpha,
                        phase, coreLayer, true);
            }
        }
    }

    private static void emitVertex(VertexConsumer consumer, Matrix4f matrix, UnitSphereMesh sphere, int index,
                                   double radius, int red, int green, int blue, int alpha, float phase,
                                   boolean coreLayer, boolean shaderPackCompatible) {
        float[] vertices = sphere.vertices();
        int offset = index * 3;
        VertexConsumer vertex = consumer.addVertex(matrix,
                (float) (vertices[offset] * radius),
                (float) (vertices[offset + 1] * radius),
                (float) (vertices[offset + 2] * radius));
        if (shaderPackCompatible) {
            vertex.setColor(red, green, blue, alpha)
                    .setUv(0.5F, 0.5F)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT)
                    .setNormal(vertices[offset], vertices[offset + 1], vertices[offset + 2]);
        } else {
            vertex.setUv(phase, coreLayer ? 1.0F : 0.0F)
                    .setColor(red, green, blue, alpha)
                    .setNormal(vertices[offset], vertices[offset + 1], vertices[offset + 2]);
        }
    }

    private static boolean hasShaderLoader() {
        ModList mods = ModList.get();
        return mods.isLoaded("iris") || mods.isLoaded("oculus");
    }

    private static long seed(TrailInterpolator.RenderPoint point) {
        long seed = Double.doubleToLongBits(point.x());
        seed = seed * 31L + Double.doubleToLongBits(point.y());
        seed = seed * 31L + Double.doubleToLongBits(point.z());
        return seed;
    }

    private static double phase(long seed) {
        return (seed >>> 11) * 0x1.0p-53 * TWO_PI;
    }

    private static double random01(long seed) {
        seed ^= seed >>> 33;
        seed *= 0xff51afd7ed558ccdL;
        seed ^= seed >>> 33;
        seed *= 0xc4ceb9fe1a85ec53L;
        seed ^= seed >>> 33;
        return (seed >>> 11) * 0x1.0p-53;
    }

    private static double clamp(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    private static int scaleColor(int value, double scale) {
        return Math.max(0, Math.min(255, (int) Math.round(value * scale)));
    }

    private record UnitSphereMesh(float[] vertices, int[] indices) {
        private static UnitSphereMesh create(int segments, int rings) {
            int vertexCount = (rings + 1) * segments;
            float[] vertices = new float[vertexCount * 3];
            for (int ring = 0; ring <= rings; ring++) {
                double theta = Math.PI * ring / rings;
                double y = Math.cos(theta);
                double ringRadius = Math.sin(theta);
                for (int segment = 0; segment < segments; segment++) {
                    double phi = TWO_PI * segment / segments;
                    int offset = (ring * segments + segment) * 3;
                    vertices[offset] = (float) (ringRadius * Math.cos(phi));
                    vertices[offset + 1] = (float) y;
                    vertices[offset + 2] = (float) (ringRadius * Math.sin(phi));
                }
            }

            int[] indices = new int[rings * segments * 6];
            int index = 0;
            for (int ring = 0; ring < rings; ring++) {
                for (int segment = 0; segment < segments; segment++) {
                    int nextSegment = (segment + 1) % segments;
                    int top = ring * segments + segment;
                    int topNext = ring * segments + nextSegment;
                    int bottom = (ring + 1) * segments + segment;
                    int bottomNext = (ring + 1) * segments + nextSegment;
                    indices[index++] = top;
                    indices[index++] = bottomNext;
                    indices[index++] = bottom;
                    indices[index++] = top;
                    indices[index++] = topNext;
                    indices[index++] = bottomNext;
                }
            }
            return new UnitSphereMesh(vertices, indices);
        }
    }
}
