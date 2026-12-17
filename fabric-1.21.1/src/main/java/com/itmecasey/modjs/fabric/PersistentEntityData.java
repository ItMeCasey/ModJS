package com.itmecasey.modjs.fabric;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/** The persistent script data of an entity. NeoForge patches this onto every entity; Fabric has data attachments for it. */
public final class PersistentEntityData {
    private static final AttachmentType<CompoundTag> TYPE = AttachmentRegistry.create(
        ResourceLocation.fromNamespaceAndPath("modjs", "persistent_data"), builder -> builder.persistent(CompoundTag.CODEC).copyOnDeath());

    private PersistentEntityData() {
    }

    /** Creates the attachment type; it must exist before the first entity is loaded. */
    public static void init() {
    }

    /** The entity's script data; changes to the returned tag are saved with the entity. */
    public static CompoundTag of(Entity entity) {
        return entity.getAttachedOrCreate(TYPE, CompoundTag::new);
    }
}
