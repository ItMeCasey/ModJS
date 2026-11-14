package com.itmecasey.modjs.settings;

import java.util.List;

/**
 * One setting of ModJS itself, in {@code config/modjs-common.toml}. This list is the single description of the file: the platform modules build
 * their {@code ModConfigSpec} / {@code ForgeConfigSpec} from it and common code reads the values through {@link ModSettings}.
 */
public record Setting(String path, Type type, Object fallback, String comment, List<String> choices) {
    public enum Type {
        BOOLEAN,
        /** A text that is one of {@link Setting#choices()}. */
        CHOICE,
        /** A list of texts. */
        TEXT_LIST
    }

    public Setting {
        choices = List.copyOf(choices);
    }

    static Setting flag(String path, boolean fallback, String comment) {
        return new Setting(path, Type.BOOLEAN, fallback, comment, List.of());
    }

    static Setting choice(String path, String fallback, List<String> choices, String comment) {
        return new Setting(path, Type.CHOICE, fallback, comment, choices);
    }

    static Setting list(String path, List<String> fallback, String comment) {
        return new Setting(path, Type.TEXT_LIST, List.copyOf(fallback), comment, List.of());
    }

    /** The table the setting is in ({@code unify}). */
    public String section() {
        return path.substring(0, path.indexOf('.'));
    }

    /** The key inside the table ({@code registerMaterials}). */
    public String key() {
        return path.substring(path.indexOf('.') + 1);
    }
}
