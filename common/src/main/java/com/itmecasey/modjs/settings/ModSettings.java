package com.itmecasey.modjs.settings;

import com.itmecasey.modjs.script.SafeFiles;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ModJS's own settings, kept in {@code config/modjs-common.toml} like those of any mod. The platform modules register the same list with the loader
 * (so the file has comments and ranges and the game can show it on a config screen) and push the values here when the file loads or changes; common
 * code reads them from here. The file is also read directly at start, because the settings of unification are needed before the loader has loaded its
 * configs.
 *
 * <p>The settings used to live in {@code modjs/config/unify.json}. When {@code modjs-common.toml} does not exist and that file does, its values are
 * imported once ({@link LegacyUnify}); after the checks in retireLegacy the old file is moved to unify.json.back (a file that was not read cleanly stays where it is), and nothing is imported once the toml exists.
 */
public final class ModSettings {
    public static final String FILE = "modjs-common.toml";

    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");
    private static final List<Setting> DEFINITIONS = List.of(
        Setting.flag("unify.registerMaterials", false, "Add ModJS items for the materials listed in 'materials' (see the Unify wiki page)."),
        Setting.list("unify.materials", List.of(), "Materials to add items for when registerMaterials is on, for example [\"copper\", \"tin\"]."),
        Setting.list("unify.kinds", List.of(), "Kinds of items to add for each material, for example [\"ingot\", \"dust\", \"plate\"]."),
        Setting.flag("unify.includeVanilla", false, "Also add items for the vanilla materials."),
        Setting.list("unify.colors", List.of(), "Colors of materials as \"name=#rrggbb\" (also 0xrrggbb or a decimal number) for the generated item textures."),
        Setting.list("unify.prefer", List.of("modjs"), "Mod ids in order of preference: the item of the first mod that has one becomes the canonical item of a group."),
        Setting.list("unify.auto", List.of(), "Categories to unify automatically, for example [\"ingots\", \"ores\"]."),
        Setting.flag("unify.autoFluids", false, "Unify fluids too."),
        Setting.flag("unify.oreWorldgen", false, "Swap the ore features in biomes for the canonical ores."),
        Setting.flag("unify.oreChunks", false, "Convert ore blocks in chunks that are already generated."),
        Setting.choice("unify.inputs", "canonical", List.of("canonical", "tag"), "How recipe inputs are rewritten: canonical replaces an input with the canonical item, tag replaces it with the group tag."),
        Setting.list("unify.skipMods", List.of(), "Mod ids whose items are never unified."),
        Setting.list("unify.skipItems", List.of(), "Item ids and tags that are never unified."),
        Setting.list("unify.skipRecipes", List.of(), "Recipe ids and filters that are never rewritten."),
        Setting.flag("unify.swapInventories", true, "Swap non-canonical items in inventories for the canonical item."),
        Setting.flag("unify.convertRecipes", true, "Rewrite the outputs and inputs of recipes."),
        Setting.flag("client.skipExperimentalWarning", false, "Automatically proceed past Minecraft's experimental world settings warning screen."),
        Setting.flag("client.skipBypassableWarnings", false, "Automatically skip Minecraft's bypassable backup/deprecation confirmation screens when loading a world.")
    );

    /**
     * Key of the per-invocation script execution budget (seconds of wall-clock a single script call may run before the
     * engine aborts it; {@code 0} or less disables the guard). It lives in its own {@code [script]} table and is read and
     * written here directly, not through {@link #DEFINITIONS}, so the whole feature stays in
     * common code; Forge and NeoForge add it to their specs, which would otherwise remove it from the file. The guard is an availability safety net for a buggy trusted script, not a sandbox.
     */
    public static final String SCRIPT_SECTION = "script";
    public static final String SCRIPT_TIMEOUT_KEY = "timeoutSeconds";
    public static final String SCRIPT_TIMEOUT_PATH = SCRIPT_SECTION + "." + SCRIPT_TIMEOUT_KEY;
    public static final String SCRIPT_TIMEOUT_COMMENT =
        "Seconds a single script call (an event handler, a scheduled task, a loading script) may run before ModJS aborts it as a safe script error. Stops a buggy script from freezing the server. 0 or less turns the guard off.";
    public static final int SCRIPT_TIMEOUT_DEFAULT = 5;

    private static final List<String> NOTES = new ArrayList<>();
    private static Path tomlFile;
    private static Path legacyUnify;
    private static long stamp = Long.MIN_VALUE;
    private static volatile Map<String, Object> values = defaults();
    private static volatile int scriptTimeoutSeconds = SCRIPT_TIMEOUT_DEFAULT;

    private ModSettings() {
    }

    /** Every setting, in file order. */
    public static List<Setting> definitions() {
        return DEFINITIONS;
    }

    public static Setting definition(String path) {
        for (Setting setting : DEFINITIONS) {
            if (setting.path().equals(path)) {
                return setting;
            }
        }
        return null;
    }

    private static Map<String, Object> defaults() {
        Map<String, Object> out = new LinkedHashMap<>();
        DEFINITIONS.forEach(s -> out.put(s.path(), s.fallback()));
        return out;
    }

    // -- where the files are -------------------------------------------------------------------------------------------------------

    /** Sets the game's config folder and the {@code modjs} script folder (where the old {@code config/unify.json} is). */
    public static synchronized void configure(Path configDir, Path scriptRoot) {
        tomlFile = configDir.resolve(FILE);
        legacyUnify = scriptRoot.resolve("config").resolve("unify.json");
        stamp = Long.MIN_VALUE;
        values = defaults();
        scriptTimeoutSeconds = SCRIPT_TIMEOUT_DEFAULT;
    }

    /** Forgets the files and goes back to the defaults (tests). */
    public static synchronized void reset() {
        tomlFile = null;
        legacyUnify = null;
        stamp = Long.MIN_VALUE;
        values = defaults();
        scriptTimeoutSeconds = SCRIPT_TIMEOUT_DEFAULT;
        NOTES.clear();
    }

    public static synchronized boolean configured() {
        return tomlFile != null;
    }

    public static synchronized Path file() {
        return tomlFile;
    }

    /** Reads the settings when nothing has configured them yet (tools and tests): the file goes next to the old one in {@code <modjs>/config}. */
    public static synchronized void ensureLoaded(Path scriptRoot) {
        if (tomlFile == null) {
            configure(scriptRoot.resolve("config"), scriptRoot);
        }
        if (stamp == Long.MIN_VALUE) {
            load();
        }
    }

    // -- reading --------------------------------------------------------------------------------------------------------------------

    /** The lines logged by the last loads (what was imported, what was invalid). */
    public static synchronized List<String> notes() {
        return new ArrayList<>(NOTES);
    }

    private static void note(boolean warn, String line) {
        NOTES.add(line);
        if (NOTES.size() > 200) {
            NOTES.remove(0);
        }
        if (warn) {
            LOGGER.warn("[settings] {}", line);
        } else {
            LOGGER.info("[settings] {}", line);
        }
    }

    /** Reads {@code modjs-common.toml}; creates it (from the old unify.json when there is one) when it does not exist. */
    public static synchronized void load() {
        if (tomlFile == null) {
            return;
        }
        if (!Files.exists(tomlFile)) {
            createFile();
            return;
        }
        read();
    }

    /** Reads the file again when it was changed on disk. */
    public static synchronized void reloadIfChanged() {
        if (tomlFile == null || stamp == Long.MIN_VALUE) {
            return;
        }
        try {
            if (Files.isRegularFile(tomlFile) && Files.getLastModifiedTime(tomlFile).toMillis() != stamp) {
                read();
            }
        } catch (IOException e) {
            // being replaced; the next check sees it
        }
    }

    private static void createFile() {
        Map<String, Object> start = defaults();
        LegacyUnify.Result imported = null;
        if (Files.isRegularFile(legacyUnify)) {
            imported = LegacyUnify.read(legacyUnify);
            imported.notes().forEach(line -> note(line.startsWith("invalid") || line.startsWith("could not"), line));
            start.putAll(imported.values());
            note(false, "created " + FILE + " from " + legacyUnify.getFileName() + " (" + imported.values().size() + " value(s) imported)");
        }
        values = start;
        try {
            if (SafeFiles.createIfAbsent(tomlFile, render(start))) {
                stamp = Files.getLastModifiedTime(tomlFile).toMillis();
                if (imported != null) {
                    retireLegacy(imported, start);
                }
            } else {
                read();
                return;
            }
        } catch (IOException e) {
            note(true, "could not create " + tomlFile.getFileName() + ": " + e.getMessage() + "; using the values in memory");
            stamp = 0;
        }
    }

    /**
     * After a migration: moves the old file to {@code <name>.back} (a first line saying where and why it migrated, then the exact original bytes), and
     * only when every step checked out: the new file reads back with the migrated values, the old file was read without a single problem, and the copy
     * holds the original. Anything else leaves the old file exactly where it is. A {@code .back} that exists is never overwritten ({@code .back2}, ...).
     */
    private static void retireLegacy(LegacyUnify.Result imported, Map<String, Object> expected) {
        String name = legacyUnify.getFileName().toString();
        try {
            for (String line : imported.notes()) {
                if (!line.startsWith("imported ") && !line.startsWith("ignored the unknown key")) {
                    note(true, "left the old " + name + " where it is: it was not read cleanly (" + line + ")");
                    return;
                }
            }
            // the new file must read back with the migrated values
            Map<String, Object> written = flatten(Toml.parse(Files.readString(tomlFile, StandardCharsets.UTF_8)));
            for (Setting setting : DEFINITIONS) {
                Object back = check(setting, written.get(setting.path()));
                if (back == null || !back.equals(expected.get(setting.path()))) {
                    note(true, "left the old " + name + " where it is: " + tomlFile.getFileName() + " does not hold the migrated value of " + setting.path());
                    return;
                }
            }
            byte[] original = Files.readAllBytes(legacyUnify);
            String header = "# Migrated by ModJS " + modVersion() + " on " + java.time.LocalDate.now() + " to config/" + FILE
                + "; this file is no longer read. Kept as a backup." + "\n";
            byte[] head = header.getBytes(StandardCharsets.UTF_8);
            byte[] copy = new byte[head.length + original.length];
            System.arraycopy(head, 0, copy, 0, head.length);
            System.arraycopy(original, 0, copy, head.length, original.length);
            Path backup = null;
            for (int i = 1; i < 1000 && backup == null; i++) {
                Path candidate = legacyUnify.resolveSibling(name + (i == 1 ? ".back" : ".back" + i));
                if (SafeFiles.createIfAbsent(candidate, copy)) {
                    backup = candidate;
                }
            }
            if (backup == null) {
                note(true, "left the old " + name + " where it is: no free .back name");
                return;
            }
            if (!java.util.Arrays.equals(Files.readAllBytes(backup), copy)) {
                note(true, "left the old " + name + " where it is: the backup " + backup.getFileName() + " does not match it");
                return;
            }
            Files.delete(legacyUnify);
            note(false, "migrated " + legacyUnify + " -> " + tomlFile + "; the old file is kept as " + backup);
        } catch (IOException | Toml.ParseException | RuntimeException e) {
            note(true, "left the old " + name + " where it is: " + e.getMessage());
        }
    }

    /** The version of the ModJS jar, from its mods.toml (the loader fills it in); "unknown" when it cannot be found. */
    static String modVersion() {
        for (String resource : List.of("/META-INF/neoforge.mods.toml", "/META-INF/mods.toml")) {
            try (java.io.InputStream in = ModSettings.class.getResourceAsStream(resource)) {
                if (in == null) {
                    continue;
                }
                String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                int mods = text.indexOf("[[mods]]");
                java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(?m)^\\s*version\\s*=\\s*\"([^\"]+)\"").matcher(text);
                if (mods >= 0 && matcher.find(mods)) {
                    return matcher.group(1);
                }
            } catch (IOException e) {
                // try the next file
            }
        }
        return "unknown";
    }

    private static void read() {
        try {
            String text = Files.readString(tomlFile, StandardCharsets.UTF_8);
            stamp = Files.getLastModifiedTime(tomlFile).toMillis();
            Map<String, Object> raw = Toml.parse(text);
            apply(flatten(raw));
        } catch (IOException e) {
            note(true, "could not read " + tomlFile.getFileName() + ": " + e.getMessage() + "; keeping the current values");
        } catch (Toml.ParseException e) {
            note(true, tomlFile.getFileName() + " is not valid (" + e.getMessage() + "); keeping the current values and leaving the file as it is");
        }
    }

    /** {@code {unify: {autoFluids: true}}} becomes {@code {"unify.autoFluids": true}}. */
    @SuppressWarnings("unchecked")
    static Map<String, Object> flatten(Map<String, Object> nested) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<String, Object> section : nested.entrySet()) {
            if (section.getValue() instanceof Map<?, ?> table) {
                for (Map.Entry<String, Object> entry : ((Map<String, Object>) table).entrySet()) {
                    out.put(section.getKey() + "." + entry.getKey(), entry.getValue());
                }
            } else {
                out.put(section.getKey(), section.getValue());
            }
        }
        return out;
    }

    // -- values ---------------------------------------------------------------------------------------------------------------------

    /**
     * Checks values by path and stores them: a wrong type or a value that is not one of the choices is logged and replaced by the default; a setting
     * that is missing takes its default; unknown keys are ignored. Called with the values of the file, and by the platform modules when the loader's
     * config loads or reloads.
     */
    public static synchronized void apply(Map<String, Object> raw) {
        Map<String, Object> next = defaults();
        for (Setting setting : DEFINITIONS) {
            if (!raw.containsKey(setting.path())) {
                continue;
            }
            Object checked = check(setting, raw.get(setting.path()));
            if (checked == null) {
                note(true, "invalid value for " + setting.path() + ": " + show(raw.get(setting.path())) + "; using the default " + show(setting.fallback()));
            } else {
                next.put(setting.path(), checked);
            }
        }
        values = next;
        applyScriptTimeout(raw);
    }

    /** The value converted to the type of the setting, or null when it does not fit. */
    static Object check(Setting setting, Object raw) {
        switch (setting.type()) {
            case BOOLEAN -> {
                if (raw instanceof Boolean b) {
                    return b;
                }
                if (raw instanceof String s && (s.equalsIgnoreCase("true") || s.equalsIgnoreCase("false"))) {
                    return Boolean.parseBoolean(s);
                }
                return null;
            }
            case CHOICE -> {
                if (raw instanceof String s) {
                    for (String choice : setting.choices()) {
                        if (choice.equalsIgnoreCase(s.trim())) {
                            return choice;
                        }
                    }
                }
                return null;
            }
            default -> {
                if (!(raw instanceof List<?> items)) {
                    return null;
                }
                List<String> out = new ArrayList<>();
                for (Object item : items) {
                    if (!(item instanceof String text)) {
                        return null;
                    }
                    out.add(text);
                }
                return out;
            }
        }
    }

    private static String show(Object value) {
        return value instanceof String ? "\"" + value + "\"" : String.valueOf(value);
    }

    public static boolean bool(String path) {
        return Boolean.TRUE.equals(values.get(path));
    }

    public static String string(String path) {
        return String.valueOf(values.get(path));
    }

    @SuppressWarnings("unchecked")
    public static List<String> list(String path) {
        Object value = values.get(path);
        return value instanceof List<?> list ? new ArrayList<>((List<String>) list) : new ArrayList<>();
    }

    /** All current values by path. */
    public static Map<String, Object> snapshot() {
        return new LinkedHashMap<>(values);
    }

    /**
     * Seconds a single script call may run before the engine aborts it, or {@code 0} and below when the guard is off.
     * Read by {@link com.itmecasey.modjs.script.ModJSContextFactory}; defaults to {@value #SCRIPT_TIMEOUT_DEFAULT}.
     */
    public static int scriptTimeoutSeconds() {
        return scriptTimeoutSeconds;
    }

    /** Reads {@link #SCRIPT_TIMEOUT_PATH} from parsed file values; absent keeps the current value, invalid logs and keeps it. */
    private static void applyScriptTimeout(Map<String, Object> raw) {
        if (!raw.containsKey(SCRIPT_TIMEOUT_PATH)) {
            return;
        }
        Object value = raw.get(SCRIPT_TIMEOUT_PATH);
        if (value instanceof Number number) {
            scriptTimeoutSeconds = number.intValue();
        } else {
            note(true, "invalid value for " + SCRIPT_TIMEOUT_PATH + ": " + show(value) + "; using " + scriptTimeoutSeconds);
        }
    }

    // -- the file text --------------------------------------------------------------------------------------------------------------

    /** The file text for values: a {@code [section]} per table, a {@code #} comment above every key. */
    public static String render(Map<String, Object> current) {
        StringBuilder out = new StringBuilder();
        String section = null;
        for (Setting setting : DEFINITIONS) {
            if (!setting.section().equals(section)) {
                if (section != null) {
                    out.append('\n');
                }
                section = setting.section();
                out.append('[').append(section).append("]\n");
            }
            out.append("\t#").append(setting.comment()).append('\n');
            if (setting.type() == Setting.Type.CHOICE) {
                out.append("\t#Allowed values: ").append(String.join(", ", setting.choices())).append('\n');
            }
            Object value = current.getOrDefault(setting.path(), setting.fallback());
            out.append('\t').append(Toml.key(setting.key())).append(" = ").append(Toml.value(value)).append('\n');
        }
        // The script execution budget lives in its own table, kept here directly rather than in DEFINITIONS (see SCRIPT_TIMEOUT_PATH).
        if (section != null) {
            out.append('\n');
        }
        out.append("[script]\n");
        out.append("\t#").append(SCRIPT_TIMEOUT_COMMENT).append('\n');
        out.append("\ttimeoutSeconds = ").append(scriptTimeoutSeconds).append('\n');
        return out.toString();
    }
}
