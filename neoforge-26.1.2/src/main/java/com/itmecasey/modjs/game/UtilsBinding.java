package com.itmecasey.modjs.game;

import net.minecraft.server.MinecraftServer;
import org.mozilla.javascript.Function;

import java.util.concurrent.ThreadLocalRandom;

/** The {@code Utils} global. */
public final class UtilsBinding {
    /** The running server, or null before a world is loaded. */
    public MinecraftServer getServer() {
        return ServerState.get();
    }

    /** Runs {@code callback} once after {@code ticks} server ticks (20 ticks = 1 second). */
    public Scheduler.Task runAfter(int ticks, Function callback) {
        return Scheduler.after(ticks, callback);
    }

    /** Runs {@code callback} every {@code ticks} server ticks until the returned task is cancelled. */
    public Scheduler.Task runEvery(int ticks, Function callback) {
        return Scheduler.every(ticks, callback);
    }

    /** Random integer from {@code min} to {@code max}, both inclusive. */
    public int randomInt(int min, int max) {
        return ThreadLocalRandom.current().nextInt(Math.min(min, max), Math.max(min, max) + 1);
    }

    public double random() {
        return ThreadLocalRandom.current().nextDouble();
    }

    /** True with probability {@code chance} (0.0 to 1.0). */
    public boolean rollChance(double chance) {
        return ThreadLocalRandom.current().nextDouble() < chance;
    }

    /** Runs a command as the server console. Returns false when no server is running. */
    public boolean runCommand(String command) {
        MinecraftServer server = ServerState.get();
        if (server == null) {
            return false;
        }
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
        return true;
    }

    /** The block entity at a position in a dimension ({@code 'minecraft:overworld'}), or null. */
    public BlockEntityJS blockEntity(String dimension, int x, int y, int z) {
        MinecraftServer server = ServerState.get();
        if (server == null) {
            return null;
        }
        for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) {
            if (level.dimension().identifier().toString().equals(dimension)) {
                return BlockEntityJS.at(level, new net.minecraft.core.BlockPos(x, y, z));
            }
        }
        return null;
    }

    // -- sounds, particles and advancements: the game's own commands, built and checked by Effects ------------------------

    private boolean run(String command) {
        return runCommand(command);
    }

    /** Plays a sound at a position for the players near it, in a dimension ({@code 'minecraft:overworld'}). Volume above 1 carries further. */
    public boolean playSound(String dimension, String sound, double x, double y, double z) {
        return playSound(dimension, sound, x, y, z, 1.0, 1.0, "master");
    }

    public boolean playSound(String dimension, String sound, double x, double y, double z, double volume, double pitch) {
        return playSound(dimension, sound, x, y, z, volume, pitch, "master");
    }

    /** {@code source} is the volume slider the sound follows: master, music, record, weather, block, hostile, neutral, player, ambient or voice. */
    public boolean playSound(String dimension, String sound, double x, double y, double z, double volume, double pitch, String source) {
        return run(com.itmecasey.modjs.effects.Effects.playSound(dimension, sound, source, x, y, z, volume, pitch));
    }

    /** Plays a sound for one player (by name), at their position. */
    public boolean playSoundTo(String player, String sound) {
        return playSoundTo(player, sound, 1.0, 1.0, "master");
    }

    public boolean playSoundTo(String player, String sound, double volume, double pitch) {
        return playSoundTo(player, sound, volume, pitch, "master");
    }

    public boolean playSoundTo(String player, String sound, double volume, double pitch, String source) {
        return run(com.itmecasey.modjs.effects.Effects.playSoundTo(player, sound, source, volume, pitch));
    }

    /** Spawns one particle. {@code particle} is the game's own particle text, for example {@code 'minecraft:flame'}. */
    public boolean spawnParticles(String dimension, String particle, double x, double y, double z) {
        return spawnParticles(dimension, particle, x, y, z, 1, 0.0, 0.0, 0.0, 0.0, false);
    }

    public boolean spawnParticles(String dimension, String particle, double x, double y, double z, int count) {
        return spawnParticles(dimension, particle, x, y, z, count, 0.0, 0.0, 0.0, 0.0, false);
    }

    /** {@code dx, dy, dz} is how far the particles spread, {@code speed} how fast they move. */
    public boolean spawnParticles(String dimension, String particle, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        return spawnParticles(dimension, particle, x, y, z, count, dx, dy, dz, speed, false);
    }

    /** {@code force} shows the particles to players up to 512 blocks away instead of 32. */
    public boolean spawnParticles(String dimension, String particle, double x, double y, double z, int count, double dx, double dy, double dz, double speed, boolean force) {
        return run(com.itmecasey.modjs.effects.Effects.spawnParticles(dimension, particle, x, y, z, count, dx, dy, dz, speed, force));
    }

    /** Gives a player (by name) an advancement. */
    public boolean grantAdvancement(String player, String advancement) {
        return run(com.itmecasey.modjs.effects.Effects.grantAdvancement(player, advancement, null));
    }

    /** Completes one criterion of an advancement. */
    public boolean grantAdvancement(String player, String advancement, String criterion) {
        return run(com.itmecasey.modjs.effects.Effects.grantAdvancement(player, advancement, criterion));
    }

    public boolean revokeAdvancement(String player, String advancement) {
        return run(com.itmecasey.modjs.effects.Effects.revokeAdvancement(player, advancement, null));
    }

    public boolean revokeAdvancement(String player, String advancement, String criterion) {
        return run(com.itmecasey.modjs.effects.Effects.revokeAdvancement(player, advancement, criterion));
    }

    // -- saved data (NBT) of entities and block entities ---------------------------------------------------------------

    /** The saved data of an entity, player or block entity ({@code Utils.blockEntity(...)}) as a plain object. */
    public Object readNbt(Object target) {
        return com.itmecasey.modjs.json.JsonUtil.toScript(NbtAccess.read(target));
    }

    /** Merges an object into the saved data of an entity or block entity, like {@code /data merge}. Players cannot be merged; use persistent data. */
    public void mergeNbt(Object target, Object data) {
        NbtAccess.merge(target, asObject(data));
    }

    /** The custom data mods and scripts keep on an entity or player as a plain object. */
    public Object persistentData(Object entity) {
        return com.itmecasey.modjs.json.JsonUtil.toScript(NbtAccess.readPersistent(entity));
    }

    /** Merges an object into an entity's or player's persistent data. */
    public void mergePersistentData(Object entity, Object data) {
        NbtAccess.mergePersistent(entity, asObject(data));
    }

    private static com.google.gson.JsonObject asObject(Object data) {
        if (com.itmecasey.modjs.json.JsonUtil.toJson(data) instanceof com.google.gson.JsonObject object) {
            return object;
        }
        throw new IllegalArgumentException("Expected an object, for example { Invulnerable: true }");
    }

    // -- mob effects on living entities and players ----------------------------------------------------------------------

    /** Puts an effect (a vanilla or script effect id) on a living entity or player for {@code duration} ticks at an amplifier (0 is level I); false when it did not apply. */
    public boolean addEffect(Object entity, String effectId, int duration, int amplifier) {
        return EntityEffects.add(entity, effectId, duration, amplifier);
    }

    public boolean addEffect(Object entity, String effectId, int duration) {
        return EntityEffects.add(entity, effectId, duration, 0);
    }

    /** Takes an effect off a living entity; true when it had it. */
    public boolean removeEffect(Object entity, String effectId) {
        return EntityEffects.remove(entity, effectId);
    }

    public boolean hasEffect(Object entity, String effectId) {
        return EntityEffects.has(entity, effectId);
    }

    /** The amplifier of an effect on an entity (0 is level I), or -1 when it does not have it. */
    public int getEffectAmplifier(Object entity, String effectId) {
        return EntityEffects.amplifier(entity, effectId);
    }

    // -- damage ----------------------------------------------------------------------------------------------------------

    /**
     * Hurts an entity or player with a damage type from the registry (vanilla such as {@code 'minecraft:magic'}, or one a script registered),
     * for {@code amount} health points (2 is one heart). True when the entity took damage. Armor, effects and invulnerability apply as usual.
     */
    public boolean hurt(Object entity, String damageType, double amount) {
        return EntityDamage.hurt(entity, damageType, (float) amount, null);
    }

    /** Like {@link #hurt(Object, String, double)} with an attacker who gets the blame and shows in the death message. */
    public boolean hurt(Object entity, String damageType, double amount, Object attacker) {
        return EntityDamage.hurt(entity, damageType, (float) amount, attacker);
    }

    // -- recipes of script recipe types -----------------------------------------------------------------------------------

    /**
     * The best recipe of a script recipe type for some items: a list of item ids ({@code "minecraft:cobblestone*4"} stands for four), or null.
     * The result is {@code {id, type, time, ingredients: [{id|tag, count}], results: [{id, count, chance}], data}}.
     */
    public Object findRecipe(String type, Object items) {
        return com.itmecasey.modjs.recipe.MachineRecipeScripts.find(type, items);
    }

    /** Every loaded recipe of a script recipe type, in id order, as a script array of the same objects {@code findRecipe} returns. */
    public Object recipesOfType(String type) {
        return com.itmecasey.modjs.recipe.MachineRecipeScripts.recipesOfType(type);
    }

    public long currentTimeMillis() {
        return System.currentTimeMillis();
    }
}
