package com.itmecasey.modjs.registry;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.itmecasey.modjs.pack.GeneratedData;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Writes the blockstate and block model JSON of a plain block (not a slab, stairs, wall or fence): one texture on all faces,
 * a texture per face, a column, an orientable block that turns to face the player, or a model file the script supplies.
 */
final class BlockModels {
    private static final String[][] FACING = {{"north", "0"}, {"east", "90"}, {"south", "180"}, {"west", "270"}};

    private BlockModels() {
    }

    /** The model id a block with a script-supplied model points at, with the default namespace filled in. */
    static String customModelId(BlockBuilderJS block) {
        String model = block.modelName();
        return model.contains(":") ? model : block.namespace() + ":" + model;
    }

    static void write(GeneratedData data, BlockBuilderJS block) {
        final String NS = block.namespace();
        String id = block.id();
        String target = block.hasCustomModel() ? customModelId(block) : NS + ":block/" + id;
        JsonObject variants = new JsonObject();
        // models the state rules need besides the block's own: one generated file per distinct set of textures
        Map<Map<String, String>, String> extra = new LinkedHashMap<>();
        if (block.hasProperties() || block.isOrientable()) {
            for (Map<String, String> combo : BlockStates.combinations(block)) {
                String model = target;
                BlockStates.Resolved resolved = BlockStates.resolve(block, combo);
                if (resolved.customModel() != null) {
                    model = resolved.customModel();
                } else if (!resolved.faces().equals(block.faceTextureMap())) {
                    String name = extra.computeIfAbsent(resolved.faces(), faces -> id + "_state_" + (extra.size() + 1));
                    model = NS + ":block/" + name;
                }
                for (String[] facing : block.isOrientable() ? FACING : new String[][] {{null, "0"}}) {
                    StringBuilder key = new StringBuilder();
                    if (facing[0] != null) {
                        key.append("facing=").append(facing[0]);
                    }
                    for (Map.Entry<String, String> entry : combo.entrySet()) {
                        key.append(key.length() > 0 ? "," : "").append(entry.getKey()).append('=').append(entry.getValue());
                    }
                    variants.add(key.toString(), variant(model, Integer.parseInt(facing[1])));
                }
            }
        } else {
            variants.add("", variant(target, 0));
        }
        JsonObject state = new JsonObject();
        state.add("variants", variants);
        // a blockstate or model file the pack ships for this block (assets/<namespace>/blockstates/<id>.json, models/block/<id>.json) wins
        // over the generated one, so a pack can give a block that turns to face the player its own look and keep the facing property
        if (!data.has(NS, "blockstates/" + id + ".json")) {
            data.putJson(NS, "blockstates/" + id, state);
        }
        if (!block.hasCustomModel() && !data.has(NS, "models/block/" + id + ".json")) {
            data.putJson(NS, "models/block/" + id, model(block));
        }
        for (Map.Entry<Map<String, String>, String> entry : extra.entrySet()) {
            if (!data.has(NS, "models/block/" + entry.getValue() + ".json")) {
                data.putJson(NS, "models/block/" + entry.getValue(), model(block, entry.getKey()));
            }
        }
    }

    private static JsonObject variant(String model, int yRotation) {
        JsonObject variant = new JsonObject();
        variant.addProperty("model", model);
        if (yRotation != 0) {
            variant.addProperty("y", yRotation);
        }
        return variant;
    }

    /** The model JSON for the block's {@link BlockBuilderJS#modelName()} (not for a script-supplied model). */
    static JsonObject model(BlockBuilderJS block) {
        return model(block, block.faceTextureMap());
    }

    /** The model JSON for another set of face textures, as a {@code stateTexture} entry changes them. */
    static JsonObject model(BlockBuilderJS block, Map<String, String> faces) {
        if (block.hasShape()) {
            return shapeModel(block, faces);
        }
        JsonObject textures = new JsonObject();
        String parent;
        switch (block.modelName(faces)) {
            case "cube" -> {
                parent = "minecraft:block/cube";
                textures.addProperty("particle", block.faceTexture("north", faces));
                textures.addProperty("up", block.faceTexture("up", faces));
                textures.addProperty("down", block.faceTexture("down", faces));
                textures.addProperty("north", block.faceTexture("north", faces));
                textures.addProperty("south", block.faceTexture("south", faces));
                textures.addProperty("east", block.faceTexture("east", faces));
                textures.addProperty("west", block.faceTexture("west", faces));
            }
            case "cube_column" -> {
                parent = "minecraft:block/cube_column";
                textures.addProperty("end", block.faceTexture("up", faces));
                textures.addProperty("side", block.faceTexture("north", faces));
            }
            case "cube_bottom_top" -> {
                parent = "minecraft:block/cube_bottom_top";
                textures.addProperty("top", block.faceTexture("up", faces));
                textures.addProperty("bottom", block.faceTexture("down", faces));
                textures.addProperty("side", block.faceTexture("east", faces));
            }
            case "orientable" -> {
                parent = "minecraft:block/orientable_with_bottom";
                textures.addProperty("top", block.faceTexture("up", faces));
                textures.addProperty("bottom", block.faceTexture("down", faces));
                textures.addProperty("front", block.faceTexture("north", faces));
                textures.addProperty("side", block.faceTexture("east", faces));
            }
            default -> {
                parent = "minecraft:block/cube_all";
                textures.addProperty("all", block.faceTexture("north", faces));
            }
        }
        JsonObject model = new JsonObject();
        model.addProperty("parent", parent);
        model.add("textures", textures);
        if (block.renderTypeId() != null) {
            model.addProperty("render_type", block.renderTypeId());
        }
        return model;
    }

    private static final String[] FACES = {"up", "down", "north", "south", "east", "west"};

    /**
     * A model with one cuboid per box of {@link BlockBuilderJS#shapeBoxes()}, each face using the block's texture for that face. Faces
     * on the edge of the block cull against a neighbor that hides them, unless the block is {@code noOcclusion}.
     */
    static JsonObject shapeModel(BlockBuilderJS block) {
        return shapeModel(block, block.faceTextureMap());
    }

    static JsonObject shapeModel(BlockBuilderJS block, Map<String, String> faces) {
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", block.faceTexture("north", faces));
        for (String face : FACES) {
            textures.addProperty(face, block.faceTexture(face, faces));
        }
        JsonArray elements = new JsonArray();
        for (double[] box : block.shapeBoxes()) {
            double x1 = Math.min(box[0], box[3]);
            double y1 = Math.min(box[1], box[4]);
            double z1 = Math.min(box[2], box[5]);
            double x2 = Math.max(box[0], box[3]);
            double y2 = Math.max(box[1], box[4]);
            double z2 = Math.max(box[2], box[5]);
            JsonObject element = new JsonObject();
            element.add("from", numbers(x1, y1, z1));
            element.add("to", numbers(x2, y2, z2));
            JsonObject faceEntries = new JsonObject();
            for (String face : FACES) {
                JsonObject entry = new JsonObject();
                entry.add("uv", uv(face, x1, y1, z1, x2, y2, z2));
                entry.addProperty("texture", "#" + face);
                if (!block.isNoOcclusion()) {
                    boolean onEdge = switch (face) {
                        case "up" -> y2 >= 16;
                        case "down" -> y1 <= 0;
                        case "north" -> z1 <= 0;
                        case "south" -> z2 >= 16;
                        case "east" -> x2 >= 16;
                        default -> x1 <= 0;
                    };
                    if (onEdge) {
                        entry.addProperty("cullface", face);
                    }
                }
                faceEntries.add(face, entry);
            }
            element.add("faces", faceEntries);
            elements.add(element);
        }
        JsonObject model = new JsonObject();
        model.add("textures", textures);
        model.add("elements", elements);
        if (block.renderTypeId() != null) {
            model.addProperty("render_type", block.renderTypeId());
        }
        return model;
    }

    private static JsonArray numbers(double... values) {
        JsonArray array = new JsonArray();
        for (double value : values) {
            array.add(value);
        }
        return array;
    }

    /** The texture window of one face, projected from the box position the way the game does when a face has no uv. */
    private static JsonArray uv(String face, double x1, double y1, double z1, double x2, double y2, double z2) {
        return switch (face) {
            case "up" -> numbers(x1, z1, x2, z2);
            case "down" -> numbers(x1, 16 - z2, x2, 16 - z1);
            case "north" -> numbers(16 - x2, 16 - y2, 16 - x1, 16 - y1);
            case "south" -> numbers(x1, 16 - y2, x2, 16 - y1);
            case "east" -> numbers(16 - z2, 16 - y2, 16 - z1, 16 - y1);
            default -> numbers(z1, 16 - y2, z2, 16 - y1);
        };
    }
}
