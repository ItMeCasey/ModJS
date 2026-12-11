package com.itmecasey.modjs.registry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Works out which model each state of a block with properties uses: the block's own model, a {@code stateModel} model, or the generated
 * model with the textures of the matching {@code stateTexture} entries. Entries apply in the order the script gave them, so a later one wins.
 */
final class BlockStates {
    private BlockStates() {
    }

    /** What one state draws: a model of the script's choosing, or the generated model with these face textures. */
    record Resolved(String customModel, Map<String, String> faces) {
    }

    /** Every combination of the block's custom properties, in declaration order (one empty combination when there are none). */
    static List<Map<String, String>> combinations(BlockBuilderJS block) {
        List<Map<String, String>> out = new ArrayList<>();
        out.add(new LinkedHashMap<>());
        for (BlockStateProperty property : block.properties()) {
            List<Map<String, String>> next = new ArrayList<>();
            for (Map<String, String> partial : out) {
                for (String value : property.values()) {
                    Map<String, String> copy = new LinkedHashMap<>(partial);
                    copy.put(property.name(), value);
                    next.add(copy);
                }
            }
            out = next;
        }
        return out;
    }

    static Resolved resolve(BlockBuilderJS block, Map<String, String> state) {
        String custom = null;
        Map<String, String> faces = new LinkedHashMap<>(block.faceTextureMap());
        for (BlockStateRule rule : block.stateRules()) {
            if (!rule.matches(state)) {
                continue;
            }
            if (rule.isModel()) {
                custom = rule.model();
                faces = new LinkedHashMap<>(block.faceTextureMap());
            } else {
                if (custom != null) {
                    custom = null;
                    faces = new LinkedHashMap<>(block.faceTextureMap());
                }
                faces = rule.replaceAll() ? new LinkedHashMap<>(rule.textures()) : overlay(faces, rule.textures());
            }
        }
        return new Resolved(custom, faces);
    }

    /** The face textures with some replaced: a broader key ({@code all}, {@code side}, {@code end}) clears the narrower keys it covers. */
    static Map<String, String> overlay(Map<String, String> base, Map<String, String> over) {
        Map<String, String> out = new LinkedHashMap<>(base);
        List<String> keys = new ArrayList<>(over.keySet());
        keys.sort((a, b) -> Boolean.compare(!a.equals("all"), !b.equals("all")));
        for (String key : keys) {
            switch (key) {
                case "all" -> out.clear();
                case "side" -> {
                    out.remove("north");
                    out.remove("south");
                    out.remove("east");
                    out.remove("west");
                }
                case "end" -> {
                    out.remove("top");
                    out.remove("bottom");
                }
                default -> {
                }
            }
            out.put(key, over.get(key));
        }
        return out;
    }
}
