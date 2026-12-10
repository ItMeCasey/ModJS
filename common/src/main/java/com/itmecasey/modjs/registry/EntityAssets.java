package com.itmecasey.modjs.registry;

import com.itmecasey.modjs.pack.GeneratedData;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** Placeholder pictures for scripted entities: a plain skin when the pack has none, and a spawn egg picture for newer Minecraft versions. */
final class EntityAssets {
    private EntityAssets() {
    }

    private static byte[] png(BufferedImage image) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            javax.imageio.ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** A plain skin of one color with a slightly lighter checker, so the model's parts are visible. */
    static byte[] placeholderSkin(String model, int rgb) {
        return placeholderSkin(model, rgb, 64, model.equals("pig") ? 32 : 64);
    }

    static byte[] placeholderSkin(String model, int rgb, int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                boolean light = ((x / 4) + (y / 4)) % 2 == 0;
                image.setRGB(x, y, 0xFF000000 | (light ? lighten(rgb) : rgb));
            }
        }
        return png(image);
    }

    private static int lighten(int rgb) {
        int r = Math.min(255, ((rgb >> 16) & 0xFF) + 18);
        int g = Math.min(255, ((rgb >> 8) & 0xFF) + 18);
        int b = Math.min(255, (rgb & 0xFF) + 18);
        return (r << 16) | (g << 8) | b;
    }

    /** A 16x16 spawn egg: an oval in the primary color with spots in the secondary color. */
    static byte[] spawnEgg(int primary, int secondary) {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                // an egg: narrower at the top
                double cx = 7.5;
                double cy = 8.5;
                double rx = y < 8 ? 4.5 - (8 - y) * 0.18 : 5.5;
                double ry = 7.0;
                double dx = (x - cx) / rx;
                double dy = (y - cy) / ry;
                if (dx * dx + dy * dy <= 1.0) {
                    boolean spot = ((x * 7 + y * 13) % 9) < 2 && y > 3;
                    image.setRGB(x, y, 0xFF000000 | (spot ? secondary : primary));
                }
            }
        }
        return png(image);
    }

    static void writeSkin(GeneratedData data, EntityBuilderJS entity, int width, int height) {
        String id = entity.textureId();
        int colon = id.indexOf(':');
        String namespace = id.substring(0, colon);
        String path = id.substring(colon + 1);
        if (!data.has(namespace, path)) {
            data.putBytes(namespace, path, placeholderSkin(entity.model(), entity.eggPrimary(), width, height));
        }
    }
}
