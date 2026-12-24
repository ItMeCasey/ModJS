package com.itmecasey.modjs.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.modjs.ResourceIds;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import java.io.BufferedReader;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * A button drawn from three sprites: idle, hover and pressed (the game's own buttons have no pressed look). A sprite is a nine-slice picture
 * at {@code textures/gui/sprites/<path>.png}, named like {@code mypack:widget/button}; its border comes from the picture's
 * {@code .png.mcmeta} ({@code gui.scaling.border}), and without one the whole picture is stretched. The button is pressed while the mouse is
 * down on it and does its action when the mouse is let go over it; the label moves down a pixel while it is pressed.
 * <p>This Minecraft version has no sprite atlas for the GUI, so the sprite files are read as plain textures and cut into nine slices here.
 */
public final class SpriteButton extends AbstractWidget {
    /** A loaded sprite: its texture, size and border widths (left, top, right, bottom; all 0 means stretch). */
    private record Sprite(ResourceLocation texture, int width, int height, int left, int top, int right, int bottom) {
    }

    private static final Map<ResourceLocation, Sprite> SPRITES = new HashMap<>();

    private final Runnable onPress;
    private final ResourceLocation idle;
    private final ResourceLocation hover;
    private final ResourceLocation pressed;
    private boolean down;

    public SpriteButton(int x, int y, int width, int height, Component label, Runnable onPress, ResourceLocation idle, ResourceLocation hover, ResourceLocation pressed) {
        super(x, y, width, height, label);
        this.onPress = onPress;
        this.idle = idle;
        this.hover = hover;
        this.pressed = pressed;
    }

    /** The state being drawn: 0 idle, 1 hover (or keyboard focus), 2 pressed. */
    public int state() {
        return !active ? 0 : down ? 2 : isHoveredOrFocused() ? 1 : 0;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int state = state();
        drawSprite(graphics, state == 2 ? pressed : state == 1 ? hover : idle, getX(), getY(), getWidth(), getHeight());
        int color = !active ? 0xFF707080 : state == 2 ? 0xFFB4BCCE : state == 1 ? 0xFFFFFFFF : 0xFFE0E6F0;
        int textY = getY() + (getHeight() - 8) / 2 + (state == 2 ? 1 : 0);
        graphics.drawCenteredString(Minecraft.getInstance().font, getMessage(), getX() + getWidth() / 2, textY, color);
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        down = true;
    }

    @Override
    public void onRelease(double mouseX, double mouseY) {
        boolean fire = down && isMouseOver(mouseX, mouseY);
        down = false;
        if (fire) {
            // no sound here: the game already played it when the button was pressed
            onPress.run();
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (active && visible && (keyCode == 257 || keyCode == 335 || keyCode == 32)) {
            playDownSound(Minecraft.getInstance().getSoundManager());
            onPress.run();
            return true;
        }
        return false;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }

    private static void drawSprite(GuiGraphics g, ResourceLocation id, int x, int y, int w, int h) {
        Sprite s = SPRITES.computeIfAbsent(id, SpriteButton::load);
        int tw = s.width();
        int th = s.height();
        int l = Math.min(s.left(), w / 2);
        int r = Math.min(s.right(), w - l);
        int t = Math.min(s.top(), h / 2);
        int b = Math.min(s.bottom(), h - t);
        ResourceLocation tex = s.texture();
        if (l + r + t + b == 0) {
            g.blit(tex, x, y, w, h, 0, 0, tw, th, tw, th);
            return;
        }
        int sl = s.left();
        int sr = s.right();
        int st = s.top();
        int sb = s.bottom();
        int midW = w - l - r;
        int midH = h - t - b;
        int srcMidW = tw - sl - sr;
        int srcMidH = th - st - sb;
        // corners
        g.blit(tex, x, y, l, t, 0, 0, l, t, tw, th);
        g.blit(tex, x + w - r, y, r, t, tw - r, 0, r, t, tw, th);
        g.blit(tex, x, y + h - b, l, b, 0, th - b, l, b, tw, th);
        g.blit(tex, x + w - r, y + h - b, r, b, tw - r, th - b, r, b, tw, th);
        // edges and middle, stretched
        if (midW > 0 && srcMidW > 0) {
            g.blit(tex, x + l, y, midW, t, sl, 0, srcMidW, t, tw, th);
            g.blit(tex, x + l, y + h - b, midW, b, sl, th - b, srcMidW, b, tw, th);
        }
        if (midH > 0 && srcMidH > 0) {
            g.blit(tex, x, y + t, l, midH, 0, st, l, srcMidH, tw, th);
            g.blit(tex, x + w - r, y + t, r, midH, tw - r, st, r, srcMidH, tw, th);
        }
        if (midW > 0 && midH > 0 && srcMidW > 0 && srcMidH > 0) {
            g.blit(tex, x + l, y + t, midW, midH, sl, st, srcMidW, srcMidH, tw, th);
        }
    }

    private static Sprite load(ResourceLocation id) {
        ResourceLocation file = ResourceIds.of(id.getNamespace(), "textures/gui/sprites/" + id.getPath() + ".png");
        int width = 16;
        int height = 16;
        int[] border = {0, 0, 0, 0};
        try {
            var manager = Minecraft.getInstance().getResourceManager();
            Resource resource = manager.getResource(file).orElse(null);
            if (resource != null) {
                try (InputStream in = resource.open(); NativeImage image = NativeImage.read(in)) {
                    width = image.getWidth();
                    height = image.getHeight();
                }
                ResourceLocation metaFile = ResourceIds.of(file.getNamespace(), file.getPath() + ".mcmeta");
                Resource meta = manager.getResource(metaFile).orElse(null);
                if (meta != null) {
                    try (BufferedReader reader = meta.openAsReader()) {
                        JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                        JsonObject scaling = root.has("gui") ? root.getAsJsonObject("gui").getAsJsonObject("scaling") : null;
                        if (scaling != null && scaling.has("border")) {
                            JsonElement e = scaling.get("border");
                            if (e.isJsonObject()) {
                                JsonObject o = e.getAsJsonObject();
                                border = new int[] {o.get("left").getAsInt(), o.get("top").getAsInt(), o.get("right").getAsInt(), o.get("bottom").getAsInt()};
                            } else {
                                int n = e.getAsInt();
                                border = new int[] {n, n, n, n};
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            // a missing or unreadable sprite draws as a stretched texture; the game logs the missing texture itself
        }
        return new Sprite(file, width, height, border[0], border[1], border[2], border[3]);
    }
}
