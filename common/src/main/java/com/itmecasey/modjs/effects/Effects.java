package com.itmecasey.modjs.effects;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Builds the vanilla commands behind {@code Utils.playSound}, {@code Utils.spawnParticles} and the advancement helpers. Using the
 * game's own commands keeps these identical on every Minecraft version and loader; every value is checked first, so a script cannot
 * turn an argument into a second command.
 */
public final class Effects {
    private static final Pattern RESOURCE = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+|[a-z0-9_./-]+");
    private static final Pattern PLAYER = Pattern.compile("[A-Za-z0-9_-]{1,36}");
    public static final Set<String> SOUND_SOURCES =
        Set.of("master", "music", "record", "weather", "block", "hostile", "neutral", "player", "ambient", "voice");

    private Effects() {
    }

    private static String number(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new IllegalArgumentException("Expected a number, got " + value);
        }
        String text = String.format(Locale.ROOT, "%.4f", value);
        text = text.contains(".") ? text.replaceAll("0+$", "").replaceAll("\\.$", "") : text;
        return text.equals("-0") ? "0" : text;
    }

    private static String resource(String id, String what) {
        if (id == null || !RESOURCE.matcher(id).matches()) {
            throw new IllegalArgumentException("Not a valid " + what + " id: '" + id + "'");
        }
        return id;
    }

    private static String dimension(String id) {
        return resource(id, "dimension");
    }

    private static String player(String name) {
        if (name == null || !PLAYER.matcher(name).matches()) {
            throw new IllegalArgumentException("Not a valid player name: '" + name + "'");
        }
        return name;
    }

    private static String source(String value) {
        String source = value == null ? "master" : value.toLowerCase(Locale.ROOT);
        if (!SOUND_SOURCES.contains(source)) {
            throw new IllegalArgumentException("Unknown sound source '" + value + "' (use one of " + new java.util.TreeSet<>(SOUND_SOURCES) + ")");
        }
        return source;
    }

    /** Plays a sound at a position for every player in range, in one dimension. Volume above 1 carries the sound further. */
    public static String playSound(String dimension, String sound, String source, double x, double y, double z, double volume, double pitch) {
        double range = Math.max(16.0, 16.0 * Math.max(volume, 0.0));
        return "execute in " + dimension(dimension) + " positioned " + number(x) + " " + number(y) + " " + number(z)
            + " run playsound " + resource(sound, "sound") + " " + source(source) + " @a[distance=.." + number(range) + "] "
            + number(x) + " " + number(y) + " " + number(z) + " " + number(Math.max(volume, 0.0)) + " " + number(Math.min(Math.max(pitch, 0.0), 2.0));
    }

    /** Plays a sound for one player, at their position. */
    public static String playSoundTo(String player, String sound, String source, double volume, double pitch) {
        return "execute as " + player(player) + " at @s run playsound " + resource(sound, "sound") + " " + source(source) + " @s ~ ~ ~ "
            + number(Math.max(volume, 0.0)) + " " + number(Math.min(Math.max(pitch, 0.0), 2.0)) + " 1";
    }

    /**
     * Spawns particles. {@code particle} is the vanilla particle argument for the running Minecraft version: {@code minecraft:flame}, or with options
     * {@code minecraft:dust{color:[1.0,0.0,0.0],scale:1.0}} on 1.20.5 and newer and {@code minecraft:dust 1 0 0 1} on 1.20.1.
     */
    public static String spawnParticles(String dimension, String particle, double x, double y, double z,
                                        int count, double dx, double dy, double dz, double speed, boolean force) {
        if (particle == null || particle.isBlank() || particle.length() > 600 || particle.chars().anyMatch(c -> c < 32 || c == 127)) {
            throw new IllegalArgumentException("Not a valid particle: '" + particle + "'");
        }
        return "execute in " + dimension(dimension) + " run particle " + particle.strip() + " " + number(x) + " " + number(y) + " " + number(z)
            + " " + number(dx) + " " + number(dy) + " " + number(dz) + " " + number(speed) + " " + Math.max(count, 0) + (force ? " force" : " normal");
    }

    /** Gives a player an advancement, or only one of its criteria. */
    public static String grantAdvancement(String player, String advancement, String criterion) {
        return advancementCommand("grant", player, advancement, criterion);
    }

    /** Takes an advancement (or one criterion) from a player. */
    public static String revokeAdvancement(String player, String advancement, String criterion) {
        return advancementCommand("revoke", player, advancement, criterion);
    }

    private static String advancementCommand(String verb, String player, String advancement, String criterion) {
        String base = "advancement " + verb + " " + player(player) + " only " + resource(advancement, "advancement");
        if (criterion == null || criterion.isEmpty()) {
            return base;
        }
        if (!Pattern.compile("[A-Za-z0-9_./:-]+").matcher(criterion).matches()) {
            throw new IllegalArgumentException("Not a valid criterion name: '" + criterion + "'");
        }
        return base + " " + criterion;
    }
}
