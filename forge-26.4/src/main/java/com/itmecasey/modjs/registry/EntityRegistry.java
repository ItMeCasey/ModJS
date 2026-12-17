package com.itmecasey.modjs.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Registers the entity types scripts declared, with their attributes and spawn eggs. Runs from {@link ContentRegistry#register}. */
final class EntityRegistry {
    private static final NsRegisters<EntityType<?>> TYPES = new NsRegisters<>(ns -> DeferredRegister.create(Registries.ENTITY_TYPE, ns));
    private static final Map<String, RegistryObject<? extends EntityType<?>>> HOLDERS = new LinkedHashMap<>();

    private EntityRegistry() {
    }

    static void register(BusGroup bus, NsRegisters<Item> items, List<ContentRegistry.TabEntry> tabs) {
        for (EntityBuilderJS entity : RegistryManager.entities()) {
            EntityBuilderJS def = entity;
            RegistryObject<? extends EntityType<?>> holder = TYPES.register(def.namespace(), def.id(), () -> create(def));
            HOLDERS.put(def.fullId(), holder);
            if (def.hasSpawnEgg()) {
                RegistryObject<Item> egg = items.register(def.namespace(), def.eggPath(),
                    () -> new SpawnEggItem(new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(def.namespace(), def.eggPath())))
                        .spawnEgg(holder.get())));
                tabs.add(new ContentRegistry.TabEntry("minecraft:spawn_eggs", egg));
            }
        }
        if (!HOLDERS.isEmpty()) {
            TYPES.registerAll(r -> r.register(bus));
            EntityAttributeCreationEvent.BUS.addListener(EntityRegistry::attributes);
            net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.BUS.addListener(EntityRegistry::placements);
        }
    }

    @SuppressWarnings("unchecked")
    private static EntityType<?> create(EntityBuilderJS def) {
        MobCategory category = MobCategory.valueOf(def.category().toUpperCase(Locale.ROOT));
        EntityType.EntityFactory<net.minecraft.world.entity.Entity> factory = def.movement().equals("swim")
            ? (type, level) -> new ScriptEntities.ScriptSwimmer((EntityType<? extends net.minecraft.world.entity.animal.fish.WaterAnimal>) (EntityType<?>) type, level)
            : def.ai().equals("hostile")
            ? (type, level) -> new ScriptEntities.ScriptMonster((EntityType<? extends net.minecraft.world.entity.monster.Monster>) (EntityType<?>) type, level)
            : (type, level) -> new ScriptEntities.ScriptCreature((EntityType<? extends net.minecraft.world.entity.PathfinderMob>) (EntityType<?>) type, level);
        EntityType.Builder<net.minecraft.world.entity.Entity> builder = EntityType.Builder.of(factory, category)
            .sized(def.width(), def.height())
            .clientTrackingRange(def.trackingRange());
        if (def.isFireImmune()) {
            builder.fireImmune();
        }
        return builder.build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(def.namespace(), def.id())));
    }

    @SuppressWarnings("unchecked")
    private static void attributes(EntityAttributeCreationEvent event) {
        for (Map.Entry<String, RegistryObject<? extends EntityType<?>>> entry : HOLDERS.entrySet()) {
            EntityBuilderJS def = RegistryManager.entity(entry.getKey());
            event.put((EntityType<? extends LivingEntity>) entry.getValue().get(), ScriptEntities.attributes(def));
        }
    }

    private static void placements(net.minecraftforge.event.entity.SpawnPlacementRegisterEvent event) {
        for (Map.Entry<String, ? extends Object> entry : HOLDERS.entrySet()) {
            EntityBuilderJS def = RegistryManager.entity(entry.getKey());
            EntitySpawns.place(event, HOLDERS.get(entry.getKey()).get(), def);
        }
    }
}
