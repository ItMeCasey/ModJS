package com.itmecasey.modjs.script;

import java.util.function.Predicate;

/**
 * The {@code Platform} global: {@code Platform.mcVersion}, {@code Platform.isClient()}, {@code Platform.isLoaded('create')}.
 * The platform module fills in the values once during mod construction.
 */
public final class PlatformBinding {
    private static String mcVersion = "unknown";
    private static boolean client;
    private static Predicate<String> modLoaded = id -> false;

    /** Called by the platform module before any script runs. */
    public static void configure(String minecraftVersion, boolean isClient, Predicate<String> isModLoaded) {
        mcVersion = minecraftVersion;
        client = isClient;
        modLoaded = isModLoaded;
    }

    /** True when the running Minecraft version is {@code major.minor} or newer (patch numbers are ignored). */
    public static boolean atLeast(int major, int minor) {
        String[] parts = mcVersion.split("[.]");
        try {
            int actualMajor = Integer.parseInt(parts[0]);
            int actualMinor = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
            return actualMajor > major || (actualMajor == major && actualMinor >= minor);
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** The configured Minecraft version, for shared code that has no binding instance. */
    public static String mcVersionValue() {
        return mcVersion;
    }

    private final org.mozilla.javascript.Scriptable scope;

    public PlatformBinding() {
        this(null);
    }

    /** The scope lets {@link #features()} build real script arrays. */
    public PlatformBinding(org.mozilla.javascript.Scriptable scope) {
        this.scope = scope;
    }

    /** {@code Platform.supports('enchantment')}: whether this build supports the ModJS feature; an unknown id is an error naming the nearest ids. */
    public boolean supports(String id) {
        try {
            return Features.supports(Features.current(), id);
        } catch (IllegalArgumentException e) {
            throw org.mozilla.javascript.Context.reportRuntimeError(e.getMessage());
        }
    }

    /** {@code Platform.features()}: a script array of {@code { id, supported, note }}, one per ModJS feature. */
    public Object features() {
        org.mozilla.javascript.Context cx = org.mozilla.javascript.Context.getCurrentContext();
        org.mozilla.javascript.Scriptable target = scope;
        if (cx == null || target == null) {
            throw new IllegalStateException("Platform.features() needs a script context");
        }
        java.util.List<Features.Status> statuses = Features.statuses(Features.current());
        Object[] rows = new Object[statuses.size()];
        for (int i = 0; i < rows.length; i++) {
            Features.Status status = statuses.get(i);
            org.mozilla.javascript.Scriptable row = cx.newObject(target);
            org.mozilla.javascript.ScriptableObject.putProperty(row, "id", status.id());
            org.mozilla.javascript.ScriptableObject.putProperty(row, "supported", status.supported());
            org.mozilla.javascript.ScriptableObject.putProperty(row, "note", status.note());
            rows[i] = row;
        }
        return cx.newArray(target, rows);
    }

    public String getMcVersion() {
        return mcVersion;
    }

    public String getLoader() {
        return com.itmecasey.modjs.format.LoaderNames.loader();
    }

    public boolean isClient() {
        return client;
    }

    public boolean isLoaded(String modId) {
        return modLoaded.test(modId);
    }
}
