package com.itmecasey.modjs.registry;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** The icon an effect gets in the inventory and on the HUD when the pack has no {@code textures/mob_effect/<id>.png} for it. */
final class EffectAssets {
    private EffectAssets() {
    }

    /** A round 18x18 badge in the effect's color. */
    static byte[] defaultIcon(int rgb) {
        BufferedImage image = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        Color base = new Color(rgb & 0xFFFFFF);
        Color light = base.brighter();
        Color dark = base.darker().darker();
        for (int y = 0; y < 18; y++) {
            for (int x = 0; x < 18; x++) {
                double dx = x - 8.5;
                double dy = y - 8.5;
                double distance = Math.sqrt(dx * dx + dy * dy);
                if (distance > 8.2) {
                    continue;
                }
                Color pixel = distance > 6.8 ? dark : (dx + dy < -3 ? light : base);
                image.setRGB(x, y, pixel.getRGB());
            }
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            javax.imageio.ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
