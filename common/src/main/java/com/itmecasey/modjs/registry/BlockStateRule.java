package com.itmecasey.modjs.registry;

import java.util.List;
import java.util.Map;

/**
 * A {@code stateModel} or {@code stateTexture} entry: the property values it matches (each property may list several accepted values)
 * and either a model id or face textures. {@code replaceAll} is true when one texture id covers every face.
 */
public record BlockStateRule(Map<String, List<String>> when, String model, Map<String, String> textures, boolean replaceAll) {
    public boolean isModel() {
        return model != null;
    }

    /** Whether a state, given as property name to value text, matches every condition of this rule. */
    public boolean matches(Map<String, String> state) {
        for (Map.Entry<String, List<String>> condition : when.entrySet()) {
            if (!condition.getValue().contains(state.get(condition.getKey()))) {
                return false;
            }
        }
        return true;
    }
}
