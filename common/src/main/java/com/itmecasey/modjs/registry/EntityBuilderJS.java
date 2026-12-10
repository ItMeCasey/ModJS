package com.itmecasey.modjs.registry;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.itmecasey.modjs.json.JsonUtil;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * An entity type a startup script declares: {@code StartupEvents.registry('entity_type', event => event.create('mypack:ruby_golem')...)}.
 * The platform modules register the type with a generic scripted mob that has the AI preset and attributes set here, a spawn egg, and a
 * renderer that draws one of the game's own models with your texture. Everything else (drops, spawns, events) uses the normal script APIs.
 */
public final class EntityBuilderJS {
    private static final Pattern RESOURCE = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    public static final Set<String> CATEGORIES = Set.of("monster", "creature", "ambient", "water_creature", "water_ambient", "misc");
    public static final Set<String> AI_PRESETS = Set.of("hostile", "neutral", "passive", "none");
    public static final Set<String> MODELS = Set.of("humanoid", "pig");

    /** The built-in goals {@code goal(priority, name, options)} knows, and the built-in target goals {@code target(priority, name, options)} knows. */
    public static final Set<String> GOALS = Set.of("float", "melee_attack", "wander", "look_at_player", "look_around", "panic", "avoid", "leap_at_target");
    public static final Set<String> TARGETS = Set.of("hurt_by", "nearest");
    public static final Set<String> GOAL_FLAGS = Set.of("move", "look", "jump", "target");

    /** The functions of a script-written goal. Each takes the mob helper; {@code canUse} decides when the goal starts. */
    public record ScriptGoal(Function canUse, Function canContinue, Function start, Function tick, Function stop, Set<String> flags) {
    }

    /** One goal or target goal a script added: a built-in one by name with options, or a script one with callbacks. */
    public record GoalSpec(boolean target, int priority, String name, JsonObject options, ScriptGoal script) {
        public double number(String key, double fallback) {
            JsonElement value = options.get(key);
            return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber() ? value.getAsDouble() : fallback;
        }

        public boolean bool(String key, boolean fallback) {
            JsonElement value = options.get(key);
            return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean() ? value.getAsBoolean() : fallback;
        }

        public String string(String key, String fallback) {
            JsonElement value = options.get(key);
            return value != null && value.isJsonPrimitive() ? value.getAsString() : fallback;
        }
    }

    public static final Set<String> MOVEMENTS = Set.of("walk", "fly", "swim");

    public static final Set<String> SPAWN_RULES = Set.of("monster", "animal", "water", "any");

    /** One place the entity spawns naturally: the biomes (ids, {@code #tags}, or a list), how often, and how many at a time. */
    public record SpawnSpec(JsonElement biomes, int weight, int minCount, int maxCount) {
    }

    private final List<SpawnSpec> spawns = new ArrayList<>();
    private String spawnRule;
    private String movement = "walk";
    private boolean categoryChosen;
    private String geometry;
    private String geometryName;
    private String animationFile;
    private final java.util.Map<String, String> animationNames = new java.util.LinkedHashMap<>();
    private final List<GoalSpec> goals = new ArrayList<>();
    private boolean clearGoals;

    private final String fullId;
    private final String namespace;
    private final String path;
    private String displayName;
    private String category = "monster";
    private String ai = "hostile";
    private String model = "humanoid";
    private String texture;
    private float width = 0.6f;
    private float height = 1.95f;
    private double health = 20.0;
    private double speed = 0.25;
    private double attackDamage = 3.0;
    private double followRange = 32.0;
    private double knockbackResistance = 0.0;
    private double armor = 0.0;
    private boolean fireImmune;
    private boolean spawnEgg = true;
    private int eggPrimary = 0x4d6b53;
    private int eggSecondary = 0xb3d9bf;
    private int trackingRange = 8;

    EntityBuilderJS(String fullId) {
        this.fullId = fullId;
        int colon = fullId.indexOf(':');
        this.namespace = fullId.substring(0, colon);
        this.path = fullId.substring(colon + 1);
        this.displayName = RegistryNames.titleCase(path);
    }

    public static EntityBuilderJS of(String id) {
        return new EntityBuilderJS(RegistryNames.parse(id).full());
    }

    // -- script API -----------------------------------------------------------------------------------------------------------

    /** The name shown in game (default: the id, capitalized). The spawn egg is called "<name> Spawn Egg". */
    public EntityBuilderJS name(String name) {
        this.displayName = name;
        return this;
    }

    /** Where it counts for spawn caps: monster (default), creature, ambient, water_creature, water_ambient or misc. */
    public EntityBuilderJS category(String category) {
        this.category = pick(category, CATEGORIES, "category");
        this.categoryChosen = true;
        return this;
    }

    /**
     * How it moves: {@code walk} (the default), {@code fly} (hovers and flies around, takes no fall damage) or {@code swim} (stays in water, swims
     * smoothly, and suffocates on land). Swimmers are in the {@code water_creature} category unless you pick another.
     */
    public EntityBuilderJS movement(String movement) {
        this.movement = pick(movement, MOVEMENTS, "movement");
        if (this.movement.equals("swim") && !categoryChosen) {
            this.category = "water_creature";
        }
        return this;
    }

    /**
     * The behavior preset: {@code hostile} (attacks players on sight, the default), {@code neutral} (fights back when hurt), {@code passive}
     * (wanders and runs from damage) or {@code none} (stands still, for scripts to drive).
     */
    public EntityBuilderJS ai(String ai) {
        this.ai = pick(ai, AI_PRESETS, "ai");
        return this;
    }

    /** The game model that draws it: {@code humanoid} (the zombie model, 64x64 skin) or {@code pig} (the four-legged pig model, 64x32 skin). */
    public EntityBuilderJS model(String model) {
        this.model = pick(model, MODELS, "model");
        return this;
    }

    /** The skin, a texture id such as {@code mypack:textures/entity/golem.png}. Default: {@code <namespace>:textures/entity/<id>.png}. */
    public EntityBuilderJS texture(String texture) {
        if (texture == null || !RESOURCE.matcher(texture).matches() || !texture.endsWith(".png")) {
            throw Context.reportRuntimeError("entity " + fullId + ": the texture must be an id like mypack:textures/entity/golem.png");
        }
        this.texture = texture;
        return this;
    }

    /**
     * Draws the entity with your own model: a Bedrock geometry file exported from Blockbench ("Bedrock Entity", box UV), as an id such as
     * {@code mypack:models/entity/golem.geo.json}, which is {@code modjs/assets/mypack/models/entity/golem.geo.json}. Without this call the game's
     * {@code model(...)} is used. The skin must match the model's texture size.
     */
    public EntityBuilderJS geometry(String file) {
        this.geometry = fileId(file, ".json", "geometry");
        return this;
    }

    /** Which geometry of the file to use when it holds several, for example {@code geometry.golem}. The first one is used by default. */
    public EntityBuilderJS geometryName(String name) {
        this.geometryName = name;
        return this;
    }

    /** The Bedrock animation file (Blockbench: Animate, export as Bedrock Animation), for example {@code mypack:animations/golem.animation.json}. */
    public EntityBuilderJS animations(String file) {
        this.animationFile = fileId(file, ".json", "animations");
        return this;
    }

    /**
     * Picks the animation for a state: {@code animation('walk', 'animation.golem.walk')}. States are {@code idle} (always playing, fades out
     * while walking when there is a walk animation), {@code walk} (blended in by how fast it walks) and {@code attack} (plays through each swing).
     * Without this call animations whose names end in {@code .idle}, {@code .walk} or {@code .attack} are used.
     */
    public EntityBuilderJS animation(String state, String name) {
        String key = state == null ? "" : state.toLowerCase(Locale.ROOT);
        if (!key.equals("idle") && !key.equals("walk") && !key.equals("attack")) {
            throw Context.reportRuntimeError("entity " + fullId + ": animation states are idle, walk and attack, got '" + state + "'");
        }
        animationNames.put(key, name);
        return this;
    }

    private String fileId(String file, String suffix, String what) {
        if (file == null || !RESOURCE.matcher(file).matches() || !file.endsWith(suffix)) {
            throw Context.reportRuntimeError("entity " + fullId + ": " + what + " must be a file id such as mypack:models/entity/golem.geo.json");
        }
        return file;
    }

    /** The size of the hitbox in blocks. */
    public EntityBuilderJS size(double width, double height) {
        if (width <= 0 || height <= 0 || width > 16 || height > 16) {
            throw Context.reportRuntimeError("entity " + fullId + ": the size must be between 0 and 16 blocks");
        }
        this.width = (float) width;
        this.height = (float) height;
        return this;
    }

    /** Health in half hearts (20 is ten hearts). */
    public EntityBuilderJS health(double health) {
        this.health = positive(health, "health");
        return this;
    }

    /** Walking speed (a zombie walks at 0.23, a player at 0.1). */
    public EntityBuilderJS speed(double speed) {
        this.speed = positive(speed, "speed");
        return this;
    }

    /** Melee damage in half hearts; used by hostile and neutral presets. */
    public EntityBuilderJS attackDamage(double damage) {
        this.attackDamage = Math.max(0.0, damage);
        return this;
    }

    /** How far away it notices targets, in blocks. */
    public EntityBuilderJS followRange(double range) {
        this.followRange = positive(range, "followRange");
        return this;
    }

    /** 0 to 1: how much knockback it resists. */
    public EntityBuilderJS knockbackResistance(double value) {
        this.knockbackResistance = Math.max(0.0, Math.min(1.0, value));
        return this;
    }

    /** Armor points. */
    public EntityBuilderJS armor(double armor) {
        this.armor = Math.max(0.0, armor);
        return this;
    }

    /** Immune to fire and lava. */
    public EntityBuilderJS fireImmune() {
        this.fireImmune = true;
        return this;
    }

    /** The colors of the spawn egg, as numbers ({@code 0xff0000}) or text ({@code '#ff0000'}). */
    public EntityBuilderJS spawnEgg(Object primary, Object secondary) {
        this.spawnEgg = true;
        this.eggPrimary = color(primary);
        this.eggSecondary = color(secondary);
        return this;
    }

    /** No spawn egg item. */
    public EntityBuilderJS noSpawnEgg() {
        this.spawnEgg = false;
        return this;
    }

    /** How far away players see it, in chunks (default 8). */
    public EntityBuilderJS trackingRange(int chunks) {
        this.trackingRange = Math.max(1, Math.min(32, chunks));
        return this;
    }

    /**
     * Adds a goal on top of the {@code ai} preset. {@code goal(1, 'panic', { speed: 1.5 })} uses a built-in goal
     * ({@code float}, {@code melee_attack}, {@code wander}, {@code look_at_player}, {@code look_around}, {@code panic}, {@code avoid},
     * {@code leap_at_target}); {@code goal(2, { canUse: mob => ..., tick: mob => ... })} is a goal you write. Lower priority numbers run first.
     */
    public EntityBuilderJS goal(int priority, Object nameOrScript) {
        return goal(priority, nameOrScript, null);
    }

    public EntityBuilderJS goal(int priority, Object nameOrScript, Object options) {
        goals.add(parseGoal(false, priority, nameOrScript, options));
        return this;
    }

    /** Adds a target goal (who it attacks): {@code target(1, 'hurt_by')}, {@code target(2, 'nearest', { type: 'minecraft:villager' })}, or a script goal. */
    public EntityBuilderJS target(int priority, Object nameOrScript) {
        return target(priority, nameOrScript, null);
    }

    public EntityBuilderJS target(int priority, Object nameOrScript, Object options) {
        goals.add(parseGoal(true, priority, nameOrScript, options));
        return this;
    }

    /**
     * Makes the entity spawn naturally. Options: {@code biomes} (a biome id, a {@code #tag}, or a list; default {@code #minecraft:is_overworld},
     * or {@code #minecraft:is_ocean} for swimmers), {@code weight} (default 10, a zombie is 100), {@code minCount} and {@code maxCount}
     * (the size of a group, default 1 and 3) and {@code rule}, where it may spawn: {@code monster} (dark places, not on peaceful),
     * {@code animal} (grass in light), {@code water} (in water near the surface) or {@code any} (any solid ground). The default rule follows
     * the category and movement. Call it again for another list of biomes.
     */
    public EntityBuilderJS spawn(Object options) {
        JsonElement biomes = null;
        Object raw = JsonUtil.property(options, "biomes");
        if (raw != null) {
            try {
                biomes = com.itmecasey.modjs.recipe.RecipeJson.selector(raw);
            } catch (RuntimeException e) {
                throw Context.reportRuntimeError("entity " + fullId + ": spawn biomes must be a biome id, a #tag or a list of them");
            }
        }
        if (biomes == null) {
            biomes = new com.google.gson.JsonPrimitive(movement.equals("swim") || category.startsWith("water") ? "#minecraft:is_ocean" : "#minecraft:is_overworld");
        }
        int weight = whole(options, "weight", 10);
        int min = whole(options, "minCount", 1);
        int max = whole(options, "maxCount", Math.max(min, 3));
        if (weight < 1 || min < 1 || max < min || max > 64) {
            throw Context.reportRuntimeError("entity " + fullId + ": spawn needs weight 1 or more and 1 <= minCount <= maxCount <= 64");
        }
        Object rule = JsonUtil.property(options, "rule");
        if (rule != null) {
            this.spawnRule = pick(String.valueOf(rule), SPAWN_RULES, "spawn rule");
        }
        spawns.add(new SpawnSpec(biomes, weight, min, max));
        return this;
    }

    private static int whole(Object options, String key, int fallback) {
        Object value = JsonUtil.property(options, key);
        return value instanceof Number number ? number.intValue() : fallback;
    }

    /** Drops the goals of the {@code ai} preset, so only the ones added with goal and target remain. */
    public EntityBuilderJS clearGoals() {
        this.clearGoals = true;
        return this;
    }

    private GoalSpec parseGoal(boolean target, int priority, Object nameOrScript, Object options) {
        String what = target ? "target" : "goal";
        if (priority < 0 || priority > 100) {
            throw Context.reportRuntimeError("entity " + fullId + ": the " + what + " priority is 0 to 100 (lower runs first)");
        }
        Object unwrapped = JsonUtil.unwrap(nameOrScript);
        if (unwrapped instanceof CharSequence name) {
            String key = name.toString().toLowerCase(Locale.ROOT);
            Set<String> known = target ? TARGETS : GOALS;
            if (!known.contains(key)) {
                throw Context.reportRuntimeError("entity " + fullId + ": unknown " + what + " '" + name + "' (use one of " + new java.util.TreeSet<>(known)
                    + ", or an object with canUse and tick functions)");
            }
            JsonObject opts = new JsonObject();
            if (options != null && JsonUtil.toJson(options) instanceof JsonObject object) {
                opts = object;
            }
            return new GoalSpec(target, priority, key, opts, null);
        }
        if (nameOrScript instanceof Scriptable script) {
            Function canUse = function(script, "canUse");
            Function tick = function(script, "tick");
            Function start = function(script, "start");
            Function stop = function(script, "stop");
            Function canContinue = function(script, "canContinue");
            if (canUse == null) {
                throw Context.reportRuntimeError("entity " + fullId + ": a script " + what + " needs a canUse(mob) function");
            }
            Set<String> flags = new java.util.LinkedHashSet<>();
            Object rawFlags = ScriptableObject.getProperty(script, "flags");
            if (rawFlags != Scriptable.NOT_FOUND && JsonUtil.unwrap(rawFlags) instanceof List<?> list) {
                for (Object flag : list) {
                    String lower = String.valueOf(flag).toLowerCase(Locale.ROOT);
                    if (!GOAL_FLAGS.contains(lower)) {
                        throw Context.reportRuntimeError("entity " + fullId + ": goal flags are " + new java.util.TreeSet<>(GOAL_FLAGS) + ", got '" + flag + "'");
                    }
                    flags.add(lower);
                }
            }
            if (flags.isEmpty()) {
                flags.add(target ? "target" : "move");
                if (!target) {
                    flags.add("look");
                }
            }
            return new GoalSpec(target, priority, "script", new JsonObject(), new ScriptGoal(canUse, canContinue, start, tick, stop, flags));
        }
        throw Context.reportRuntimeError("entity " + fullId + ": a " + what + " is a name like 'panic' or an object with canUse and tick functions");
    }

    private static Function function(Scriptable object, String name) {
        Object value = ScriptableObject.getProperty(object, name);
        return value instanceof Function function ? function : null;
    }

    // -- used by the platform modules and the asset writer ----------------------------------------------------------------------

    public boolean hasGeometry() {
        return geometry != null;
    }

    public String geometryFile() {
        return geometry;
    }

    public String geometryName() {
        return geometryName;
    }

    /** The animation file, or null when the entity has none. */
    public String animationsFile() {
        return animationFile;
    }

    /** The animation name chosen for a state ({@code idle}, {@code walk}, {@code attack}), or null for "find it by its name". */
    public String animationName(String state) {
        return animationNames.get(state);
    }

    /** The natural spawns scripts asked for. */
    public List<SpawnSpec> spawns() {
        return spawns;
    }

    /** The placement rule for natural spawning: monster, animal, water or any. */
    public String spawnRule() {
        if (spawnRule != null) {
            return spawnRule;
        }
        if (movement.equals("swim") || category.startsWith("water")) {
            return "water";
        }
        return switch (category) {
            case "monster" -> "monster";
            case "creature" -> "animal";
            default -> "any";
        };
    }

    /** The goals scripts added, in the order they were added. */
    public List<GoalSpec> goals() {
        return goals;
    }

    /** True when the preset's own goals are dropped. */
    public boolean clearsPresetGoals() {
        return clearGoals;
    }

    private String pick(String value, Set<String> allowed, String what) {
        String lower = value == null ? "" : value.toLowerCase(Locale.ROOT);
        if (!allowed.contains(lower)) {
            throw Context.reportRuntimeError("entity " + fullId + ": " + what + " must be one of " + new java.util.TreeSet<>(allowed) + ", got '" + value + "'");
        }
        return lower;
    }

    private double positive(double value, String what) {
        if (!(value > 0) || Double.isInfinite(value)) {
            throw Context.reportRuntimeError("entity " + fullId + ": " + what + " must be above 0");
        }
        return value;
    }

    private int color(Object raw) {
        Object value = com.itmecasey.modjs.json.JsonUtil.unwrap(raw);
        if (value instanceof Number n) {
            return n.intValue() & 0xFFFFFF;
        }
        String text = String.valueOf(value).strip();
        if (text.startsWith("#")) {
            text = text.substring(1);
        } else if (text.startsWith("0x")) {
            text = text.substring(2);
        }
        try {
            return Integer.parseInt(text, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            throw Context.reportRuntimeError("entity " + fullId + ": '" + raw + "' is not a color (use 0xff0000 or '#ff0000')");
        }
    }

    public String fullId() {
        return fullId;
    }

    public String namespace() {
        return namespace;
    }

    public String id() {
        return path;
    }

    public String displayName() {
        return displayName;
    }

    public String category() {
        return category;
    }

    public String ai() {
        return ai;
    }

    public String movement() {
        return movement;
    }

    public String model() {
        return model;
    }

    /** The skin's texture id, with the default filled in. */
    public String textureId() {
        return texture != null ? texture : namespace + ":textures/entity/" + path + ".png";
    }

    /** True when the script chose the skin; false for the default path (the asset writer makes a placeholder there). */
    public boolean hasCustomTexture() {
        return texture != null;
    }

    public float width() {
        return width;
    }

    public float height() {
        return height;
    }

    public double health() {
        return health;
    }

    public double speed() {
        return speed;
    }

    public double attackDamage() {
        return attackDamage;
    }

    public double followRange() {
        return followRange;
    }

    public double knockbackResistance() {
        return knockbackResistance;
    }

    public double armor() {
        return armor;
    }

    public boolean isFireImmune() {
        return fireImmune;
    }

    public boolean hasSpawnEgg() {
        return spawnEgg;
    }

    public int eggPrimary() {
        return eggPrimary;
    }

    public int eggSecondary() {
        return eggSecondary;
    }

    public int trackingRange() {
        return trackingRange;
    }

    /** The id of the spawn egg item: {@code <namespace>:<id>_spawn_egg}. */
    public String eggFullId() {
        return namespace + ":" + path + "_spawn_egg";
    }

    public String eggPath() {
        return path + "_spawn_egg";
    }
}
