package com.itmecasey.modjs.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import com.itmecasey.modjs.fabric.reg.DeferredHolder;
import com.itmecasey.modjs.fabric.reg.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Registers the entity types scripts declared, with their attributes and spawn eggs. Runs from {@link ContentRegistry#register}. */
final class EntityRegistry {
    private static final NsRegisters<EntityType<?>> TYPES = new NsRegisters<>(ns -> DeferredRegister.create(Registries.ENTITY_TYPE, ns));
    private static final Map<String, DeferredHolder<EntityType<?>, ? extends EntityType<?>>> HOLDERS = new LinkedHashMap<>();

    private EntityRegistry() {
    }

    static void register(NsRegisters<Item> items, List<ContentRegistry.TabEntry> tabs) {
        for (EntityBuilderJS entity : RegistryManager.entities()) {
            EntityBuilderJS def = entity;
            DeferredHolder<EntityType<?>, ? extends EntityType<?>> holder = TYPES.register(def.namespace(), def.id(), () -> create(def));
            HOLDERS.put(def.fullId(), holder);
            if (def.hasSpawnEgg()) {
                DeferredHolder<Item, ? extends Item> egg = items.register(def.namespace(), def.eggPath(),
                    () -> new SpawnEggItem(mobType(holder.get()), def.eggPrimary(), def.eggSecondary(), new Item.Properties()));
                tabs.add(new ContentRegistry.TabEntry("minecraft:spawn_eggs", egg));
            }
        }
        if (!HOLDERS.isEmpty()) {
            TYPES.registerAll(r -> r.register());
        }
    }

    @SuppressWarnings("unchecked")
    private static EntityType<? extends Mob> mobType(EntityType<?> type) {
        return (EntityType<? extends Mob>) type;
    }

    @SuppressWarnings("unchecked")
    private static EntityType<?> create(EntityBuilderJS def) {
        MobCategory category = MobCategory.valueOf(def.category().toUpperCase(Locale.ROOT));
        EntityType.EntityFactory<net.minecraft.world.entity.Entity> factory = def.movement().equals("swim")
            ? (type, level) -> new ScriptEntities.ScriptSwimmer((EntityType<? extends net.minecraft.world.entity.animal.WaterAnimal>) (EntityType<?>) type, level)
            : def.ai().equals("hostile")
            ? (type, level) -> new ScriptEntities.ScriptMonster((EntityType<? extends net.minecraft.world.entity.monster.Monster>) (EntityType<?>) type, level)
            : (type, level) -> new ScriptEntities.ScriptCreature((EntityType<? extends net.minecraft.world.entity.PathfinderMob>) (EntityType<?>) type, level);
        // Minecraft's own builder logs an error for every entity it has no data fixer for
        FabricEntityTypeBuilder<net.minecraft.world.entity.Entity> builder = FabricEntityTypeBuilder.create(category, factory)
            .dimensions(EntityDimensions.scalable(def.width(), def.height()))
            .trackRangeChunks(def.trackingRange());
        if (def.isFireImmune()) {
            builder.fireImmune();
        }
        return builder.build();
    }

    /** Attributes and spawn placements need the entity types, so they are added once the types are in the registry. */
    @SuppressWarnings("unchecked")
    static void afterRegistration() {
        for (Map.Entry<String, DeferredHolder<EntityType<?>, ? extends EntityType<?>>> entry : HOLDERS.entrySet()) {
            EntityBuilderJS def = RegistryManager.entity(entry.getKey());
            FabricDefaultAttributeRegistry.register((EntityType<? extends LivingEntity>) entry.getValue().get(), ScriptEntities.attributes(def));
            EntitySpawns.place(entry.getValue().get(), def);
        }
    }
}
