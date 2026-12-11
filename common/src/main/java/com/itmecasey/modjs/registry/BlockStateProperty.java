package com.itmecasey.modjs.registry;

import java.util.ArrayList;
import java.util.List;

/**
 * One block state property a script declared with {@code .property(...)}: an integer range, a boolean or a list of names. Every value is
 * kept as the text the blockstate JSON and {@code world.getBlock(...).properties} use ({@code "2"}, {@code "true"}, {@code "active"}).
 */
public record BlockStateProperty(String name, Kind kind, int min, int max, List<String> values, String defaultValue) {
    public enum Kind {
        INT, BOOL, ENUM
    }

    /** The most values one property may have. */
    public static final int MAX_VALUES = 16;

    static BlockStateProperty ofInt(String name, int min, int max) {
        if (min < 0) {
            throw new IllegalArgumentException("property '" + name + "': the minimum must be 0 or more, got " + min);
        }
        if (max <= min) {
            throw new IllegalArgumentException("property '" + name + "': the maximum must be greater than the minimum, got " + min + " to " + max);
        }
        if (max - min + 1 > MAX_VALUES) {
            throw new IllegalArgumentException("property '" + name + "' would have " + (max - min + 1) + " values; the most is " + MAX_VALUES);
        }
        List<String> values = new ArrayList<>();
        for (int i = min; i <= max; i++) {
            values.add(Integer.toString(i));
        }
        return new BlockStateProperty(name, Kind.INT, min, max, List.copyOf(values), Integer.toString(min));
    }

    static BlockStateProperty ofBool(String name, boolean defaultValue) {
        return new BlockStateProperty(name, Kind.BOOL, 0, 1, List.of("false", "true"), Boolean.toString(defaultValue));
    }

    static BlockStateProperty ofEnum(String name, List<String> values) {
        if (values.size() < 2) {
            throw new IllegalArgumentException("property '" + name + "' needs at least two values, got " + values.size());
        }
        if (values.size() > MAX_VALUES) {
            throw new IllegalArgumentException("property '" + name + "' has " + values.size() + " values; the most is " + MAX_VALUES);
        }
        List<String> seen = new ArrayList<>();
        for (String value : values) {
            if (!value.matches("[a-z0-9_]+")) {
                throw new IllegalArgumentException("property '" + name + "': the value '" + value + "' must use only a-z, 0-9 and _");
            }
            if (seen.contains(value)) {
                throw new IllegalArgumentException("property '" + name + "': the value '" + value + "' is listed twice");
            }
            seen.add(value);
        }
        return new BlockStateProperty(name, Kind.ENUM, 0, values.size() - 1, List.copyOf(values), values.get(0));
    }

    /** Whether the text is one of the property's values. */
    public boolean accepts(String value) {
        return values.contains(value);
    }
}
