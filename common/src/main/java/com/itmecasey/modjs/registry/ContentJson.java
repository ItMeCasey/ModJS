package com.itmecasey.modjs.registry;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.modjs.pack.GeneratedData;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Map;

/**
 * The files behind sound events, particle types, damage types and enchantments: {@code sounds.json}, {@code particles/<id>.json}, the
 * damage type and enchantment data and the default particle picture. No Minecraft classes, so every module shares it.
 */
public final class ContentJson {
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("modjs");

    private ContentJson() {
    }

    // -- sounds ----------------------------------------------------------------------------------------------------------

    /** One {@code sounds.json} entry. */
    static JsonObject soundEntry(SoundEventBuilderJS sound) {
        JsonArray files = new JsonArray();
        for (String file : sound.files()) {
            if (!sound.isStream() && sound.volume() == 1.0f && sound.pitch() == 1.0f) {
                files.add(file);
                continue;
            }
            JsonObject object = new JsonObject();
            object.addProperty("name", file);
            if (sound.isStream()) {
                object.addProperty("stream", true);
            }
            if (sound.volume() != 1.0f) {
                object.addProperty("volume", sound.volume());
            }
            if (sound.pitch() != 1.0f) {
                object.addProperty("pitch", sound.pitch());
            }
            files.add(object);
        }
        JsonObject entry = new JsonObject();
        entry.add("sounds", files);
        if (sound.subtitle() != null) {
            entry.addProperty("subtitle", sound.subtitleKey());
        }
        return entry;
    }

    /**
     * Writes {@code assets/<namespace>/sounds.json} for every namespace that registered sounds. An entry the pack already has under the
     * same name is replaced; the rest of the pack's file is kept. The subtitle lines go to {@code lang}.
     */
    static void writeSounds(GeneratedData data, Collection<SoundEventBuilderJS> sounds, java.util.function.BiConsumer<SoundEventBuilderJS, String> lang) {
        Map<String, JsonObject> files = new java.util.LinkedHashMap<>();
        for (SoundEventBuilderJS sound : sounds) {
            JsonObject json = files.computeIfAbsent(sound.namespace(), namespace -> existingSounds(data, namespace));
            json.add(sound.id(), soundEntry(sound));
            if (sound.subtitle() != null) {
                lang.accept(sound, sound.subtitle());
            }
            for (String file : sound.files()) {
                int colon = file.indexOf(':');
                if (!data.has(file.substring(0, colon), "sounds/" + file.substring(colon + 1) + ".ogg")) {
                    LOGGER.warn("[sound_event] {}: the file assets/{}/sounds/{}.ogg is not in the assets folder, so the sound will be silent",
                        sound.fullId(), file.substring(0, colon), file.substring(colon + 1));
                }
            }
        }
        files.forEach((namespace, json) -> data.putJson(namespace, "sounds", json));
    }

    private static JsonObject existingSounds(GeneratedData data, String namespace) {
        byte[] bytes = data.get(namespace, "sounds.json");
        if (bytes != null) {
            try {
                JsonElement parsed = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8));
                if (parsed.isJsonObject()) {
                    return parsed.getAsJsonObject();
                }
            } catch (RuntimeException e) {
                LOGGER.warn("[sound_event] assets/{}/sounds.json is not valid JSON and is replaced: {}", namespace, e.getMessage());
            }
        }
        return new JsonObject();
    }

    // -- particles -------------------------------------------------------------------------------------------------------

    /**
     * The pictures a particle plays: {@code textures/particle/<id>.png} when the pack has it, else the numbered frames
     * {@code <id>_0.png}, {@code <id>_1.png}, ... as far as they continue, else null.
     */
    static java.util.List<String> particleFrames(GeneratedData data, ParticleTypeBuilderJS particle) {
        String base = "textures/particle/" + particle.id();
        if (data.has(particle.namespace(), base + ".png")) {
            return java.util.List.of(particle.namespace() + ":" + particle.id());
        }
        java.util.List<String> frames = new java.util.ArrayList<>();
        while (data.has(particle.namespace(), base + "_" + frames.size() + ".png")) {
            frames.add(particle.namespace() + ":" + particle.id() + "_" + frames.size());
        }
        return frames.isEmpty() ? null : frames;
    }

    /** Writes {@code particles/<id>.json} and, when the pack has no picture for it, a default one. */
    static void writeParticle(GeneratedData data, ParticleTypeBuilderJS particle) {
        java.util.List<String> frames = particleFrames(data, particle);
        if (frames == null) {
            data.putBytes(particle.namespace(), "textures/particle/" + particle.id() + ".png", defaultParticleTexture());
            frames = java.util.List.of(particle.namespace() + ":" + particle.id());
        }
        JsonArray textures = new JsonArray();
        frames.forEach(textures::add);
        JsonObject json = new JsonObject();
        json.add("textures", textures);
        data.putJson(particle.namespace(), "particles/" + particle.id(), json);
    }

    /** A white four-pointed spark, 8x8, for particles whose pack has no picture. */
    static byte[] defaultParticleTexture() {
        BufferedImage image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        int white = 0xFFFFFFFF;
        int soft = 0xB0FFFFFF;
        for (int i = 0; i < 8; i++) {
            if (i != 3 && i != 4) {
                image.setRGB(i, 3, i == 0 || i == 7 ? soft : white);
                image.setRGB(i, 4, i == 0 || i == 7 ? soft : white);
                image.setRGB(3, i, i == 0 || i == 7 ? soft : white);
                image.setRGB(4, i, i == 0 || i == 7 ? soft : white);
            }
        }
        for (int x = 3; x <= 4; x++) {
            for (int y = 3; y <= 4; y++) {
                image.setRGB(x, y, white);
            }
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            javax.imageio.ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    // -- damage types ----------------------------------------------------------------------------------------------------

    /**
     * The damage type JSON. The fields are the same in every version since 1.19.4 and the folder is {@code damage_type} everywhere (a
     * dynamic registry folder is the registry name, which the 1.21 plural-to-singular rename of recipes and loot tables did not touch).
     */
    static JsonObject damageType(DamageTypeBuilderJS type) {
        JsonObject json = new JsonObject();
        json.addProperty("message_id", type.messageId());
        json.addProperty("scaling", type.scaling());
        json.addProperty("exhaustion", type.exhaustion());
        if (!type.effects().equals("hurt")) {
            json.addProperty("effects", type.effects());
        }
        return json;
    }

    // -- enchantments ----------------------------------------------------------------------------------------------------

    private static JsonElement idSet(EnchantmentBuilderJS.IdSet set) {
        if (set.tag() != null) {
            return new com.google.gson.JsonPrimitive(set.tag());
        }
        JsonArray array = new JsonArray();
        set.ids().forEach(array::add);
        return array;
    }

    private static JsonObject linear(double base, double perLevel) {
        JsonObject value = new JsonObject();
        value.addProperty("type", "minecraft:linear");
        value.addProperty("base", (float) base);
        value.addProperty("per_level_above_first", (float) perLevel);
        return value;
    }

    private static JsonObject cost(EnchantmentBuilderJS.Cost cost) {
        JsonObject json = new JsonObject();
        json.addProperty("base", cost.base());
        json.addProperty("per_level_above_first", cost.perLevelAboveFirst());
        return json;
    }

    /** The enchantment JSON (the 1.21 and newer data format; attribute ids follow the running version, so scripts write them in full). */
    static JsonObject enchantment(EnchantmentBuilderJS e) {
        JsonObject json = new JsonObject();
        JsonObject description = new JsonObject();
        description.addProperty("translate", e.nameKey());
        json.add("description", description);
        json.add("supported_items", idSet(e.supportedItemSet()));
        if (!e.primaryItemSet().isEmpty()) {
            json.add("primary_items", idSet(e.primaryItemSet()));
        }
        if (!e.exclusiveSet().isEmpty()) {
            json.add("exclusive_set", idSet(e.exclusiveSet()));
        }
        json.addProperty("weight", e.weight());
        json.addProperty("max_level", e.maxLevel());
        json.add("min_cost", cost(e.minCost()));
        json.add("max_cost", cost(e.maxCost()));
        json.addProperty("anvil_cost", e.anvilCost());
        JsonArray slots = new JsonArray();
        e.slotGroups().forEach(slots::add);
        json.add("slots", slots);
        JsonObject effects = new JsonObject();
        if (e.hasDamageBonus()) {
            JsonObject add = new JsonObject();
            add.addProperty("type", "minecraft:add");
            add.add("value", linear(e.damageBase(), e.damagePerLevel()));
            JsonObject conditional = new JsonObject();
            conditional.add("effect", add);
            JsonArray list = new JsonArray();
            list.add(conditional);
            effects.add("minecraft:damage", list);
        }
        if (!e.attributes().isEmpty()) {
            JsonArray list = new JsonArray();
            for (EnchantmentBuilderJS.AttributeChange change : e.attributes()) {
                JsonObject object = new JsonObject();
                object.addProperty("id", e.namespace() + ":enchantment." + e.id().replace('/', '.') + "."
                    + change.attribute().substring(change.attribute().indexOf(':') + 1).replace('/', '.'));
                object.addProperty("attribute", change.attribute());
                object.add("amount", linear(change.base(), change.perLevelAboveFirst()));
                object.addProperty("operation", ContentRules.dataOperation(change.operation()));
                list.add(object);
            }
            effects.add("minecraft:attributes", list);
        }
        if (effects.size() > 0) {
            json.add("effects", effects);
        }
        return json;
    }
}
