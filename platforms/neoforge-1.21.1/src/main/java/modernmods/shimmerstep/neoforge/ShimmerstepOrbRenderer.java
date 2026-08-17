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

import java.util.List;

/** Procedural world-space orb renderer; the main breadcrumb never uses a billboard particle. */
final class ShimmerstepOrbRenderer {
    private static final double TWO_PI = Math.PI * 2.0D;
    private static final double RENDER_DISTANCE = 24.0D;
    private static final double CORE_RADIUS = 0.024D;
    private static final int MAX_ORBS_PER_FRAME = 48;
    private static final int CORONA_PARTICLES_PER_ORB = 24;
    private static final int MAX_CORONA_PARTICLES_PER_FRAME = MAX_ORBS_PER_FRAME * CORONA_PARTICLES_PER_ORB;
    private static final int BRIGHT_CORONA_PARTICLES = 7;
    private static final int MEDIUM_CORONA_PARTICLES = 9;
    private static final int SPHERE_SEGMENTS = 12;
    private static final int SPHERE_RINGS = 8;
    private static final UnitSphereMesh SPHERE = UnitSphereMesh.create(SPHERE_SEGMENTS, SPHERE_RINGS);
    private static final UnitSphereMesh PARTICLE_SPHERE = UnitSphereMesh.create(6, 4);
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
    private static final RenderType SHADERPACK_RENDER_TYPE =
            RenderType.entityTranslucentEmissive(SHADERPACK_TEXTURE);

    private ShimmerstepOrbRenderer() {
    }

    static void setShader(ShaderInstance shaderInstance) {
        shader = shaderInstance;
    }

    static void render(List<TrailInterpolator.RenderPoint> points, RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean shaderPackCompatible = hasShaderLoader();
        if ((!shaderPackCompatible && shader == null) || minecraft.level == null || minecraft.player == null) {
            return;
        }

        Camera camera = event.getCamera();
        double cameraX = camera.getPosition().x();
        double cameraY = camera.getPosition().y();
        double cameraZ = camera.getPosition().z();
        double maxDistanceSquared = RENDER_DISTANCE * RENDER_DISTANCE;
        double time = minecraft.level.getGameTime()
                + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        RenderType renderType = shaderPackCompatible ? SHADERPACK_RENDER_TYPE : ORB_RENDER_TYPE;
        VertexConsumer consumer = buffers.getBuffer(renderType);
        PoseStack poseStack = event.getPoseStack();
        int rendered = 0;
        int coronaParticles = 0;

        poseStack.pushPose();
        poseStack.translate(-cameraX, -cameraY, -cameraZ);
        try {
            for (int i = points.size() - 1; i >= 0 && rendered < MAX_ORBS_PER_FRAME; i--) {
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

                long seed = seed(point, i);
                double phase = phase(seed);
                double shimmerFrequency = 0.08D + ((seed >>> 24) & 0xFFL) / 255.0D * 0.10D;
                double shimmer = 0.86D + 0.14D * Math.sin(time * shimmerFrequency + phase);
                double pulse = 0.94D + 0.06D * Math.sin(time * (0.11D + shimmerFrequency) + phase * 1.7D);
                double size = 0.95D + 0.08D * Math.sin(time * 0.09D + phase * 1.3D);
                double ageScale = 0.92D + point.alpha() * 0.08D;
                double hover = 0.15D + 0.045D * Math.sin(time * 0.12D + phase);
                double drift = Math.sin(time * 0.045D + phase * 1.4D) * 0.10D;
                double x = point.x() + point.directionX() * drift;
                double y = point.y() + hover + point.directionY() * drift;
                double z = point.z() + point.directionZ() * drift;
                double alpha = point.alpha() * shimmer;
                double coreAlpha = Math.min(1.0D, alpha * (1.05D + 0.08D * pulse));
                double radius = CORE_RADIUS * size * ageScale;
                float phaseU = (float) (phase / TWO_PI);

                poseStack.pushPose();
                poseStack.translate(x, y, z);
                renderSphere(consumer, poseStack, SPHERE, radius * 1.55D, 255, 220, 102, alpha * 0.055D, phaseU,
                        false, shaderPackCompatible);
                renderSphere(consumer, poseStack, SPHERE, radius, 255, 252, 242, coreAlpha, phaseU,
                        true, shaderPackCompatible);

                for (int particle = 0;
                     particle < CORONA_PARTICLES_PER_ORB && coronaParticles < MAX_CORONA_PARTICLES_PER_FRAME;
                     particle++) {
                    long particleSeed = seed ^ ((long) (particle + 1) * 0x9E3779B97F4A7C15L);
                    double particlePhase = phase(particleSeed);
                    double lifeCycle = fraction(time * (0.055D + random01(particleSeed + 0x632BE59BD9B4E019L) * 0.095D)
                            + random01(particleSeed ^ 0xD1B54A32D192ED03L));
                    double lifeFade = Math.sin(Math.PI * lifeCycle);
                    if (lifeFade < 0.08D) {
                        continue;
                    }

                    double random = random01(particleSeed + 0xA0F2EC75A1FE1575L);
                    double orbitRate = 0.012D + random * 0.026D;
                    double orbit = particlePhase + time * orbitRate;
                    double verticalDirection = random01(particleSeed ^ 0xC6BC279692B5CC83L) * 2.0D - 1.0D;
                    double horizontalDirection = Math.sqrt(Math.max(0.0D, 1.0D - verticalDirection * verticalDirection));
                    double burstWave = Math.max(0.0D,
                            Math.sin(time * (0.028D + random01(particleSeed ^ 0x94D049BB133111EBL) * 0.05D)
                                    + particlePhase * 3.0D));
                    double burst = 0.92D + 0.16D * Math.pow(burstWave, 6.0D);
                    double outward = lifeCycle * (0.018D + random01(particleSeed + 0x369DEA0F31A53F85L) * 0.045D);

                    int red = 255;
                    int green;
                    int blue;
                    double distance;
                    double particleRadius;
                    double baseAlpha;
                    if (particle < BRIGHT_CORONA_PARTICLES) {
                        green = 253;
                        blue = 232;
                        distance = 0.038D + random * 0.055D + outward;
                        particleRadius = 0.0055D + random * 0.0035D;
                        baseAlpha = 0.92D;
                    } else if (particle < BRIGHT_CORONA_PARTICLES + MEDIUM_CORONA_PARTICLES) {
                        green = 220;
                        blue = 126;
                        distance = 0.078D + random * 0.095D + outward;
                        particleRadius = 0.004D + random * 0.003D;
                        baseAlpha = 0.64D;
                    } else {
                        green = 174;
                        blue = 48;
                        distance = 0.13D + random * 0.14D + outward;
                        particleRadius = 0.0025D + random * 0.0025D;
                        baseAlpha = 0.34D;
                    }

                    distance *= burst;
                    double sparkX = horizontalDirection * Math.cos(orbit) * distance;
                    double sparkY = verticalDirection * distance
                            + Math.sin(time * (0.035D + random * 0.04D) + particlePhase * 1.9D) * 0.018D
                            + lifeCycle * (0.004D + random01(particleSeed ^ 0xDB4F0B9175AE2165L) * 0.01D);
                    double sparkZ = horizontalDirection * Math.sin(orbit) * distance;
                    double scintillation = 0.58D + 0.42D * (0.5D + 0.5D * Math.sin(
                            time * (0.12D + random * 0.18D) + particlePhase * 2.7D));
                    double particleAlpha = alpha * baseAlpha * Math.pow(lifeFade, 0.55D)
                            * (0.58D + 0.42D * scintillation);

                    poseStack.pushPose();
                    poseStack.translate(sparkX, sparkY, sparkZ);
                    renderSphere(consumer, poseStack, PARTICLE_SPHERE, particleRadius, red, green, blue,
                            particleAlpha, phaseU, false, shaderPackCompatible);
                    poseStack.popPose();
                    coronaParticles++;
                }

                poseStack.popPose();
                rendered++;
            }
        } finally {
            poseStack.popPose();
            buffers.endBatch(renderType);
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
                // The standard entity shader pass consumes quads; duplicate the final vertex for this triangle.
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

    private static long seed(TrailInterpolator.RenderPoint point, int index) {
        long seed = Double.doubleToLongBits(point.x());
        seed = seed * 31L + Double.doubleToLongBits(point.y());
        seed = seed * 31L + Double.doubleToLongBits(point.z());
        return seed ^ ((long) index * 0x9E3779B97F4A7C15L);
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

    private static double fraction(double value) {
        return value - Math.floor(value);
    }

    private static double clamp(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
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
