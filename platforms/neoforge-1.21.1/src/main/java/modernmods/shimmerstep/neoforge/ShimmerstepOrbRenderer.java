package modernmods.Shimmerstep.neoforge;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import modernmods.Shimmerstep.core.TrailInterpolator;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.List;

/** Procedural world-space orb renderer; the main breadcrumb never uses a billboard particle. */
final class ShimmerstepOrbRenderer {
    private static final double TWO_PI = Math.PI * 2.0D;
    private static final double RENDER_DISTANCE = 24.0D;
    private static final double CORE_RADIUS = 0.075D;
    private static final int MAX_ORBS_PER_FRAME = 48;
    private static final int MAX_SECONDARY_SPARKS_PER_FRAME = 8;
    private static final double SECONDARY_WINDOW = 0.12D;
    private static final int SPHERE_SEGMENTS = 12;
    private static final int SPHERE_RINGS = 8;
    private static final UnitSphereMesh SPHERE = UnitSphereMesh.create();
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

    private ShimmerstepOrbRenderer() {
    }

    static void setShader(ShaderInstance shaderInstance) {
        shader = shaderInstance;
    }

    static void render(List<TrailInterpolator.RenderPoint> points, RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (shader == null || minecraft.level == null || minecraft.player == null) {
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
        VertexConsumer consumer = buffers.getBuffer(ORB_RENDER_TYPE);
        PoseStack poseStack = event.getPoseStack();
        int rendered = 0;
        int secondarySparks = 0;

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
                double coreAlpha = alpha * (0.86D + 0.14D * pulse);
                double radius = CORE_RADIUS * size * ageScale;
                float phaseU = (float) (phase / TWO_PI);

                poseStack.pushPose();
                poseStack.translate(x, y, z);
                renderSphere(consumer, poseStack, radius * 3.6D, 255, 165, 42, alpha * 0.018D, phaseU);
                renderSphere(consumer, poseStack, radius * 2.7D, 255, 190, 64, alpha * 0.032D, phaseU);
                renderSphere(consumer, poseStack, radius * 1.9D, 255, 214, 98, alpha * 0.055D, phaseU);
                renderSphere(consumer, poseStack, radius * 1.35D, 255, 232, 155, alpha * 0.10D, phaseU);
                renderSphere(consumer, poseStack, radius, 255, 238, 188, coreAlpha, phaseU);

                if (secondarySparks < MAX_SECONDARY_SPARKS_PER_FRAME && point.alpha() > 0.18D) {
                    double cycle = time * (0.055D + shimmerFrequency * 0.08D) + phase * 0.5D;
                    cycle -= Math.floor(cycle);
                    double sparkWindow = SECONDARY_WINDOW * (0.30D + point.alpha() * 0.70D);
                    if (cycle < sparkWindow) {
                        double progress = cycle / sparkWindow;
                        double angle = phase * 1.37D;
                        double distance = 0.08D + progress * 0.22D;
                        double sparkX = Math.cos(angle) * distance + point.directionX() * progress * 0.14D;
                        double sparkY = Math.sin(angle * 1.7D) * distance + point.directionY() * progress * 0.14D;
                        double sparkZ = Math.sin(angle) * distance + point.directionZ() * progress * 0.14D;
                        poseStack.pushPose();
                        poseStack.translate(sparkX, sparkY, sparkZ);
                        renderSphere(consumer, poseStack, 0.018D * (1.0D - progress * 0.45D), 255, 246, 210,
                                alpha * (1.0D - progress) * 0.72D, phaseU);
                        poseStack.popPose();
                        secondarySparks++;
                    }
                }

                poseStack.popPose();
                rendered++;
            }
        } finally {
            poseStack.popPose();
            buffers.endBatch(ORB_RENDER_TYPE);
        }
    }

    private static void renderSphere(VertexConsumer consumer, PoseStack poseStack, double radius,
                                     int red, int green, int blue, double alpha, float phase) {
        int vertexAlpha = (int) (clamp(alpha) * 255.0D);
        if (vertexAlpha <= 0) {
            return;
        }

        Matrix4f matrix = poseStack.last().pose();
        for (int i = 0; i < SPHERE.indices().length; i += 3) {
            emitVertex(consumer, matrix, SPHERE, SPHERE.indices()[i], radius, red, green, blue, vertexAlpha, phase);
            emitVertex(consumer, matrix, SPHERE, SPHERE.indices()[i + 1], radius, red, green, blue, vertexAlpha, phase);
            emitVertex(consumer, matrix, SPHERE, SPHERE.indices()[i + 2], radius, red, green, blue, vertexAlpha, phase);
        }
    }

    private static void emitVertex(VertexConsumer consumer, Matrix4f matrix, UnitSphereMesh sphere, int index,
                                   double radius, int red, int green, int blue, int alpha, float phase) {
        float[] vertices = sphere.vertices();
        int offset = index * 3;
        consumer.addVertex(matrix,
                        (float) (vertices[offset] * radius),
                        (float) (vertices[offset + 1] * radius),
                        (float) (vertices[offset + 2] * radius))
                .setUv(phase, 0.0F)
                .setColor(red, green, blue, alpha)
                .setNormal(vertices[offset], vertices[offset + 1], vertices[offset + 2]);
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

    private static double clamp(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    private record UnitSphereMesh(float[] vertices, int[] indices) {
        private static UnitSphereMesh create() {
            int vertexCount = (SPHERE_RINGS + 1) * SPHERE_SEGMENTS;
            float[] vertices = new float[vertexCount * 3];
            for (int ring = 0; ring <= SPHERE_RINGS; ring++) {
                double theta = Math.PI * ring / SPHERE_RINGS;
                double y = Math.cos(theta);
                double ringRadius = Math.sin(theta);
                for (int segment = 0; segment < SPHERE_SEGMENTS; segment++) {
                    double phi = TWO_PI * segment / SPHERE_SEGMENTS;
                    int offset = (ring * SPHERE_SEGMENTS + segment) * 3;
                    vertices[offset] = (float) (ringRadius * Math.cos(phi));
                    vertices[offset + 1] = (float) y;
                    vertices[offset + 2] = (float) (ringRadius * Math.sin(phi));
                }
            }

            int[] indices = new int[SPHERE_RINGS * SPHERE_SEGMENTS * 6];
            int index = 0;
            for (int ring = 0; ring < SPHERE_RINGS; ring++) {
                for (int segment = 0; segment < SPHERE_SEGMENTS; segment++) {
                    int nextSegment = (segment + 1) % SPHERE_SEGMENTS;
                    int top = ring * SPHERE_SEGMENTS + segment;
                    int topNext = ring * SPHERE_SEGMENTS + nextSegment;
                    int bottom = (ring + 1) * SPHERE_SEGMENTS + segment;
                    int bottomNext = (ring + 1) * SPHERE_SEGMENTS + nextSegment;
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
