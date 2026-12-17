package com.itmecasey.modjs.fabric.reg;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

/**
 * Collects registry entries while ModJS builds its content and writes them into the vanilla registries in dependency order
 * (fluids before the liquid blocks that hold them, blocks before block items, and so on) when {@link #registerAllNow} runs.
 */
public final class DeferredRegister<T> {
    private static final List<DeferredRegister<?>> QUEUED = new ArrayList<>();

    private record Entry<T>(String name, Supplier<? extends T> supplier, DeferredHolder<T, ? extends T> holder) {
    }

    private final ResourceKey<? extends Registry<T>> key;
    private final String namespace;
    private final List<Entry<T>> entries = new ArrayList<>();

    private DeferredRegister(ResourceKey<? extends Registry<T>> key, String namespace) {
        this.key = key;
        this.namespace = namespace;
    }

    public static <T> DeferredRegister<T> create(ResourceKey<? extends Registry<T>> key, String namespace) {
        return new DeferredRegister<>(key, namespace);
    }

    public <I extends T> DeferredHolder<T, I> register(String name, Supplier<? extends I> supplier) {
        DeferredHolder<T, I> holder = new DeferredHolder<>();
        entries.add(new Entry<>(name, supplier, holder));
        return holder;
    }

    /** Queues this register for {@link #registerAllNow}. */
    public void register() {
        if (!QUEUED.contains(this)) {
            QUEUED.add(this);
        }
    }

    private static int order(ResourceKey<?> key) {
        List<ResourceKey<?>> order = List.of(Registries.SOUND_EVENT, Registries.ARMOR_MATERIAL, Registries.FLUID, Registries.MOB_EFFECT, Registries.BLOCK, Registries.ENTITY_TYPE,
            Registries.ITEM, Registries.POTION, Registries.PARTICLE_TYPE, Registries.BLOCK_ENTITY_TYPE, Registries.MENU,
            Registries.POINT_OF_INTEREST_TYPE, Registries.VILLAGER_PROFESSION);
        int index = order.indexOf(key);
        return index < 0 ? order.size() : index;
    }

    public static void registerAllNow() {
        List<DeferredRegister<?>> run = new ArrayList<>(QUEUED);
        QUEUED.clear();
        run.sort(Comparator.comparingInt(r -> order(r.key)));
        for (DeferredRegister<?> register : run) {
            register.run();
        }
    }

    @SuppressWarnings("unchecked")
    private void run() {
        Registry<T> registry = (Registry<T>) BuiltInRegistries.REGISTRY.get(key.location());
        for (Entry<T> entry : entries) {
            T value = Registry.register(registry, ResourceLocation.fromNamespaceAndPath(namespace, entry.name()), entry.supplier().get());
            if (value instanceof BlockItem blockItem) {
                blockItem.registerBlocks(Item.BY_BLOCK, blockItem);
            }
            ((DeferredHolder<T, T>) entry.holder()).bind(value, registry.wrapAsHolder(value));
        }
    }
}
