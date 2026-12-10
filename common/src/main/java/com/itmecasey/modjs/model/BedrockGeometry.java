package com.itmecasey.modjs.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads a Bedrock geometry file (what Blockbench exports as "Bedrock Entity": {@code .geo.json}, box UV) and turns it into the part tree the
 * game's model classes are built from. Coordinates: Bedrock has Y up and absolute pivots, the game's entity models have Y down and offsets from
 * the parent, with the feet at y = 24; X and Z are the same in both.
 */
public final class BedrockGeometry {
    private BedrockGeometry() {
    }

    /** One box of a bone. {@code pivot} and {@code rotation} are only set for a box that is rotated on its own. */
    public record Cube(double[] origin, double[] size, int u, int v, double inflate, boolean mirror, double[] pivot, double[] rotation) {
    }

    public record Bone(String name, String parent, double[] pivot, double[] rotation, boolean mirror, List<Cube> cubes) {
    }

    public record Geometry(String identifier, int textureWidth, int textureHeight, List<Bone> bones) {
    }

    /** One box in the game's terms: from {@code (x, y, z)} relative to the part's origin, with the size and the texture offset. */
    public record Box(float x, float y, float z, float width, float height, float depth, int u, int v, float inflate, boolean mirror) {
    }

    /** A part of the game's model: where it sits relative to its parent (in 1/16 block), how it is rotated (radians), and what it holds. */
    public static final class Part {
        public final String name;
        public final float x;
        public final float y;
        public final float z;
        public final float xRot;
        public final float yRot;
        public final float zRot;
        public final List<Box> boxes = new ArrayList<>();
        public final List<Part> children = new ArrayList<>();

        Part(String name, float x, float y, float z, float xRot, float yRot, float zRot) {
            this.name = name;
            this.x = x;
            this.y = y;
            this.z = z;
            this.xRot = xRot;
            this.yRot = yRot;
            this.zRot = zRot;
        }
    }

    /** The model ready for the game: parts, the texture size, and every bone's part by bone name. */
    public record Model(String identifier, int textureWidth, int textureHeight, List<Part> roots, Map<String, List<String>> paths) {
    }

    // -- reading -------------------------------------------------------------------------------------------------------------

    /** Reads the geometry called {@code identifier} (for example {@code geometry.golem}), or the first one when it is null. */
    public static Geometry parse(JsonObject root, String identifier) {
        List<Geometry> found = new ArrayList<>();
        if (root.has("minecraft:geometry") && root.get("minecraft:geometry").isJsonArray()) {
            for (JsonElement element : root.getAsJsonArray("minecraft:geometry")) {
                JsonObject geometry = element.getAsJsonObject();
                JsonObject description = geometry.has("description") ? geometry.getAsJsonObject("description") : new JsonObject();
                String id = description.has("identifier") ? description.get("identifier").getAsString() : "geometry.unnamed";
                found.add(readGeometry(id, intOf(description, "texture_width", 64), intOf(description, "texture_height", 64), geometry));
            }
        } else {
            // the older format: geometry.<name> keys at the top
            for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                if (entry.getKey().startsWith("geometry.") && entry.getValue().isJsonObject()) {
                    JsonObject geometry = entry.getValue().getAsJsonObject();
                    found.add(readGeometry(entry.getKey(), intOf(geometry, "texturewidth", 64), intOf(geometry, "textureheight", 64), geometry));
                }
            }
        }
        if (found.isEmpty()) {
            throw new IllegalArgumentException("no geometry found (export the model from Blockbench as Bedrock Entity)");
        }
        if (identifier == null) {
            return found.get(0);
        }
        for (Geometry geometry : found) {
            if (geometry.identifier().equals(identifier)) {
                return geometry;
            }
        }
        List<String> names = new ArrayList<>();
        found.forEach(g -> names.add(g.identifier()));
        throw new IllegalArgumentException("the file has no geometry '" + identifier + "' (it has " + names + ")");
    }

    private static int intOf(JsonObject object, String key, int fallback) {
        return object.has(key) && object.get(key).isJsonPrimitive() ? object.get(key).getAsInt() : fallback;
    }

    private static double[] vec(JsonElement element, String what, String where) {
        if (element == null || !element.isJsonArray() || element.getAsJsonArray().size() != 3) {
            throw new IllegalArgumentException(where + ": " + what + " must be a list of three numbers");
        }
        JsonArray array = element.getAsJsonArray();
        return new double[] {array.get(0).getAsDouble(), array.get(1).getAsDouble(), array.get(2).getAsDouble()};
    }

    private static Geometry readGeometry(String id, int width, int height, JsonObject geometry) {
        List<Bone> bones = new ArrayList<>();
        if (!geometry.has("bones") || !geometry.get("bones").isJsonArray()) {
            throw new IllegalArgumentException(id + " has no bones");
        }
        for (JsonElement boneElement : geometry.getAsJsonArray("bones")) {
            JsonObject bone = boneElement.getAsJsonObject();
            String name = bone.get("name").getAsString();
            String where = id + " bone '" + name + "'";
            double[] pivot = bone.has("pivot") ? vec(bone.get("pivot"), "pivot", where) : new double[] {0, 0, 0};
            double[] rotation = bone.has("rotation") ? vec(bone.get("rotation"), "rotation", where) : new double[] {0, 0, 0};
            boolean boneMirror = bone.has("mirror") && bone.get("mirror").getAsBoolean();
            List<Cube> cubes = new ArrayList<>();
            if (bone.has("cubes")) {
                for (JsonElement cubeElement : bone.getAsJsonArray("cubes")) {
                    JsonObject cube = cubeElement.getAsJsonObject();
                    if (!cube.has("uv") || !cube.get("uv").isJsonArray()) {
                        throw new IllegalArgumentException(where + " uses per-face UV; export the model with Box UV (Blockbench: Project, UV Mode: Box UV)");
                    }
                    JsonArray uv = cube.getAsJsonArray("uv");
                    boolean mirror = cube.has("mirror") ? cube.get("mirror").getAsBoolean() : boneMirror;
                    double inflate = cube.has("inflate") ? cube.get("inflate").getAsDouble() : 0.0;
                    double[] cubePivot = cube.has("pivot") ? vec(cube.get("pivot"), "pivot", where) : null;
                    double[] cubeRotation = cube.has("rotation") ? vec(cube.get("rotation"), "rotation", where) : null;
                    cubes.add(new Cube(vec(cube.get("origin"), "origin", where), vec(cube.get("size"), "size", where), uv.get(0).getAsInt(), uv.get(1).getAsInt(),
                        inflate, mirror, cubePivot, cubeRotation));
                }
            }
            bones.add(new Bone(name, bone.has("parent") ? bone.get("parent").getAsString() : null, pivot, rotation, boneMirror, cubes));
        }
        return new Geometry(id, width, height, bones);
    }

    // -- converting ----------------------------------------------------------------------------------------------------------

    /** Builds the game's part tree. {@code paths} maps each bone name to the chain of part names from the root to its part. */
    public static Model convert(Geometry geometry) {
        Map<String, Bone> byName = new LinkedHashMap<>();
        for (Bone bone : geometry.bones()) {
            if (byName.put(bone.name(), bone) != null) {
                throw new IllegalArgumentException(geometry.identifier() + " has two bones called '" + bone.name() + "'");
            }
        }
        Map<String, Part> parts = new LinkedHashMap<>();
        Map<String, List<String>> paths = new LinkedHashMap<>();
        List<Part> roots = new ArrayList<>();
        for (Bone bone : geometry.bones()) {
            Bone parent = bone.parent() == null ? null : byName.get(bone.parent());
            if (bone.parent() != null && parent == null) {
                throw new IllegalArgumentException("bone '" + bone.name() + "' has the parent '" + bone.parent() + "' that does not exist");
            }
            double[] p = bone.pivot();
            // the parent's pivot, or the model's origin at the feet (y = 24 in the game's downward numbering)
            double qx = parent == null ? 0 : parent.pivot()[0];
            double qy = parent == null ? 24 : parent.pivot()[1];
            double qz = parent == null ? 0 : parent.pivot()[2];
            Part part = new Part(bone.name(), (float) (p[0] - qx), (float) (qy - p[1]), (float) (p[2] - qz),
                rad(bone.rotation()[0]), rad(bone.rotation()[1]), rad(bone.rotation()[2]));
            int index = 0;
            for (Cube cube : bone.cubes()) {
                double[] o = cube.origin();
                double[] s = cube.size();
                if (cube.rotation() == null) {
                    part.boxes.add(new Box((float) (o[0] - p[0]), (float) (p[1] - o[1] - s[1]), (float) (o[2] - p[2]), (float) s[0], (float) s[1], (float) s[2],
                        cube.u(), cube.v(), (float) cube.inflate(), cube.mirror()));
                } else {
                    double[] cp = cube.pivot() == null ? p : cube.pivot();
                    double[] cr = cube.rotation();
                    Part rotated = new Part(bone.name() + "__box" + index++, (float) (cp[0] - p[0]), (float) (p[1] - cp[1]), (float) (cp[2] - p[2]),
                        rad(cr[0]), rad(cr[1]), rad(cr[2]));
                    rotated.boxes.add(new Box((float) (o[0] - cp[0]), (float) (cp[1] - o[1] - s[1]), (float) (o[2] - cp[2]), (float) s[0], (float) s[1], (float) s[2],
                        cube.u(), cube.v(), (float) cube.inflate(), cube.mirror()));
                    part.children.add(rotated);
                }
            }
            parts.put(bone.name(), part);
        }
        for (Bone bone : geometry.bones()) {
            Part part = parts.get(bone.name());
            List<String> path = new ArrayList<>();
            Bone at = bone;
            int guard = 0;
            while (at != null) {
                path.add(0, at.name());
                at = at.parent() == null ? null : byName.get(at.parent());
                if (++guard > 1000) {
                    throw new IllegalArgumentException("bone '" + bone.name() + "' is its own ancestor");
                }
            }
            paths.put(bone.name(), path);
            if (bone.parent() == null) {
                roots.add(part);
            } else {
                parts.get(bone.parent()).children.add(part);
            }
        }
        return new Model(geometry.identifier(), geometry.textureWidth(), geometry.textureHeight(), roots, paths);
    }

    private static float rad(double degrees) {
        return (float) Math.toRadians(degrees);
    }
}
