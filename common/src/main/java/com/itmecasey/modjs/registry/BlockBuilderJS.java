package com.itmecasey.modjs.registry;

import com.itmecasey.modjs.client.TitleScreenConfig;
import com.itmecasey.modjs.json.JsonUtil;
import org.mozilla.javascript.Function;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Configuration for a block created by {@code StartupEvents.registry('block', ...)}. */
public final class BlockBuilderJS {
    private final String id;
    private final String namespace;
    private String displayName;
    private float hardness = 1.5f;
    private float resistance = 6.0f;
    private int lightLevel;
    private boolean requiresTool;
    private String texture;
    private String tab = "minecraft:building_blocks";
    private boolean noItem;
    private boolean dropsNothing;
    private String type = "basic";
    private String unifyTag;
    private String dropItem;
    private int containerRows;
    private final Map<String, String> faceTextures = new LinkedHashMap<>();
    private String model;
    private boolean entity;
    private final List<int[]> slotPositions = new ArrayList<>();
    private final List<Boolean> slotOutput = new ArrayList<>();
    private final List<java.util.Set<String>> slotAccepts = new ArrayList<>();
    private final List<Boolean> slotNoExtract = new ArrayList<>();
    /** Slots each world face exposes to hoppers and pipes, keyed by the lower case face name; null when {@code sides} was not given (every face exposes every slot). */
    private Map<String, int[]> sides;
    private int stackLimit = 64;
    private final List<String> valueNames = new ArrayList<>();
    private Function tickFunction;
    private int tickInterval = 1;
    private boolean staggerTicks;
    private boolean noOcclusion;
    private boolean noCollision;
    private final List<double[]> shapeBoxes = new ArrayList<>();
    private String renderType;
    private Function buttonFunction;
    private Function screenFunction;
    private TitleScreenConfig screenConfig;
    private final List<BlockStateProperty> stateProperties = new ArrayList<>();
    private final List<BlockStateRule> stateRules = new ArrayList<>();

    /** The most block states one block may have (every combination of its properties, times four when it turns to face the player). */
    public static final int MAX_STATES = 1024;

    private static final List<String> FACE_KEYS = List.of("all", "top", "bottom", "side", "north", "south", "east", "west", "front", "end");
    private static final List<String> MODELS = List.of("cube_all", "cube", "cube_column", "cube_bottom_top", "orientable");

    BlockBuilderJS(String rawId) {
        RegistryNames.Id parsed = RegistryNames.parse(rawId);
        this.namespace = parsed.namespace();
        this.id = parsed.path();
    }

    /** The path part of the id ({@code ruby} in {@code mypack:ruby}). */
    public String id() {
        return id;
    }

    /** The namespace it is registered in ({@code modjs} unless the script gave one). */
    public String namespace() {
        return namespace;
    }

    /** The full registry id, such as {@code mypack:ruby}. */
    public String fullId() {
        return namespace + ":" + id;
    }

    public String displayName() {
        return displayName != null ? displayName : RegistryNames.titleCase(id);
    }

    public float hardness() {
        return hardness;
    }

    public float resistance() {
        return resistance;
    }

    public int lightLevel() {
        return lightLevel;
    }

    public boolean requiresTool() {
        return requiresTool;
    }

    public String texture() {
        return texture != null ? texture : namespace + ":block/" + id;
    }

    public String tab() {
        return tab;
    }

    public boolean isNoItem() {
        return noItem;
    }

    /** Rows (1 to 6) of nine slots when this block is a storage container, or 0. */
    public int containerRows() {
        return containerRows;
    }

    /**
     * Makes the block a storage container like a chest, with {@code rows} rows of nine slots. Right-click opens it; its items
     * drop when it is broken. Readable and writable from scripts through {@code event.blockEntity}.
     */
    public BlockBuilderJS container(int rows) {
        if (rows < 1 || rows > 6) {
            throw new IllegalArgumentException("container rows must be 1 to 6, got " + rows);
        }
        this.containerRows = rows;
        return this;
    }

    // -- per-face textures and model -----------------------------------------------------------------------------

    /**
     * Textures per face: {@code {top, bottom, side, north, south, east, west, all}} ({@code front} is {@code north}, {@code end} is
     * {@code top} and {@code bottom}). The most specific key wins: {@code north} over {@code side} over {@code all}.
     */
    public BlockBuilderJS textures(Object faces) {
        if (!(faces instanceof org.mozilla.javascript.ScriptableObject object)) {
            throw new IllegalArgumentException("textures needs an object such as { top: 'mymod:block/top', side: 'mymod:block/side' }");
        }
        for (Object key : object.getIds()) {
            String name = String.valueOf(key);
            if (!FACE_KEYS.contains(name)) {
                throw new IllegalArgumentException("Unknown texture face '" + name + "'; use " + String.join(", ", FACE_KEYS));
            }
            Object value = JsonUtil.property(object, name);
            if (value != null && !(value instanceof org.mozilla.javascript.Undefined)) {
                faceTextures.put(name.equals("front") ? "north" : name, String.valueOf(value));
            }
        }
        return this;
    }

    /** The texture for one face ({@code up}, {@code down}, {@code north}, {@code south}, {@code east}, {@code west}) after the fallbacks. */
    public String faceTexture(String face) {
        return faceTexture(face, faceTextures);
    }

    /** Like {@link #faceTexture(String)} for another set of face textures, such as the ones a {@code stateTexture} rule produces. */
    String faceTexture(String face, Map<String, String> faces) {
        String specific = switch (face) {
            case "up" -> firstOf(faces, "top", "end");
            case "down" -> firstOf(faces, "bottom", "end");
            default -> faces.get(face);
        };
        if (specific != null) {
            return specific;
        }
        if (!face.equals("up") && !face.equals("down") && faces.containsKey("side")) {
            return faces.get("side");
        }
        return fallbackTexture(faces);
    }

    private static String firstOf(Map<String, String> faces, String a, String b) {
        return faces.containsKey(a) ? faces.get(a) : faces.get(b);
    }

    private String fallbackTexture(Map<String, String> faces) {
        if (faces.containsKey("all")) {
            return faces.get("all");
        }
        if (texture != null) {
            return texture;
        }
        if (!faces.isEmpty()) {
            return faces.values().iterator().next();
        }
        return texture();
    }

    /** The per-face textures the script gave, by face key. */
    Map<String, String> faceTextureMap() {
        return java.util.Collections.unmodifiableMap(faceTextures);
    }

    public boolean hasFaceTextures() {
        return !faceTextures.isEmpty();
    }

    /** Model name: one of cube_all, cube, cube_column, cube_bottom_top, orientable, or a model id supplied by the script. */
    public BlockBuilderJS model(String model) {
        if (!MODELS.contains(model) && !model.contains("/")) {
            throw new IllegalArgumentException("Unknown model '" + model + "'; use " + String.join(", ", MODELS) + " or a model id such as mymod:block/thing");
        }
        if (model.contains("/") && !stateRules.stream().allMatch(BlockStateRule::isModel)) {
            throw new IllegalArgumentException("model('" + model + "') cannot be combined with stateTexture: a model of your own has its own textures; use stateModel for it");
        }
        this.model = model;
        checkStateCount();
        return this;
    }

    /** The chosen model, or the default for the textures given. */
    public String modelName() {
        return modelName(faceTextures);
    }

    /** The model name for another set of face textures (the chosen model still wins when the script named one). */
    String modelName(Map<String, String> faces) {
        if (model != null) {
            return model;
        }
        if (faces.isEmpty() || (faces.size() == 1 && faces.containsKey("all"))) {
            return "cube_all";
        }
        boolean onlyColumn = faces.keySet().stream().allMatch(k -> k.equals("top") || k.equals("bottom") || k.equals("side") || k.equals("end"));
        if (onlyColumn) {
            if (faces.containsKey("end")) {
                return "cube_column";
            }
            if (faces.containsKey("top") && faces.containsKey("bottom") && faces.containsKey("side")) {
                return "cube_bottom_top";
            }
        }
        return "cube";
    }

    /** True when {@link #modelName()} is a model file the script supplies instead of one of the built-in parents. */
    public boolean hasCustomModel() {
        return model != null && model.contains("/");
    }

    /** The block turns to face the player and has a {@code facing} property. */
    public boolean isOrientable() {
        return "orientable".equals(model);
    }

    // -- look and shape ------------------------------------------------------------------------------------------------

    /** Neighbors are not hidden by this block's faces; needed for see-through blocks (glass, ghost blocks). */
    public BlockBuilderJS noOcclusion() {
        this.noOcclusion = true;
        return this;
    }

    public boolean isNoOcclusion() {
        return noOcclusion;
    }

    /** Entities walk through the block. */
    public BlockBuilderJS noCollision() {
        this.noCollision = true;
        return this;
    }

    public boolean isNoCollision() {
        return noCollision;
    }

    /**
     * The outline and collision of the block as boxes in pixel units (0 to 16): {@code shape([[0, 0, 0, 16, 8, 16]])} is a bottom slab.
     * A single box may be given flat: {@code shape([0, 0, 0, 16, 8, 16])}.
     */
    public BlockBuilderJS shape(Object boxes) {
        if (!(boxes instanceof List<?> list) || list.isEmpty()) {
            throw new IllegalArgumentException("shape needs a list of boxes, for example shape([[0, 0, 0, 16, 8, 16]])");
        }
        List<double[]> parsed = new ArrayList<>();
        if (list.get(0) instanceof Number) {
            parsed.add(box(list));
        } else {
            for (Object entry : list) {
                if (!(entry instanceof List<?> inner)) {
                    throw new IllegalArgumentException("every box in shape must be a list of six numbers");
                }
                parsed.add(box(inner));
            }
        }
        shapeBoxes.clear();
        shapeBoxes.addAll(parsed);
        return this;
    }

    private static double[] box(List<?> values) {
        if (values.size() != 6) {
            throw new IllegalArgumentException("a box in shape needs six numbers: x1, y1, z1, x2, y2, z2");
        }
        double[] out = new double[6];
        for (int i = 0; i < 6; i++) {
            if (!(values.get(i) instanceof Number n)) {
                throw new IllegalArgumentException("a box in shape needs six numbers: x1, y1, z1, x2, y2, z2");
            }
            out[i] = Math.max(0, Math.min(16, n.doubleValue()));
        }
        return out;
    }

    public boolean hasShape() {
        return !shapeBoxes.isEmpty();
    }

    public List<double[]> shapeBoxes() {
        return shapeBoxes;
    }

    /**
     * How the generated model is drawn: {@code solid}, {@code cutout} (see-through pixels, like leaves) or {@code translucent} (blended,
     * like stained glass). It goes into the generated model; a model of your own sets {@code render_type} itself.
     */
    public BlockBuilderJS renderType(String type) {
        if (!List.of("solid", "cutout", "cutout_mipped", "translucent").contains(type)) {
            throw new IllegalArgumentException("renderType must be solid, cutout, cutout_mipped or translucent, got '" + type + "'");
        }
        this.renderType = "minecraft:" + type;
        return this;
    }

    /** The render type id for the generated model, or null for the default. */
    public String renderTypeId() {
        return renderType;
    }

    // -- block state properties ----------------------------------------------------------------------------------------

    /**
     * Adds an integer property with an inclusive range ({@code property('age', 0, 3)}; at most 16 values, the minimum is the default).
     * The name uses only {@code a-z} and {@code _}; {@code facing} belongs to {@code model('orientable')}.
     */
    public BlockBuilderJS property(String name, Object min, Object max) {
        checkPropertyName(name);
        if (!isWhole(min) || !isWhole(max)) {
            throw new IllegalArgumentException("property('" + name + "', min, max) needs two whole numbers, for example property('" + name + "', 0, 3)");
        }
        return addProperty(BlockStateProperty.ofInt(name, ((Number) min).intValue(), ((Number) max).intValue()));
    }

    /**
     * Adds a property with a boolean default ({@code property('lit', false)}) or a list of names ({@code property('mode', ['idle', 'active'])},
     * the first is the default).
     */
    public BlockBuilderJS property(String name, Object values) {
        checkPropertyName(name);
        Object plain = JsonUtil.unwrap(values);
        if (plain instanceof Boolean flag) {
            return addProperty(BlockStateProperty.ofBool(name, flag));
        }
        if (plain instanceof List<?> list) {
            List<String> names = new ArrayList<>();
            for (Object entry : list) {
                names.add(String.valueOf(entry));
            }
            return addProperty(BlockStateProperty.ofEnum(name, names));
        }
        throw new IllegalArgumentException("property('" + name + "', ...) needs a boolean default such as false, a list of names such as ['idle', 'active'], or a min and a max such as 0, 3");
    }

    private static boolean isWhole(Object value) {
        return value instanceof Number number && number.doubleValue() == Math.rint(number.doubleValue());
    }

    private void checkPropertyName(String name) {
        if (name == null || !name.matches("[a-z_]+")) {
            throw new IllegalArgumentException("Invalid property name '" + name + "': use only a-z and _");
        }
        if (name.equals("facing")) {
            throw new IllegalArgumentException("The property name 'facing' is reserved for model('orientable'), which adds it; pick another name such as 'direction'");
        }
        if (!type.equals("basic")) {
            throw new IllegalArgumentException("Block '" + id + "' is a " + type + ", which has properties of its own; custom properties work on basic blocks");
        }
        for (BlockStateProperty existing : stateProperties) {
            if (existing.name().equals(name)) {
                throw new IllegalArgumentException("Block '" + id + "' already has a property named '" + name + "'");
            }
        }
    }

    private BlockBuilderJS addProperty(BlockStateProperty property) {
        stateProperties.add(property);
        try {
            checkStateCount();
        } catch (IllegalArgumentException e) {
            stateProperties.remove(property);
            throw e;
        }
        return this;
    }

    private void checkStateCount() {
        long count = isOrientable() ? 4 : 1;
        for (BlockStateProperty property : stateProperties) {
            count *= property.values().size();
        }
        if (count > MAX_STATES) {
            throw new IllegalArgumentException("Block '" + id + "' would have " + count + " states; the most is " + MAX_STATES + ". Use fewer or smaller properties.");
        }
    }

    /** The custom properties the script declared, in order. */
    public List<BlockStateProperty> properties() {
        return java.util.Collections.unmodifiableList(stateProperties);
    }

    public boolean hasProperties() {
        return !stateProperties.isEmpty();
    }

    /** The named property, or null. */
    public BlockStateProperty stateProperty(String name) {
        for (BlockStateProperty property : stateProperties) {
            if (property.name().equals(name)) {
                return property;
            }
        }
        return null;
    }

    /**
     * Uses another model for the states that match: {@code stateModel({ age: 3 }, 'modjs:block/ruby_crop_ripe')}. A property may list
     * several values ({@code { age: [2, 3] }}). States no entry matches use the block's own model; when several entries match, the later one wins.
     */
    public BlockBuilderJS stateModel(Object when, String model) {
        Map<String, List<String>> conditions = parseConditions("stateModel", when);
        if (model == null || !model.contains("/")) {
            throw new IllegalArgumentException("stateModel needs a model id such as mymod:block/thing, got '" + model + "'");
        }
        stateRules.add(new BlockStateRule(conditions, model.contains(":") ? model : namespace + ":" + model, null, false));
        return this;
    }

    /**
     * Draws the generated model with other textures for the states that match: {@code stateTexture({ lit: true }, 'modjs:block/lamp_on')}
     * for every face, or an object of faces ({@code { top: ..., side: ... }}) that changes only those. Several matching entries add up;
     * when they set the same face, the later one wins. Not available with {@code model('mod:block/thing')}: use {@code stateModel}.
     */
    public BlockBuilderJS stateTexture(Object when, Object textures) {
        Map<String, List<String>> conditions = parseConditions("stateTexture", when);
        if (hasCustomModel()) {
            throw new IllegalArgumentException("stateTexture changes the generated model, but block '" + id + "' uses its own model '" + model + "'; use stateModel instead");
        }
        Object plain = JsonUtil.unwrap(textures);
        Map<String, String> faces = new LinkedHashMap<>();
        boolean replaceAll = false;
        if (plain instanceof String || plain instanceof CharSequence) {
            faces.put("all", String.valueOf(plain));
            replaceAll = true;
        } else if (textures instanceof org.mozilla.javascript.ScriptableObject object && !(textures instanceof List)) {
            for (Object key : object.getIds()) {
                String name = String.valueOf(key);
                if (!FACE_KEYS.contains(name)) {
                    throw new IllegalArgumentException("Unknown texture face '" + name + "'; use " + String.join(", ", FACE_KEYS));
                }
                Object value = JsonUtil.property(object, name);
                if (value != null && !(value instanceof org.mozilla.javascript.Undefined)) {
                    faces.put(name.equals("front") ? "north" : name, String.valueOf(value));
                }
            }
            if (faces.isEmpty()) {
                throw new IllegalArgumentException("stateTexture needs at least one texture");
            }
        } else {
            throw new IllegalArgumentException("stateTexture needs a texture id such as 'mymod:block/lamp_on' or an object such as { top: 'mymod:block/top' }");
        }
        stateRules.add(new BlockStateRule(conditions, null, faces, replaceAll));
        return this;
    }

    private Map<String, List<String>> parseConditions(String call, Object when) {
        if (!(when instanceof org.mozilla.javascript.ScriptableObject object) || when instanceof List) {
            throw new IllegalArgumentException(call + " needs the property values to match as an object, for example { age: 3 }");
        }
        Map<String, List<String>> out = new LinkedHashMap<>();
        for (Object key : object.getIds()) {
            String name = String.valueOf(key);
            BlockStateProperty property = stateProperty(name);
            if (property == null) {
                throw new IllegalArgumentException(call + ": block '" + id + "' has no property '" + name + "'; declare it with property(...) first"
                    + (stateProperties.isEmpty() ? "" : " (it has " + stateProperties.stream().map(BlockStateProperty::name).toList() + ")"));
            }
            Object raw = JsonUtil.unwrap(JsonUtil.property(object, name));
            List<String> accepted = new ArrayList<>();
            if (raw instanceof List<?> list) {
                for (Object entry : list) {
                    accepted.add(stateValue(entry));
                }
            } else {
                accepted.add(stateValue(raw));
            }
            if (accepted.isEmpty()) {
                throw new IllegalArgumentException(call + ": the list of values for '" + name + "' is empty");
            }
            for (String value : accepted) {
                if (!property.accepts(value)) {
                    throw new IllegalArgumentException(call + ": '" + value + "' is not a value of property '" + name + "'; use " + property.values());
                }
            }
            out.put(name, accepted);
        }
        if (out.isEmpty()) {
            throw new IllegalArgumentException(call + " needs at least one property value to match, for example { age: 3 }");
        }
        return out;
    }

    /** A script value as the text a block state uses: {@code 3.0} and {@code 3} become {@code "3"}, booleans {@code "true"}. */
    public static String stateValue(Object value) {
        Object plain = JsonUtil.unwrap(value);
        if (plain instanceof Number number && number.doubleValue() == Math.rint(number.doubleValue())) {
            return Long.toString(number.longValue());
        }
        return String.valueOf(plain);
    }

    /** The {@code stateModel} and {@code stateTexture} entries in the order the script gave them. */
    public List<BlockStateRule> stateRules() {
        return java.util.Collections.unmodifiableList(stateRules);
    }

    // -- block entity, inventory, screen ------------------------------------------------------------------------------

    /** True for blocks with a block entity of their own (from {@code inventory()}, {@code entity()}, ticks or a screen). */
    public boolean hasEntity() {
        return entity || !slotPositions.isEmpty() || tickFunction != null || buttonFunction != null || screenFunction != null;
    }

    /** True when the block has slots the script defined (as opposed to the chest-style {@link #container(int)}). */
    public boolean hasScriptInventory() {
        return !slotPositions.isEmpty();
    }

    /** Gives the block a block entity with a data map but no slots. */
    public BlockBuilderJS entity() {
        this.entity = true;
        return this;
    }

    /**
     * Gives the block a block entity with slots and a menu. Options: {@code slots} (a count, laid out in a row, or a list of
     * {@code {x, y}} positions from the top left of the screen), {@code stackLimit} (default 64), {@code values} (names of integers
     * kept with the block and sent to an open screen). A slot may also say {@code output: true} (players and {@code be.insert} never put
     * items in it; scripts fill it with {@code setItem}) or {@code accepts: ['mod:item', ...]} (only those items go in), or
     * {@code noExtract: true} (hoppers and pipes cannot take items out; players can). {@code sides} maps absolute world faces
     * ({@code down}/{@code bottom}, {@code up}/{@code top}, {@code north}, {@code south}, {@code east}, {@code west}) to the slot indices
     * that face exposes to automation; a face not listed exposes nothing, and without {@code sides} every face exposes every slot.
     */
    public BlockBuilderJS inventory(Object options) {
        this.entity = true;
        Object slots = options == null ? null : JsonUtil.unwrap(JsonUtil.property(options, "slots"));
        slotPositions.clear();
        slotOutput.clear();
        slotAccepts.clear();
        slotNoExtract.clear();
        sides = null;
        if (slots instanceof Number count) {
            int n = count.intValue();
            if (n < 1 || n > 54) {
                throw new IllegalArgumentException("inventory slots must be 1 to 54, got " + n);
            }
            int perRow = Math.min(n, 9);
            for (int i = 0; i < n; i++) {
                slotPositions.add(new int[] {8 + (i % 9) * 18 + (9 - perRow) * 9, 18 + (i / 9) * 18});
                slotOutput.add(false);
                slotAccepts.add(java.util.Set.of());
                slotNoExtract.add(false);
            }
        } else if (slots instanceof List<?> list) {
            for (Object entry : list) {
                Object x = JsonUtil.property(entry, "x");
                Object y = JsonUtil.property(entry, "y");
                if (!(x instanceof Number) || !(y instanceof Number)) {
                    throw new IllegalArgumentException("each slot needs numbers x and y, for example { x: 56, y: 17 }");
                }
                slotPositions.add(new int[] {((Number) x).intValue(), ((Number) y).intValue()});
                slotOutput.add(Boolean.TRUE.equals(JsonUtil.unwrap(JsonUtil.property(entry, "output"))));
                Object accepts = JsonUtil.unwrap(JsonUtil.property(entry, "accepts"));
                java.util.Set<String> ids = new java.util.LinkedHashSet<>();
                if (accepts instanceof List<?> acceptList) {
                    for (Object id : acceptList) {
                        ids.add(String.valueOf(id));
                    }
                }
                slotAccepts.add(ids);
                slotNoExtract.add(Boolean.TRUE.equals(JsonUtil.unwrap(JsonUtil.property(entry, "noExtract"))));
            }
            if (slotPositions.isEmpty() || slotPositions.size() > 54) {
                throw new IllegalArgumentException("inventory slots must be 1 to 54");
            }
        } else {
            throw new IllegalArgumentException("inventory needs slots: a number or a list of { x, y }");
        }
        parseSides(JsonUtil.property(options, "sides"));
        Object limit = JsonUtil.property(options, "stackLimit");
        if (limit instanceof Number n) {
            stackLimit = Math.max(1, Math.min(99, n.intValue()));
        }
        Object values = JsonUtil.unwrap(JsonUtil.property(options, "values"));
        valueNames.clear();
        if (values instanceof List<?> names) {
            for (Object name : names) {
                valueNames.add(String.valueOf(name));
            }
        }
        return this;
    }

    /** Canonical lower case face name of a {@code sides} key, or null when it is not a face. */
    static String faceName(String key) {
        return switch (key.toLowerCase(java.util.Locale.ROOT)) {
            case "down", "bottom" -> "down";
            case "up", "top" -> "up";
            case "north" -> "north";
            case "south" -> "south";
            case "east" -> "east";
            case "west" -> "west";
            default -> null;
        };
    }

    private void parseSides(Object raw) {
        if (raw == null || raw instanceof org.mozilla.javascript.Undefined) {
            return;
        }
        if (!(raw instanceof org.mozilla.javascript.Scriptable table) || raw instanceof List) {
            throw new IllegalArgumentException("inventory option 'sides' must be an object like { top: [0], bottom: [1] }");
        }
        Map<String, int[]> parsed = new LinkedHashMap<>();
        for (String face : List.of("down", "up", "north", "south", "east", "west")) {
            parsed.put(face, new int[0]);
        }
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (Object id : table.getIds()) {
            String key = String.valueOf(id);
            String face = faceName(key);
            if (face == null) {
                throw new IllegalArgumentException("inventory option 'sides' has an unknown face '" + key
                    + "'; use down (or bottom), up (or top), north, south, east or west");
            }
            if (!seen.add(face)) {
                throw new IllegalArgumentException("inventory option 'sides' lists the " + face + " face twice (" + key + ")");
            }
            Object value = JsonUtil.unwrap(table.get(key, table));
            if (!(value instanceof List<?> indices)) {
                throw new IllegalArgumentException("inventory option 'sides." + key + "' must be a list of slot indices, for example [0, 1]");
            }
            java.util.LinkedHashSet<Integer> slots = new java.util.LinkedHashSet<>();
            for (Object entry : indices) {
                Object number = JsonUtil.unwrap(entry);
                if (!(number instanceof Number n) || n.doubleValue() != Math.rint(n.doubleValue())) {
                    throw new IllegalArgumentException("inventory option 'sides." + key + "' has '" + number + "', which is not a slot index");
                }
                int index = n.intValue();
                if (index < 0 || index >= slotPositions.size()) {
                    throw new IllegalArgumentException("inventory option 'sides." + key + "' has slot " + index
                        + " which is out of range; the block has " + slotPositions.size() + " slots (0 to " + (slotPositions.size() - 1) + ")");
                }
                if (!slots.add(index)) {
                    throw new IllegalArgumentException("inventory option 'sides." + key + "' lists slot " + index + " twice");
                }
            }
            parsed.put(face, slots.stream().mapToInt(Integer::intValue).toArray());
        }
        sides = parsed;
    }

    /** Whether {@code sides} was given. Without it every face exposes every slot. */
    public boolean hasSides() {
        return sides != null;
    }

    /** The slot indices a world face ({@code down}, {@code up}, {@code north}, {@code south}, {@code east}, {@code west}) exposes to automation. */
    public int[] slotsForFace(String face) {
        if (sides == null) {
            int[] all = new int[slotPositions.size()];
            for (int i = 0; i < all.length; i++) {
                all[i] = i;
            }
            return all;
        }
        int[] slots = sides.get(face);
        return slots == null ? new int[0] : slots.clone();
    }

    /** Whether the slot is exposed on the face. */
    public boolean faceExposes(String face, int slot) {
        if (sides == null) {
            return slot >= 0 && slot < slotPositions.size();
        }
        int[] slots = sides.get(face);
        if (slots != null) {
            for (int s : slots) {
                if (s == slot) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Automation inserts through a face when the face exposes the slot and the slot rules take the item. */
    public boolean canInsertThroughFace(String face, int slot, String itemId) {
        return faceExposes(face, slot) && slotAccepts(slot, itemId);
    }

    /** Automation extracts through a face when the face exposes the slot and the slot is not {@code noExtract}. */
    public boolean canExtractThroughFace(String face, int slot) {
        return faceExposes(face, slot) && !isSlotNoExtract(slot);
    }

    /** Whether hoppers and pipes may not take items out of the slot (players still can). */
    public boolean isSlotNoExtract(int slot) {
        return slot >= 0 && slot < slotNoExtract.size() && slotNoExtract.get(slot);
    }

    public int slotCount() {
        return slotPositions.size();
    }

    /** Whether the slot is an output slot: players and {@code be.insert} cannot put items in it. */
    public boolean isSlotOutput(int slot) {
        return slot >= 0 && slot < slotOutput.size() && slotOutput.get(slot);
    }

    /** Whether the slot takes this item id: output slots take nothing, and a slot with an {@code accepts} list takes only those. */
    public boolean slotAccepts(int slot, String itemId) {
        if (slot < 0 || slot >= slotAccepts.size() || isSlotOutput(slot)) {
            return false;
        }
        java.util.Set<String> ids = slotAccepts.get(slot);
        return ids.isEmpty() || ids.contains(itemId);
    }

    /** Slot positions as {x, y}, relative to the screen's top left. */
    public List<int[]> slotPositions() {
        return slotPositions;
    }

    public int stackLimit() {
        return stackLimit;
    }

    /** Names of the synced integer values; the index is the slot in the menu's data. */
    public List<String> valueNames() {
        return valueNames;
    }

    /** Runs {@code fn(blockEntity)} on the server every {@code interval} ticks. */
    public BlockBuilderJS onTick(int interval, Function fn) {
        this.tickInterval = Math.max(1, interval);
        this.tickFunction = fn;
        return this;
    }

    public BlockBuilderJS onTick(Function fn) {
        return onTick(1, fn);
    }

    public Function tickFunction() {
        return tickFunction;
    }

    public int tickInterval() {
        return tickInterval;
    }

    /**
     * Spreads {@code onTick} over the interval by block position, so a thousand blocks with {@code onTick(20, ...)} do not all run on
     * the same tick. Each block still runs once per interval. Off by default, so existing scripts keep their timing.
     */
    public BlockBuilderJS stagger(boolean on) {
        this.staggerTicks = on;
        return this;
    }

    public boolean staggerTicks() {
        return staggerTicks;
    }

    /** Runs {@code fn(buttonId, blockEntity, player)} on the server when a screen button with an id is pressed. */
    public BlockBuilderJS onButton(Function fn) {
        this.buttonFunction = fn;
        return this;
    }

    public Function buttonFunction() {
        return buttonFunction;
    }

    /** Defines the block's screen: {@code fn(screen)} gets the same kind of config as {@code ClientEvents.screens}, plus {@code size} and {@code bar}. */
    public BlockBuilderJS screen(Function fn) {
        this.screenFunction = fn;
        this.screenConfig = null;
        return this;
    }

    /** The script's screen definition, built the first time a client needs it, or a default panel when the script gave none. */
    public synchronized TitleScreenConfig screenConfig() {
        if (screenConfig == null) {
            TitleScreenConfig config = TitleScreenConfig.forScreen();
            if (screenFunction != null) {
                try {
                    com.itmecasey.modjs.script.ModJSContextFactory.INSTANCE.call(cx ->
                        screenFunction.call(cx, screenFunction.getParentScope(), screenFunction.getParentScope(), new Object[] {config}));
                } catch (Throwable t) {
                    // Throwable, not only RhinoException: a screen builder can blow the stack or hit the execution budget (ScriptAbortError);
                    // turn any of it into a controlled failure instead of letting a raw Error crash the client render path.
                    throw new IllegalStateException("Screen of block '" + id + "' failed: " + t, t);
                }
            }
            screenConfig = config;
        }
        return screenConfig;
    }

    /** Item id dropped instead of the block itself, or null. */
    public String dropItem() {
        return dropItem;
    }

    /** Drops this item (for example {@code "minecraft:diamond"}) instead of the block. */
    public BlockBuilderJS drops(String itemId) {
        this.dropItem = itemId.contains(":") ? itemId : "minecraft:" + itemId;
        return this;
    }

    public boolean isDropsNothing() {
        return dropsNothing;
    }

    /** The tag this item is the canonical (unified) version of, or null. */
    public String unifyTag() {
        return unifyTag;
    }

    /**
     * Makes this the canonical item for a tag such as {@code "c:ingots/tin"}: it joins the tag and, once data loads,
     * replaces every other item in the tag in recipes, drops and inventories (see {@code Unify}).
     */
    public BlockBuilderJS unify(String tag) {
        String id = tag.startsWith("#") ? tag.substring(1) : tag;
        this.unifyTag = id.contains(":") ? id : "c:" + id;
        return this;
    }

    /** One of basic, slab, stairs, wall, fence. */
    public String type() {
        return type;
    }

    /** Shape of the block: "basic" (default), "slab", "stairs", "wall" or "fence". */
    public BlockBuilderJS type(String type) {
        String t = type.toLowerCase();
        if (!java.util.List.of("basic", "slab", "stairs", "wall", "fence").contains(t)) {
            throw new IllegalArgumentException("Unknown block type '" + type + "'; use basic, slab, stairs, wall or fence");
        }
        if (!t.equals("basic") && !stateProperties.isEmpty()) {
            throw new IllegalArgumentException("Block '" + id + "' has custom properties, which work on basic blocks only; a " + t + " has properties of its own");
        }
        this.type = t;
        return this;
    }

    public BlockBuilderJS displayName(String name) {
        this.displayName = name;
        return this;
    }

    public BlockBuilderJS hardness(double hardness) {
        this.hardness = (float) hardness;
        return this;
    }

    public BlockBuilderJS resistance(double resistance) {
        this.resistance = (float) resistance;
        return this;
    }

    /** Light emitted, 0 to 15. */
    public BlockBuilderJS lightLevel(int level) {
        this.lightLevel = Math.max(0, Math.min(15, level));
        return this;
    }

    public BlockBuilderJS requiresTool(boolean requiresTool) {
        this.requiresTool = requiresTool;
        return this;
    }

    /** Texture id such as {@code "mymod:block/ruby_block"} used on every face. */
    public BlockBuilderJS texture(String texture) {
        this.texture = texture;
        return this;
    }

    public BlockBuilderJS tab(String tabId) {
        this.tab = tabId.contains(":") ? tabId : "minecraft:" + tabId;
        return this;
    }

    /** Skips creating the block item. */
    public BlockBuilderJS noItem() {
        this.noItem = true;
        return this;
    }

    public BlockBuilderJS dropsNothing() {
        this.dropsNothing = true;
        return this;
    }
}
