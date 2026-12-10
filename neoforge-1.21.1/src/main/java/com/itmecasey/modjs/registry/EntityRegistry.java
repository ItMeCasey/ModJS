package com.itmecasey.modjs.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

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

    static void register(IEventBus bus, NsRegisters<Item> items, List<ContentRegistry.TabEntry> tabs) {
        for (EntityBuilderJS entity : RegistryManager.entities()) {
            EntityBuilderJS def = entity;
            DeferredHolder<EntityType<?>, ? extends EntityType<?>> holder = TYPES.register(def.namespace(), def.id(), () -> create(def));
            HOLDERS.put(def.fullId(), holder);
            if (def.hasSpawnEgg()) {
                DeferredHolder<Item, ? extends Item> egg = items.register(def.namespace(), def.eggPath(),
                    () -> new DeferredSpawnEggItem(() -> mobType(holder.get()), def.eggPrimary(), def.eggSecondary(), new Item.Properties()));
                tabs.add(new ContentRegistry.TabEntry("minecraft:spawn_eggs", egg));
            }
        }
        if (!HOLDERS.isEmpty()) {
            TYPES.registerAll(r -> r.register(bus));
            bus.addListener(EntityRegistry::attributes);
            bus.addListener(EntityRegistry::placements);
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
        EntityType.Builder<net.minecraft.world.entity.Entity> builder = EntityType.Builder.of(factory, category)
            .sized(def.width(), def.height())
            .clientTrackingRange(def.trackingRange());
        if (def.isFireImmune()) {
            builder.fireImmune();
        }
        return builder.build(def.id());
    }

    @SuppressWarnings("unchecked")
    private static void attributes(EntityAttributeCreationEvent event) {
        for (Map.Entry<String, DeferredHolder<EntityType<?>, ? extends EntityType<?>>> entry : HOLDERS.entrySet()) {
            EntityBuilderJS def = RegistryManager.entity(entry.getKey());
            event.put((EntityType<? extends LivingEntity>) entry.getValue().get(), ScriptEntities.attributes(def));
        }
    }

    private static void placements(net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent event) {
        for (Map.Entry<String, ? extends Object> entry : HOLDERS.entrySet()) {
            EntityBuilderJS def = RegistryManager.entity(entry.getKey());
            EntitySpawns.place(event, HOLDERS.get(entry.getKey()).get(), def);
        }
    }
}
