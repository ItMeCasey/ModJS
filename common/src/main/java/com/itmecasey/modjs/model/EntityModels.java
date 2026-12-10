package com.itmecasey.modjs.model;

import java.util.LinkedHashMap;
import java.util.Map;

/** The custom models and animations the client draws scripted entities with, by entity id; filled when the client assets are built. */
public final class EntityModels {
    private static volatile Map<String, Bundle> models = Map.of();

    private EntityModels() {
    }

    /** A model with its animations (any of the three states may be missing). */
    public record Bundle(BedrockGeometry.Model model, BedrockAnimation.StateSet animations) {
    }

    public static void replaceAll(Map<String, Bundle> next) {
        models = new LinkedHashMap<>(next);
    }

    /** The custom model of an entity, or null when it uses one of the game's models. */
    public static Bundle get(String entityId) {
        return models.get(entityId);
    }
}
