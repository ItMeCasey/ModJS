package com.itmecasey.modjs.registry;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.modjs.model.BedrockAnimation;
import com.itmecasey.modjs.model.BedrockGeometry;
import com.itmecasey.modjs.model.EntityModels;
import com.itmecasey.modjs.pack.GeneratedData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Reads the model and animation files of an entity from the generated assets. A file that is missing or wrong is reported and the entity keeps the game's model. */
final class EntityModelLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");

    private EntityModelLoader() {
    }

    private static JsonObject read(GeneratedData data, String fileId, String entity, String what) {
        int colon = fileId.indexOf(':');
        byte[] bytes = data.get(fileId.substring(0, colon), fileId.substring(colon + 1));
        if (bytes == null) {
            LOGGER.warn("[entities] {}: the {} file {} was not found in the assets folder", entity, what, fileId);
            return null;
        }
        try {
            return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (RuntimeException e) {
            LOGGER.warn("[entities] {}: the {} file {} is not valid JSON: {}", entity, what, fileId, e.getMessage());
            return null;
        }
    }

    /** Loads the entity's model (and animations) into {@code out} under its id; returns the bundle, or null when it has no usable custom model. */
    static EntityModels.Bundle load(GeneratedData data, EntityBuilderJS entity, Map<String, EntityModels.Bundle> out) {
        if (!entity.hasGeometry()) {
            return null;
        }
        JsonObject geometryJson = read(data, entity.geometryFile(), entity.fullId(), "model");
        if (geometryJson == null) {
            return null;
        }
        BedrockGeometry.Model model;
        try {
            model = BedrockGeometry.convert(BedrockGeometry.parse(geometryJson, entity.geometryName()));
        } catch (RuntimeException e) {
            LOGGER.warn("[entities] {}: the model {} cannot be used: {}", entity.fullId(), entity.geometryFile(), e.getMessage());
            return null;
        }
        BedrockAnimation.StateSet animations = new BedrockAnimation.StateSet(null, null, null);
        if (entity.animationsFile() != null) {
            JsonObject animationJson = read(data, entity.animationsFile(), entity.fullId(), "animation");
            if (animationJson != null) {
                try {
                    animations = states(entity, BedrockAnimation.parse(animationJson), model);
                } catch (RuntimeException e) {
                    LOGGER.warn("[entities] {}: the animations {} cannot be used: {}", entity.fullId(), entity.animationsFile(), e.getMessage());
                }
            }
        }
        EntityModels.Bundle bundle = new EntityModels.Bundle(model, animations);
        out.put(entity.fullId(), bundle);
        return bundle;
    }

    private static BedrockAnimation.StateSet states(EntityBuilderJS entity, Map<String, BedrockAnimation.Clip> clips, BedrockGeometry.Model model) {
        BedrockAnimation.Clip idle = pick(entity, clips, "idle");
        BedrockAnimation.Clip walk = pick(entity, clips, "walk");
        BedrockAnimation.Clip attack = pick(entity, clips, "attack");
        BedrockAnimation.StateSet set = new BedrockAnimation.StateSet(idle, walk, attack);
        for (String bone : set.bones()) {
            if (!model.paths().containsKey(bone)) {
                LOGGER.warn("[entities] {}: an animation moves the bone '{}' that the model does not have", entity.fullId(), bone);
            }
        }
        return set;
    }

    private static BedrockAnimation.Clip pick(EntityBuilderJS entity, Map<String, BedrockAnimation.Clip> clips, String state) {
        String chosen = entity.animationName(state);
        if (chosen != null) {
            BedrockAnimation.Clip clip = clips.get(chosen);
            if (clip == null) {
                LOGGER.warn("[entities] {}: the {} animation '{}' is not in the file (it has {})", entity.fullId(), state, chosen, clips.keySet());
            }
            return clip;
        }
        for (Map.Entry<String, BedrockAnimation.Clip> entry : clips.entrySet()) {
            String name = entry.getKey().toLowerCase(java.util.Locale.ROOT);
            if (name.endsWith("." + state) || name.endsWith("_" + state) || name.equals(state)) {
                return entry.getValue();
            }
        }
        return null;
    }
}
