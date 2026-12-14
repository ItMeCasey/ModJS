package com.itmecasey.modjs.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.RenderType;

/** Keeps the vanilla line state, but sets a two-pixel width for ground markers. */
final class MarkerLines extends RenderType {
    static final RenderType TYPE = new MarkerLines(RenderType.lines());

    private MarkerLines(RenderType lines) {
        super("modjs_marker_lines", lines.format(), lines.mode(), lines.bufferSize(), false, false, () -> {
            lines.setupRenderState();
            RenderSystem.lineWidth(2.0f);
        }, () -> {
            lines.clearRenderState();
            RenderSystem.lineWidth(1.0f);
        });
    }
}
