package com.itmecasey.modjs.registry;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.itmecasey.modjs.pack.GeneratedData;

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
        if (block.isOrientable()) {
            for (String[] facing : FACING) {
                variants.add("facing=" + facing[0], variant(target, Integer.parseInt(facing[1])));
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
        if (block.hasShape()) {
            return shapeModel(block);
        }
        JsonObject textures = new JsonObject();
        String parent;
        switch (block.modelName()) {
            case "cube" -> {
                parent = "minecraft:block/cube";
                textures.addProperty("particle", block.faceTexture("north"));
                textures.addProperty("up", block.faceTexture("up"));
                textures.addProperty("down", block.faceTexture("down"));
                textures.addProperty("north", block.faceTexture("north"));
                textures.addProperty("south", block.faceTexture("south"));
                textures.addProperty("east", block.faceTexture("east"));
                textures.addProperty("west", block.faceTexture("west"));
            }
            case "cube_column" -> {
                parent = "minecraft:block/cube_column";
                textures.addProperty("end", block.faceTexture("up"));
                textures.addProperty("side", block.faceTexture("north"));
            }
            case "cube_bottom_top" -> {
                parent = "minecraft:block/cube_bottom_top";
                textures.addProperty("top", block.faceTexture("up"));
                textures.addProperty("bottom", block.faceTexture("down"));
                textures.addProperty("side", block.faceTexture("east"));
            }
            case "orientable" -> {
                parent = "minecraft:block/orientable_with_bottom";
                textures.addProperty("top", block.faceTexture("up"));
                textures.addProperty("bottom", block.faceTexture("down"));
                textures.addProperty("front", block.faceTexture("north"));
                textures.addProperty("side", block.faceTexture("east"));
            }
            default -> {
                parent = "minecraft:block/cube_all";
                textures.addProperty("all", block.faceTexture("north"));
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
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", block.faceTexture("north"));
        for (String face : FACES) {
            textures.addProperty(face, block.faceTexture(face));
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
            JsonObject faces = new JsonObject();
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
                faces.add(face, entry);
            }
            element.add("faces", faces);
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
