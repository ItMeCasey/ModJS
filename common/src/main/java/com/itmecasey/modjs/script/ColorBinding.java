package com.itmecasey.modjs.script;

import java.util.Locale;
import java.util.Map;

/**
 * Color parsing and manipulation helper exposed to scripts as the {@code Color} global.
 * Accepts {@code #RGB}, {@code #RRGGBB}, {@code #AARRGGBB}, {@code 0xRRGGBB}, {@code 0xAARRGGBB},
 * named CSS/Minecraft colors, or integer values.
 */
public final class ColorBinding {
    private static final Map<String, Integer> NAMED = Map.ofEntries(
        Map.entry("black", 0xFF000000),
        Map.entry("dark_blue", 0xFF0000AA),
        Map.entry("dark_green", 0xFF00AA00),
        Map.entry("dark_aqua", 0xFF00AAAA),
        Map.entry("dark_red", 0xFFAA0000),
        Map.entry("dark_purple", 0xFFAA00AA),
        Map.entry("gold", 0xFFFFAA00),
        Map.entry("gray", 0xFFAAAAAA),
        Map.entry("grey", 0xFFAAAAAA),
        Map.entry("dark_gray", 0xFF555555),
        Map.entry("dark_grey", 0xFF555555),
        Map.entry("blue", 0xFF5555FF),
        Map.entry("green", 0xFF55FF55),
        Map.entry("aqua", 0xFF55FFFF),
        Map.entry("red", 0xFFFF5555),
        Map.entry("light_purple", 0xFFFF55FF),
        Map.entry("yellow", 0xFFFFFF55),
        Map.entry("white", 0xFFFFFFFF),
        Map.entry("orange", 0xFFFFA500),
        Map.entry("purple", 0xFF800080),
        Map.entry("pink", 0xFFFFC0CB),
        Map.entry("cyan", 0xFF00FFFF),
        Map.entry("magenta", 0xFFFF00FF),
        Map.entry("lime", 0xFF00FF00),
        Map.entry("brown", 0xFF8B4513),
        Map.entry("transparent", 0x00000000)
    );

    /** Parses a color string or number into a packed ARGB int (alpha defaults to 0xFF when omitted). */
    public int of(Object value) {
        if (value instanceof Number num) {
            int raw = num.intValue();
            return (raw & 0xFF000000) == 0 && raw >= 0 && raw <= 0xFFFFFF ? (0xFF000000 | raw) : raw;
        }
        String text = String.valueOf(value).trim().toLowerCase(Locale.ROOT);
        Integer named = NAMED.get(text);
        if (named != null) {
            return named;
        }
        String hex = text;
        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        } else if (hex.startsWith("0x")) {
            hex = hex.substring(2);
        }
        if (hex.length() == 3) {
            hex = "" + hex.charAt(0) + hex.charAt(0) + hex.charAt(1) + hex.charAt(1) + hex.charAt(2) + hex.charAt(2);
        }
        if (hex.length() == 6) {
            return 0xFF000000 | Integer.parseUnsignedInt(hex, 16);
        }
        if (hex.length() == 8) {
            return Integer.parseUnsignedInt(hex, 16);
        }
        throw new IllegalArgumentException("Invalid color: " + value);
    }

    /** Returns an RGB int (no alpha byte). */
    public int rgb(int r, int g, int b) {
        return (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    /** Returns an ARGB int. */
    public int argb(int a, int r, int g, int b) {
        return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    /** Returns a copy of the given color with the alpha channel replaced (0..255). */
    public int withAlpha(Object value, int alpha) {
        return (clamp(alpha) << 24) | (of(value) & 0x00FFFFFF);
    }

    /** Returns the uppercase {@code #RRGGBB} hex string for a color. */
    public String hex(Object value) {
        return String.format(Locale.ROOT, "#%06X", of(value) & 0x00FFFFFF);
    }

    /** Returns the uppercase {@code #AARRGGBB} hex string for a color. */
    public String hexAlpha(Object value) {
        return String.format(Locale.ROOT, "#%08X", of(value));
    }

    /** Linearly blends two colors by {@code t} in {@code [0, 1]}. */
    public int lerp(Object from, Object to, double t) {
        double k = Math.max(0.0, Math.min(1.0, t));
        int a = of(from);
        int b = of(to);
        int aa = (int) Math.round(((a >>> 24) & 0xFF) + (((b >>> 24) & 0xFF) - ((a >>> 24) & 0xFF)) * k);
        int rr = (int) Math.round(((a >>> 16) & 0xFF) + (((b >>> 16) & 0xFF) - ((a >>> 16) & 0xFF)) * k);
        int gg = (int) Math.round(((a >>> 8) & 0xFF) + (((b >>> 8) & 0xFF) - ((a >>> 8) & 0xFF)) * k);
        int bb = (int) Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * k);
        return argb(aa, rr, gg, bb);
    }

    private static int clamp(int channel) {
        return Math.max(0, Math.min(255, channel));
    }
}
