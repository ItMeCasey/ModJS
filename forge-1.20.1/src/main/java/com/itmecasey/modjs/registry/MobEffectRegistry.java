package com.itmecasey.modjs.registry;

import com.itmecasey.modjs.ResourceIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.brewing.IBrewingRecipe;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Registers the mob effects and potions scripts declared, and their brewing recipes. Runs from {@link ContentRegistry#register}.
 * Effects go in before potions (the game's registry order), so a potion can name an effect of the same script.
 */
final class MobEffectRegistry {
    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");
    private static final NsRegisters<MobEffect> EFFECTS = new NsRegisters<>(ns -> DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ns));
    private static final NsRegisters<Potion> POTIONS = new NsRegisters<>(ns -> DeferredRegister.create(ForgeRegistries.POTIONS, ns));

    private MobEffectRegistry() {
    }

    static void register(IEventBus bus) {
        for (MobEffectBuilderJS effect : RegistryManager.mobEffects()) {
            MobEffectBuilderJS def = effect;
            EFFECTS.register(def.namespace(), def.id(), () -> new ScriptMobEffect(def));
        }
        for (PotionBuilderJS potion : RegistryManager.potions()) {
            PotionBuilderJS def = potion;
            POTIONS.register(def.namespace(), def.id(), () -> create(def));
        }
        EFFECTS.registerAll(r -> r.register(bus));
        POTIONS.registerAll(r -> r.register(bus));
        if (!RegistryManager.mobEffects().isEmpty()) {
            // after every other listener, and only for changes nobody cancelled
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, MobEffectEvent.Added.class,
                event -> {
                    if (event.getOldEffectInstance() == null) {
                        ScriptMobEffect.applied(event.getEntity(), event.getEffectInstance());
                    }
                });
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, MobEffectEvent.Remove.class,
                event -> ScriptMobEffect.removed(event.getEntity(), event.getEffectInstance()));
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, MobEffectEvent.Expired.class,
                event -> ScriptMobEffect.removed(event.getEntity(), event.getEffectInstance()));
        }
        if (RegistryManager.potions().stream().anyMatch(p -> !p.brews().isEmpty())) {
            bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(MobEffectRegistry::brewing));
        }
    }

    private static MobEffect effect(String id) {
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        return parsed == null ? null : ForgeRegistries.MOB_EFFECTS.getValue(parsed);
    }

    private static Potion create(PotionBuilderJS def) {
        List<MobEffectInstance> instances = new ArrayList<>();
        for (PotionBuilderJS.EffectSpec spec : def.effects()) {
            MobEffect effect = effect(spec.effect());
            if (effect == null) {
                LOGGER.warn("[potion] {}: the effect {} does not exist and is left out", def.fullId(), spec.effect());
                continue;
            }
            instances.add(new MobEffectInstance(effect, spec.duration(), spec.amplifier()));
        }
        return new Potion(def.potionName(), instances.toArray(new MobEffectInstance[0]));
    }

    private static void brewing() {
        for (PotionBuilderJS potion : RegistryManager.potions()) {
            Potion output = ForgeRegistries.POTIONS.getValue(ResourceIds.of(potion.fullId()));
            for (PotionBuilderJS.BrewSpec brew : potion.brews()) {
                ResourceLocation inputId = ResourceLocation.tryParse(brew.inputPotion());
                ResourceLocation ingredientId = ResourceLocation.tryParse(brew.ingredient());
                Potion input = inputId != null && ForgeRegistries.POTIONS.containsKey(inputId) ? ForgeRegistries.POTIONS.getValue(inputId) : null;
                Item ingredient = ingredientId != null && ForgeRegistries.ITEMS.containsKey(ingredientId) ? ForgeRegistries.ITEMS.getValue(ingredientId) : null;
                if (output == null || input == null || ingredient == null || ingredient == Items.AIR) {
                    LOGGER.warn("[potion] {}: the brewing recipe {} + {} is left out because {} does not exist", potion.fullId(), brew.inputPotion(),
                        brew.ingredient(), input == null ? brew.inputPotion() : ingredient == null ? brew.ingredient() : potion.fullId());
                    continue;
                }
                BrewingRecipeRegistry.addRecipe(new ScriptBrew(input, ingredient, output));
            }
        }
    }

    /** One brewing step: a potion, a splash potion or a lingering potion of {@code input} plus an ingredient becomes the same kind of bottle of {@code output}. */
    private record ScriptBrew(Potion input, Item ingredient, Potion output) implements IBrewingRecipe {
        @Override
        public boolean isInput(ItemStack stack) {
            return (stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) && PotionUtils.getPotion(stack) == input;
        }

        @Override
        public boolean isIngredient(ItemStack stack) {
            return stack.is(ingredient);
        }

        @Override
        public ItemStack getOutput(ItemStack inputStack, ItemStack ingredientStack) {
            if (!isInput(inputStack) || !isIngredient(ingredientStack)) {
                return ItemStack.EMPTY;
            }
            return PotionUtils.setPotion(new ItemStack(inputStack.getItem()), output);
        }
    }
}
