package com.itmecasey.modjs.registry;

import java.util.List;
import java.util.Locale;

/**
 * The pure rules behind {@code StartupEvents.registry('sound_event' | 'particle_type' | 'damage_type' | 'enchantment', ...)}: allowed words
 * and value ranges. No Minecraft classes, so every module shares it and the unit tests cover it.
 */
public final class ContentRules {
    public static final List<String> DAMAGE_SCALING = List.of("never", "when_caused_by_living_non_player", "always");
    public static final List<String> DAMAGE_EFFECTS = List.of("hurt", "thorns", "drowning", "burning", "poking", "freezing");
    public static final List<String> SLOT_GROUPS = List.of("any", "mainhand", "offhand", "hand", "feet", "legs", "chest", "head", "armor", "body", "saddle");
    /** The attribute operations an enchantment (and any 1.20.5 and newer data) writes. */
    public static final List<String> OPERATIONS = List.of("add", "multiply_base", "multiply_total");

    private ContentRules() {
    }

    private static String word(String raw, List<String> allowed, String what) {
        String value = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        if (!allowed.contains(value)) {
            throw new IllegalArgumentException("The " + what + " is one of " + allowed + ", got '" + raw + "'");
        }
        return value;
    }

    public static String scaling(String raw) {
        return word(raw, DAMAGE_SCALING, "scaling of a damage type");
    }

    public static String damageEffects(String raw) {
        return word(raw, DAMAGE_EFFECTS, "effects of a damage type");
    }

    public static String slotGroup(String raw) {
        return word(raw, SLOT_GROUPS, "slot of an enchantment");
    }

    /** The game's data name of an attribute operation: {@code add} gives {@code add_value}. */
    public static String dataOperation(String raw) {
        return switch (word(raw, OPERATIONS, "operation of an attribute change")) {
            case "multiply_base" -> "add_multiplied_base";
            case "multiply_total" -> "add_multiplied_total";
            default -> "add_value";
        };
    }

    /** A finite number, so it is safe to write into JSON. */
    public static double finite(double value, String what) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new IllegalArgumentException("The " + what + " must be a number");
        }
        return value;
    }

    public static float range(double value, double min, double max, String what) {
        finite(value, what);
        if (value < min || value > max) {
            throw new IllegalArgumentException("The " + what + " is " + min + " to " + max + ", got " + value);
        }
        return (float) value;
    }

    public static int intRange(int value, int min, int max, String what) {
        if (value < min || value > max) {
            throw new IllegalArgumentException("The " + what + " is " + min + " to " + max + ", got " + value);
        }
        return value;
    }

    /** A sound file name from {@code variants}: {@code chime_2} stays in the sound's namespace, {@code mypack:chime_2} names another one. */
    public static String soundFile(String raw, String namespace) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("A sound file name cannot be empty");
        }
        String value = raw.trim();
        if (value.endsWith(".ogg")) {
            value = value.substring(0, value.length() - 4);
        }
        RegistryNames.Id id = RegistryNames.parse(value, namespace);
        return id.full();
    }
}
