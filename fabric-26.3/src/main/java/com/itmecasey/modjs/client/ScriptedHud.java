package com.itmecasey.modjs.client;

import com.itmecasey.modjs.event.EventGroups;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;

/** Client-only adapter for ClientEvents.hud; absent handlers cost no script calls. */
public final class ScriptedHud {
    private ScriptedHud() {}

    public static void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("modjs", "script_hud"), (graphics, delta) -> draw(graphics));
    }

    private static void draw(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.gui.hud.isHidden()) return;
        boolean immediate = EventGroups.CLIENT.hasHandlers("hud");
        if (!immediate && !com.itmecasey.modjs.client.overlay.Overlay.any("hud")) return;
        HudEventJS event = new HudEventJS(graphics.guiWidth(), graphics.guiHeight());
        if (immediate) {
            EventGroups.CLIENT.post("hud", event);
            if (event.isCancelled()) return;
        }
        for (HudEventJS.Rectangle rectangle : event.rectangles()) {
            graphics.fill(rectangle.x(), rectangle.y(), rectangle.x() + rectangle.width(), rectangle.y() + rectangle.height(), rectangle.color());
        }
        for (HudEventJS.Label label : event.labels()) {
            graphics.text(mc.font, label.text(), label.x(), label.y(), label.color(), true);
        }
        com.itmecasey.modjs.client.overlay.OverlayRenderer.draw(new GuiOverlayCanvas(graphics), "hud");
    }
}
