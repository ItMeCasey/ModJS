package com.itmecasey.modjs.client;

import com.itmecasey.modjs.client.overlay.WorldOutlines;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;

/** Submits scripted outlines alongside the level geometry. */
public final class OutlineHook {
    private OutlineHook() {}

    public static void submit(PoseStack stack, SubmitNodeCollector collector, Vec3 camera) {
        if (!WorldOutlines.any()) {
            return;
        }
        WorldOutlines.draw(new WorldOutlines.Canvas() {
            @Override
            public void box(double x0, double y0, double z0, double x1, double y1, double z1,
                            int line, float width, int fill, boolean through) {
                OutlineBoxes.box(stack, collector, camera, x0, y0, z0, x1, y1, z1, line, width, fill);
            }

            @Override
            public void segment(double x0, double y0, double z0, double x1, double y1, double z1,
                                int line, float width, boolean through) {
                OutlineBoxes.segment(stack, collector, camera, x0, y0, z0, x1, y1, z1, line, width);
            }
        }, camera.x, camera.y, camera.z);
    }
}
