package com.itmecasey.modjs.script;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Block-state predicate helper exposed to scripts as the {@code BlockStatePredicate} global.
 * Matches block IDs (with optional {@code [prop=val,...]} state filters), tags ({@code #namespace:tag}),
 * or simple predicates composed with {@code test(blockId)} / {@code test(blockId, props)}.
 */
public final class BlockStatePredicateBinding {
    public static final class Matcher {
        private final String blockId;
        private final String tag;
        private final Map<String, String> properties;
        private final boolean any;
        private final boolean none;

        private Matcher(String blockId, String tag, Map<String, String> properties, boolean any, boolean none) {
            this.blockId = blockId;
            this.tag = tag;
            this.properties = properties;
            this.any = any;
            this.none = none;
        }

        public boolean isAny() {
            return any;
        }

        public boolean isNone() {
            return none;
        }

        public String blockId() {
            return blockId;
        }

        public String tag() {
            return tag;
        }

        public Map<String, String> properties() {
            return properties;
        }

        /** Tests a block ID without state properties. */
        public boolean test(String id) {
            return test(id, Map.of());
        }

        /** Tests a block ID and property map (for tag matchers, callers check tag membership separately). */
        public boolean test(String id, Map<String, String> stateProps) {
            if (any) {
                return true;
            }
            if (none || id == null) {
                return false;
            }
            if (tag != null) {
                return false;
            }
            String normalized = id.contains(":") ? id : "minecraft:" + id;
            if (!normalized.equals(blockId)) {
                return false;
            }
            if (properties.isEmpty()) {
                return true;
            }
            for (Map.Entry<String, String> entry : properties.entrySet()) {
                if (!entry.getValue().equals(stateProps.get(entry.getKey()))) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public String toString() {
            if (any) {
                return "*";
            }
            if (none) {
                return "";
            }
            if (tag != null) {
                return "#" + tag;
            }
            if (properties.isEmpty()) {
                return blockId;
            }
            StringBuilder sb = new StringBuilder(blockId).append('[');
            boolean first = true;
            for (Map.Entry<String, String> entry : properties.entrySet()) {
                if (!first) {
                    sb.append(',');
                }
                sb.append(entry.getKey()).append('=').append(entry.getValue());
                first = false;
            }
            return sb.append(']').toString();
        }
    }

    public Matcher of(String spec) {
        if (spec == null || spec.isBlank()) {
            return none();
        }
        String trimmed = spec.trim();
        if (trimmed.equals("*")) {
            return any();
        }
        if (trimmed.startsWith("#")) {
            String bare = trimmed.substring(1);
            String fullTag = bare.contains(":") ? bare : "minecraft:" + bare;
            return new Matcher(null, fullTag, Map.of(), false, false);
        }
        int bracket = trimmed.indexOf('[');
        if (bracket < 0) {
            String fullId = trimmed.contains(":") ? trimmed : "minecraft:" + trimmed;
            return new Matcher(fullId, null, Map.of(), false, false);
        }
        if (!trimmed.endsWith("]")) {
            throw new IllegalArgumentException("Unclosed property list in BlockStatePredicate: " + spec);
        }
        String rawId = trimmed.substring(0, bracket);
        String fullId = rawId.contains(":") ? rawId : "minecraft:" + rawId;
        String propText = trimmed.substring(bracket + 1, trimmed.length() - 1).trim();
        Map<String, String> props = new LinkedHashMap<>();
        if (!propText.isEmpty()) {
            for (String part : propText.split(",")) {
                int eq = part.indexOf('=');
                if (eq <= 0 || eq == part.length() - 1) {
                    throw new IllegalArgumentException("Invalid property '" + part + "' in BlockStatePredicate: " + spec);
                }
                props.put(part.substring(0, eq).trim(), part.substring(eq + 1).trim());
            }
        }
        return new Matcher(fullId, null, Map.copyOf(props), false, false);
    }

    public Matcher any() {
        return new Matcher(null, null, Map.of(), true, false);
    }

    public Matcher none() {
        return new Matcher(null, null, Map.of(), false, true);
    }
}
