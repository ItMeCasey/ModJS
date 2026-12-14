package com.itmecasey.modjs.client;

import com.itmecasey.modjs.client.overlay.WorldOutlines;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws {@code Overlay.outline(...)} boxes around any block, from the level renderer's particle stage. Boxes that should show through
 * walls are drawn first with the depth test off; everything else keeps the depth test.
 */
@Mod.EventBusSubscriber(modid = "modjs", value = Dist.CLIENT)
public final class OutlineHook {
    private OutlineHook() {
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !WorldOutlines.any()) {
            return;
        }
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        List<double[]> seen = new ArrayList<>();
        List<double[]> front = new ArrayList<>();
        WorldOutlines.draw(new WorldOutlines.Canvas() {
            @Override
            public void box(double x0, double y0, double z0, double x1, double y1, double z1, int line, float width, int fill, boolean through) {
                (through ? seen : front).add(new double[] {0, x0 - cam.x, y0 - cam.y, z0 - cam.z, x1 - cam.x, y1 - cam.y, z1 - cam.z, line, fill});
            }

            @Override
            public void segment(double x0, double y0, double z0, double x1, double y1, double z1, int line, float width, boolean through) {
                (through ? seen : front).add(new double[] {1, x0 - cam.x, y0 - cam.y, z0 - cam.z, x1 - cam.x, y1 - cam.y, z1 - cam.z, line, 0});
            }

            @Override
            public void markerStroke(double x0, double y0, double z0, double x1, double y1, double z1,
                                     int line, boolean through) {
                (through ? seen : front).add(new double[] {2, x0 - cam.x, y0 - cam.y, z0 - cam.z, x1 - cam.x, y1 - cam.y, z1 - cam.z, line, 0});
            }
        }, cam.x, cam.y, cam.z);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack stack = event.getPoseStack();
        if (!seen.isEmpty()) {
            RenderSystem.disableDepthTest();
            submit(stack, buffers, seen);
            RenderSystem.enableDepthTest();
        }
        submit(stack, buffers, front);
    }

    private static void submit(PoseStack stack, MultiBufferSource.BufferSource buffers, List<double[]> boxes) {
        if (boxes.isEmpty()) {
            return;
        }
        VertexConsumer fills = buffers.getBuffer(RenderType.debugFilledBox());
        for (double[] b : boxes) {
            int fill = (int) b[8];
            if (b[0] == 0 && (fill >>> 24) != 0) {
                LevelRenderer.addChainedFilledBoxVertices(stack, fills, b[1], b[2], b[3], b[4], b[5], b[6],
                    ((fill >> 16) & 0xFF) / 255.0f, ((fill >> 8) & 0xFF) / 255.0f, (fill & 0xFF) / 255.0f, ((fill >>> 24) & 0xFF) / 255.0f);
            }
        }
        buffers.endBatch(RenderType.debugFilledBox());
        for (double[] b : boxes) {
            int line = (int) b[7];
            if ((line >>> 24) != 0) {
                VertexConsumer lines = buffers.getBuffer(b[0] == 2 ? MarkerLines.TYPE : RenderType.lines());
                if (b[0] == 0) {
                    LevelRenderer.renderLineBox(stack, lines, b[1], b[2], b[3], b[4], b[5], b[6],
                        ((line >> 16) & 0xFF) / 255.0f, ((line >> 8) & 0xFF) / 255.0f, (line & 0xFF) / 255.0f, ((line >>> 24) & 0xFF) / 255.0f);
                } else {
                    float dx = (float) (b[4] - b[1]);
                    float dy = (float) (b[5] - b[2]);
                    float dz = (float) (b[6] - b[3]);
                    float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (length == 0) continue;
                    float nx = dx / length;
                    float ny = dy / length;
                    float nz = dz / length;
                    PoseStack.Pose pose = stack.last();
                    lines.vertex(pose.pose(), (float) b[1], (float) b[2], (float) b[3])
                        .color(((line >> 16) & 0xFF), ((line >> 8) & 0xFF), (line & 0xFF), ((line >>> 24) & 0xFF))
                        .normal(pose.normal(), nx, ny, nz).endVertex();
                    lines.vertex(pose.pose(), (float) b[4], (float) b[5], (float) b[6])
                        .color(((line >> 16) & 0xFF), ((line >> 8) & 0xFF), (line & 0xFF), ((line >>> 24) & 0xFF))
                        .normal(pose.normal(), nx, ny, nz).endVertex();
                }
            }
        }
        buffers.endBatch(RenderType.lines());
        buffers.endBatch(MarkerLines.TYPE);
    }
}
