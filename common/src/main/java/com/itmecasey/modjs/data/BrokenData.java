package com.itmecasey.modjs.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.modjs.pack.GeneratedData;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Works out which files of the ModJS data pack made a registry load fail, and takes them out of the pack so the load can be
 * tried again. A file fails either on its own (it does not parse or validate) or because it refers to an id that is not there.
 * Everything here works on the game's {@code ResourceKey} text, so it is the same on every Minecraft version.
 */
public final class BrokenData {
    /** {@code ResourceKey[registry / id]}. A registry's own key is in {@code minecraft:root}. */
    private static final Pattern KEY = Pattern.compile("ResourceKey\\[([^\\s\\]]+) / ([^\\s\\]]+)\\]");
    /** The registry's freeze error: what is referred to and was never loaded. */
    private static final Pattern UNBOUND = Pattern.compile(
        "Unbound (values|tags) in registry ResourceKey\\[minecraft:root / ([^\\s\\]]+)\\]: \\[(.*)\\]");
    private static final String ADVANCEMENT = "minecraft:advancement";

    private BrokenData() {
    }

    /**
     * Removes the files to blame from {@code data} and returns one line per removed file; an empty list means none of the errors
     * is this pack's doing. {@code errors} maps a key's text to its error, as the registry loader collects them; {@code loading}
     * holds the ids of the registries that were being loaded.
     */
    public static List<String> drop(GeneratedData data, Map<String, ? extends Throwable> errors, Collection<String> loading) {
        List<String> messages = new ArrayList<>();
        // Files that failed on their own go first. What referred to them only goes if the next try still misses them: the
        // broken file may have replaced one of the game's or another pack's, which then takes its place.
        errors.forEach((key, error) -> {
            Matcher match = KEY.matcher(key);
            if (!match.matches() || match.group(1).equals("minecraft:root")) {
                return;
            }
            String message = String.valueOf(error.getMessage());
            if (message.contains(" from pack ") && !message.endsWith("from pack modjs_data")) {
                return;
            }
            String file = file(match.group(1), match.group(2));
            if (data.has(namespace(match.group(2)), file)) {
                remove(data, namespace(match.group(2)) + "/" + file, match.group(1), match.group(2), reason(error), messages);
            }
        });
        if (!messages.isEmpty()) {
            return messages;
        }
        for (Throwable error : errors.values()) {
            Matcher match = UNBOUND.matcher(String.valueOf(error.getMessage()));
            if (!match.matches()) {
                continue;
            }
            for (String id : match.group(3).split(", ")) {
                dropReferrers(data, id, match.group(1).equals("tags"), match.group(2), loading, messages);
            }
        }
        return messages;
    }

    private static void dropReferrers(GeneratedData data, String id, boolean tag, String registry, Collection<String> loading,
                                      List<String> messages) {
        Set<String> spellings = new HashSet<>();
        spellings.add(id);
        if (id.startsWith("minecraft:")) {
            spellings.add(id.substring("minecraft:".length()));
        }
        String missing = (tag ? "the tag #" : "") + id + " (" + shortName(registry) + "), which is missing or was skipped";
        for (String key : data.keys()) {
            Entry entry = entry(key, loading);
            JsonElement json = entry == null ? null : parse(data, key);
            if (json != null && mentions(json, spellings, tag)) {
                remove(data, key, entry.registry, entry.id, "it refers to " + missing, messages);
            }
        }
    }

    /** Removes one file, and with an advancement every ModJS advancement that hangs from it. */
    private static void remove(GeneratedData data, String key, String registry, String id, String reason, List<String> messages) {
        if (!data.remove(key.substring(0, key.indexOf('/')), key.substring(key.indexOf('/') + 1))) {
            return;
        }
        messages.add("Skipped " + shortName(registry) + " " + id + ": " + reason);
        if (!registry.equals(ADVANCEMENT)) {
            return;
        }
        Map<String, String> parents = new LinkedHashMap<>();
        for (String other : data.keys()) {
            Entry entry = entry(other, List.of(ADVANCEMENT));
            JsonElement json = entry == null ? null : parse(data, other);
            if (json instanceof JsonObject object && object.get("parent") != null && object.get("parent").isJsonPrimitive()) {
                parents.put(entry.id, full(object.get("parent").getAsString()));
            }
        }
        orphans(parents, Set.of(id)).forEach((child, parent) -> {
            String childKey = namespace(child) + "/" + file(ADVANCEMENT, child);
            if (data.remove(childKey.substring(0, childKey.indexOf('/')), childKey.substring(childKey.indexOf('/') + 1))) {
                messages.add("Skipped advancement " + child + ": its parent " + parent + " was skipped");
            }
        });
    }

    private record Entry(String registry, String id) {
    }

    /** The registry and id a pack file is an element of, when its registry is one of {@code registries}. */
    private static Entry entry(String key, Collection<String> registries) {
        if (!key.endsWith(".json")) {
            return null;
        }
        int slash = key.indexOf('/');
        String path = key.substring(slash + 1, key.length() - ".json".length());
        for (String registry : registries) {
            String folder = folder(registry) + "/";
            if (path.startsWith(folder)) {
                return new Entry(registry, key.substring(0, slash) + ":" + path.substring(folder.length()));
            }
        }
        return null;
    }

    private static boolean mentions(JsonElement json, Set<String> ids, boolean tag) {
        if (json.isJsonPrimitive()) {
            String value = json.getAsString();
            return tag ? value.startsWith("#") && ids.contains(value.substring(1)) : ids.contains(value);
        }
        if (json.isJsonArray()) {
            for (JsonElement child : json.getAsJsonArray()) {
                if (mentions(child, ids, tag)) {
                    return true;
                }
            }
        } else if (json.isJsonObject()) {
            for (Map.Entry<String, JsonElement> child : json.getAsJsonObject().entrySet()) {
                if (mentions(child.getValue(), ids, tag)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static JsonElement parse(GeneratedData data, String key) {
        int slash = key.indexOf('/');
        byte[] bytes = data.get(key.substring(0, slash), key.substring(slash + 1));
        if (bytes == null) {
            return null;
        }
        try {
            return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8));
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Where a registry's files live below a namespace: the path alone for the game's own, {@code namespace/path} for a mod's. */
    private static String folder(String registry) {
        return registry.startsWith("minecraft:") ? registry.substring("minecraft:".length()) : registry.replace(':', '/');
    }

    private static String file(String registry, String id) {
        return folder(registry) + "/" + id.substring(id.indexOf(':') + 1) + ".json";
    }

    private static String namespace(String id) {
        return id.substring(0, id.indexOf(':'));
    }

    private static String full(String id) {
        return id.indexOf(':') < 0 ? "minecraft:" + id : id;
    }

    private static String shortName(String registry) {
        return registry.substring(registry.indexOf(':') + 1);
    }

    /** The innermost message of an error: the one that names the bad value. */
    static String reason(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String message = root.getMessage();
        return message == null ? root.getClass().getSimpleName() : message;
    }

    /**
     * The children to skip as well, each with the skipped parent it hangs from. {@code parents} maps a child to its parent;
     * {@code skipped} holds the ids already skipped. Grandchildren follow their parents.
     */
    static <K> Map<K, K> orphans(Map<K, K> parents, Set<K> skipped) {
        Set<K> gone = new HashSet<>(skipped);
        Map<K, K> out = new LinkedHashMap<>();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Map.Entry<K, K> entry : parents.entrySet()) {
                if (!gone.contains(entry.getKey()) && gone.contains(entry.getValue())) {
                    gone.add(entry.getKey());
                    out.put(entry.getKey(), entry.getValue());
                    changed = true;
                }
            }
        }
        return out;
    }
}
