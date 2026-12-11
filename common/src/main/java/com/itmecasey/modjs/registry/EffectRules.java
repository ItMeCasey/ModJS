package com.itmecasey.modjs.registry;

import java.util.List;
import java.util.regex.Pattern;

/**
 * The pure rules behind {@code StartupEvents.registry('mob_effect' | 'potion', ...)}: allowed words, id normalizing and the names a
 * potion gets. No Minecraft classes, so every module shares it and the unit tests cover it.
 */
public final class EffectRules {
    public static final List<String> CATEGORIES = List.of("beneficial", "harmful", "neutral");
    public static final List<String> OPERATIONS = List.of("add", "multiply_base", "multiply_total");
    /** The longest effect duration a script may give, in ticks (a bit over 27 days); -1 means infinite. */
    public static final int MAX_DURATION = Integer.MAX_VALUE / 2;

    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    private EffectRules() {
    }

    /** The names of the four items a potion shows up as. */
    public record Forms(String potion, String splash, String lingering, String arrow) {
    }

    public static String category(String raw) {
        String value = raw == null ? "" : raw.trim().toLowerCase(java.util.Locale.ROOT);
        if (!CATEGORIES.contains(value)) {
            throw new IllegalArgumentException("The category of an effect is one of " + CATEGORIES + ", got '" + raw + "'");
        }
        return value;
    }

    public static String operation(String raw) {
        String value = raw == null ? "" : raw.trim().toLowerCase(java.util.Locale.ROOT);
        if (!OPERATIONS.contains(value)) {
            throw new IllegalArgumentException("The operation of an attribute change is one of " + OPERATIONS + ", got '" + raw + "'");
        }
        return value;
    }

    /** {@code "speed"} becomes {@code "minecraft:speed"}; {@code "mypack:frost"} stays. Throws for anything that is not an id. */
    public static String resourceId(String raw, String what) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("A " + what + " id cannot be empty");
        }
        String id = raw.trim();
        if (id.startsWith("#")) {
            throw new IllegalArgumentException("A " + what + " id cannot be a tag: '" + raw + "'");
        }
        if (!id.contains(":")) {
            id = "minecraft:" + id;
        }
        if (!ID.matcher(id).matches() || id.indexOf(':') != id.lastIndexOf(':')) {
            throw new IllegalArgumentException("Not a valid " + what + " id: '" + raw + "' (use for example minecraft:speed)");
        }
        return id;
    }

    /** Ticks, or -1 for infinite. */
    public static int duration(int ticks) {
        if (ticks != -1 && (ticks < 1 || ticks > MAX_DURATION)) {
            throw new IllegalArgumentException("The duration is 1 or more ticks (or -1 for infinite), got " + ticks);
        }
        return ticks;
    }

    public static int amplifier(int amplifier) {
        if (amplifier < 0 || amplifier > 255) {
            throw new IllegalArgumentException("The amplifier is 0 to 255 (0 is level I), got " + amplifier);
        }
        return amplifier;
    }

    public static int tickInterval(int interval) {
        if (interval < 1) {
            throw new IllegalArgumentException("onTick runs every N ticks with N 1 or more, got " + interval);
        }
        return interval;
    }

    /** The id of the attribute modifier an effect puts on an attribute: {@code mypack:effect.frost.movement_speed}. */
    public static String modifierId(String namespace, String path, String attribute) {
        String attributePath = attribute.substring(attribute.indexOf(':') + 1).replace('/', '.');
        return namespace + ":effect." + path.replace('/', '.') + "." + attributePath;
    }

    /**
     * The name a potion registers under (the game builds {@code item.minecraft.potion.effect.<name>} from it). It carries the namespace
     * so a script potion cannot take the name of a vanilla one.
     */
    public static String potionName(String namespace, String path) {
        return namespace + "." + path.replace('/', '.');
    }

    /** {@code "Potion of Frost"} gives the usual vanilla names for the splash and lingering potions and the tipped arrow. */
    public static Forms potionForms(String displayName) {
        if (displayName.startsWith("Potion of ")) {
            String rest = displayName.substring("Potion of ".length());
            return new Forms(displayName, "Splash Potion of " + rest, "Lingering Potion of " + rest, "Arrow of " + rest);
        }
        return new Forms(displayName, "Splash " + displayName, "Lingering " + displayName, "Arrow of " + displayName);
    }

    /** A default effect icon tint when a script gives none. */
    public static int normalizeColor(int color) {
        return color & 0xFFFFFF;
    }
}
