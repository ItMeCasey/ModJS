package com.itmecasey.modjs.worldcraft;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The checked options of {@code world.placeStructure}: rotation, mirror, integrity, seed, whether to skip entities and whether the
 * template's air replaces blocks. Plain data, so every Minecraft build reads the same fields; the build turns them into its own
 * placement settings. Also holds the structure id rules.
 */
public final class StructureOptions {
    /** How the template is flipped before rotating. */
    public enum Mirror {
        NONE, LEFT_RIGHT, FRONT_BACK
    }

    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9_.-]+");
    private static final Pattern PATH = Pattern.compile("[a-z0-9_./-]+");

    /** Clockwise turns in degrees: 0, 90, 180 or 270. */
    public final int rotation;
    public final Mirror mirror;
    /** The chance (0 to 1) that each template block is kept. */
    public final double integrity;
    /** The random seed for integrity (and entity placement), or {@code null} for a different pattern every time. */
    public final Long seed;
    public final boolean ignoreEntities;
    /** True places the template's air blocks (clearing what is there); false leaves existing blocks where the template has air. */
    public final boolean replaceAir;

    public StructureOptions(int rotation, Mirror mirror, double integrity, Long seed, boolean ignoreEntities, boolean replaceAir) {
        this.rotation = rotation;
        this.mirror = mirror;
        this.integrity = integrity;
        this.seed = seed;
        this.ignoreEntities = ignoreEntities;
        this.replaceAir = replaceAir;
    }

    public static StructureOptions defaults() {
        return new StructureOptions(0, Mirror.NONE, 1.0, null, false, true);
    }

    /** True when 90 or 270 degrees turn the template so its x and z sizes swap. */
    public boolean swapsAxes() {
        return rotation == 90 || rotation == 270;
    }

    /**
     * Reads script options: {@code {rotation, mirror, integrity, seed, ignoreEntities, replaceAir}}. A missing or {@code null} option
     * keeps its default. Throws {@link IllegalArgumentException} with a message that names the option and the allowed values.
     */
    public static StructureOptions parse(Map<?, ?> raw) {
        if (raw == null) {
            return defaults();
        }
        for (Object key : raw.keySet()) {
            String name = String.valueOf(key);
            if (!switch (name) {
                case "rotation", "mirror", "integrity", "seed", "ignoreEntities", "replaceAir" -> true;
                default -> false;
            }) {
                throw new IllegalArgumentException("placeStructure has no option '" + name + "'; the options are rotation, mirror, integrity, seed, ignoreEntities and replaceAir");
            }
        }
        int rotation = 0;
        Object rotationValue = raw.get("rotation");
        if (rotationValue != null && !isUndefined(rotationValue)) {
            if (!(rotationValue instanceof Number number) || number.doubleValue() != Math.rint(number.doubleValue())
                || !(number.intValue() == 0 || number.intValue() == 90 || number.intValue() == 180 || number.intValue() == 270)) {
                throw new IllegalArgumentException("placeStructure rotation must be 0, 90, 180 or 270 (degrees clockwise), not " + rotationValue);
            }
            rotation = number.intValue();
        }
        Mirror mirror = Mirror.NONE;
        Object mirrorValue = raw.get("mirror");
        if (mirrorValue != null && !isUndefined(mirrorValue)) {
            String text = String.valueOf(mirrorValue).toLowerCase(Locale.ROOT);
            mirror = switch (text) {
                case "none" -> Mirror.NONE;
                case "left_right" -> Mirror.LEFT_RIGHT;
                case "front_back" -> Mirror.FRONT_BACK;
                default -> throw new IllegalArgumentException("placeStructure mirror must be 'none', 'left_right' or 'front_back', not '" + mirrorValue + "'");
            };
        }
        double integrity = 1.0;
        Object integrityValue = raw.get("integrity");
        if (integrityValue != null && !isUndefined(integrityValue)) {
            if (!(integrityValue instanceof Number number) || Double.isNaN(number.doubleValue()) || number.doubleValue() < 0 || number.doubleValue() > 1) {
                throw new IllegalArgumentException("placeStructure integrity must be a number from 0 to 1 (the chance each block is kept), not " + integrityValue);
            }
            integrity = number.doubleValue();
        }
        Long seed = null;
        Object seedValue = raw.get("seed");
        if (seedValue != null && !isUndefined(seedValue)) {
            if (!(seedValue instanceof Number number) || Double.isNaN(number.doubleValue()) || Double.isInfinite(number.doubleValue())) {
                throw new IllegalArgumentException("placeStructure seed must be a number, not " + seedValue);
            }
            seed = number.longValue();
        }
        return new StructureOptions(rotation, mirror, integrity, seed, flag(raw, "ignoreEntities", false), flag(raw, "replaceAir", true));
    }

    private static boolean flag(Map<?, ?> raw, String name, boolean fallback) {
        Object value = raw.get(name);
        if (value == null || isUndefined(value)) {
            return fallback;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        throw new IllegalArgumentException("placeStructure " + name + " must be true or false, not " + value);
    }

    private static boolean isUndefined(Object value) {
        return value instanceof org.mozilla.javascript.Undefined;
    }

    /**
     * The id with its namespace filled in ({@code ruins} becomes {@code minecraft:ruins}). Throws {@link IllegalArgumentException} when the
     * id is empty or uses characters an id cannot have.
     */
    public static String normalizeId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("A structure id is needed, like 'modjs:ruins'");
        }
        String namespace = "minecraft";
        String path = id;
        int colon = id.indexOf(':');
        if (colon >= 0) {
            namespace = id.substring(0, colon);
            path = id.substring(colon + 1);
        }
        if (!NAMESPACE.matcher(namespace).matches() || !PATH.matcher(path).matches() || path.startsWith("/") || path.contains("..") || path.contains("//")) {
            throw new IllegalArgumentException("'" + id + "' is not a valid structure id; use lowercase letters, digits and _ . - (and / in the path), like 'modjs:ruins' or 'minecraft:igloo/top'");
        }
        return namespace + ":" + path;
    }

    /**
     * The data pack folder of structure files for a Minecraft build: {@code structure} from 1.21, {@code structures} on 1.20.1.
     */
    public static String folder(boolean plural) {
        return plural ? "structures" : "structure";
    }

    /**
     * Rewrites a data file path whose first folder is the other spelling of the structure folder, so a script pack works on every build:
     * {@code structure/ruins.nbt} becomes {@code structures/ruins.nbt} on 1.20.1 and the other way round from 1.21. Other paths come back as they are.
     */
    public static String structureFolderPath(String relative, boolean plural) {
        String wrong = plural ? "structure/" : "structures/";
        if (relative.startsWith(wrong)) {
            return folder(plural) + "/" + relative.substring(wrong.length());
        }
        return relative;
    }
}
