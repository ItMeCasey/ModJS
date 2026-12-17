package com.itmecasey.modjs.game;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/**
 * Reads and merges the saved data (NBT) of entities and block entities for {@code Utils.readNbt} and {@code Utils.mergeNbt}.
 * The data travels as JSON between scripts and the game, so scripts see plain objects. The save and load calls changed with
 * every Minecraft version, which is why this file exists once per version.
 */
final class NbtAccess {
    private NbtAccess() {
    }

    private static JsonElement toJson(Tag tag) {
        return NbtOps.INSTANCE.convertTo(JsonOps.INSTANCE, tag);
    }

    private static CompoundTag toTag(JsonObject json) {
        Tag tag = JsonOps.INSTANCE.convertTo(NbtOps.INSTANCE, json);
        if (!(tag instanceof CompoundTag compound)) {
            throw new IllegalArgumentException("NBT data must be an object");
        }
        return compound;
    }

    static JsonElement read(Object target) {
        if (target instanceof Entity entity) {
            return toJson(saveEntity(entity));
        }
        if (target instanceof BlockEntityJS blockEntity) {
            return toJson(saveBlockEntity(blockEntity));
        }
        throw new IllegalArgumentException("Expected an entity or a block entity, got " + describe(target));
    }

    static void merge(Object target, JsonObject patch) {
        CompoundTag changes = toTag(patch);
        if (target instanceof Player) {
            throw new IllegalArgumentException("Player data cannot be merged (use Utils.mergePersistentData for custom values)");
        }
        if (target instanceof Entity entity) {
            CompoundTag tag = saveEntity(entity);
            UUID uuid = entity.getUUID();
            tag.merge(changes);
            loadEntity(entity, tag);
            entity.setUUID(uuid);
            return;
        }
        if (target instanceof BlockEntityJS blockEntity) {
            CompoundTag tag = saveBlockEntity(blockEntity);
            tag.merge(changes);
            tag.putInt("x", blockEntity.pos().getX());
            tag.putInt("y", blockEntity.pos().getY());
            tag.putInt("z", blockEntity.pos().getZ());
            loadBlockEntity(blockEntity, tag);
            blockEntity.entity().setChanged();
            BlockState state = blockEntity.level().getBlockState(blockEntity.pos());
            blockEntity.level().sendBlockUpdated(blockEntity.pos(), state, state, 3);
            return;
        }
        throw new IllegalArgumentException("Expected an entity or a block entity, got " + describe(target));
    }

    static JsonElement readPersistent(Object target) {
        return toJson(persistent(target));
    }

    static void mergePersistent(Object target, JsonObject patch) {
        persistent(target).merge(toTag(patch));
    }

    private static CompoundTag persistent(Object target) {
        if (target instanceof Entity entity) {
            return com.itmecasey.modjs.fabric.PersistentEntityData.of(entity);
        }
        throw new IllegalArgumentException("Expected an entity or a player, got " + describe(target));
    }

    private static String describe(Object target) {
        return target == null ? "null" : target.getClass().getSimpleName();
    }

    private static CompoundTag saveEntity(Entity entity) {
        net.minecraft.world.level.storage.TagValueOutput output =
            net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, entity.registryAccess());
        entity.saveWithoutId(output);
        return output.buildResult();
    }

    private static void loadEntity(Entity entity, CompoundTag tag) {
        entity.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, entity.registryAccess(), tag));
    }

    private static CompoundTag saveBlockEntity(BlockEntityJS blockEntity) {
        return blockEntity.entity().saveWithFullMetadata(blockEntity.level().registryAccess());
    }

    private static void loadBlockEntity(BlockEntityJS blockEntity, CompoundTag tag) {
        blockEntity.entity().loadWithComponents(
            net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, blockEntity.level().registryAccess(), tag));
    }
}
