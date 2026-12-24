package com.itmecasey.modjs.registry;

import com.itmecasey.modjs.ResourceIds;
import com.itmecasey.modjs.script.ScriptBlockCalls;
import com.itmecasey.modjs.script.ScriptType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/** The mob effect a script declared with {@code StartupEvents.registry('mob_effect', ...)}: attribute changes plus script callbacks. */
final class ScriptMobEffect extends MobEffect {
    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");

    private final MobEffectBuilderJS def;

    ScriptMobEffect(MobEffectBuilderJS def) {
        super(category(def.category()), def.color());
        this.def = def;
        for (MobEffectBuilderJS.AttributeChange change : def.attributes()) {
            Attribute attribute = findAttribute(change.attribute());
            if (attribute == null) {
                LOGGER.warn("[mob_effect] {}: the attribute {} does not exist and is left out", def.fullId(), change.attribute());
                continue;
            }
            String modifierId = EffectRules.modifierId(def.namespace(), def.id(), change.attribute());
            addAttributeModifier(attribute, UUID.nameUUIDFromBytes(modifierId.getBytes(StandardCharsets.UTF_8)).toString(), change.amount(),
                operation(change.operation()));
        }
    }

    private static MobEffectCategory category(String name) {
        return switch (name) {
            case "beneficial" -> MobEffectCategory.BENEFICIAL;
            case "harmful" -> MobEffectCategory.HARMFUL;
            default -> MobEffectCategory.NEUTRAL;
        };
    }

    private static AttributeModifier.Operation operation(String name) {
        return switch (name) {
            case "multiply_base" -> AttributeModifier.Operation.MULTIPLY_BASE;
            case "multiply_total" -> AttributeModifier.Operation.MULTIPLY_TOTAL;
            default -> AttributeModifier.Operation.ADDITION;
        };
    }

    /** The attribute for an id; names with or without a {@code generic.} or {@code player.} part are tried, null when none exists. */
    static Attribute findAttribute(String id) {
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        if (parsed == null) {
            return null;
        }
        for (String path : List.of(parsed.getPath(), "generic." + parsed.getPath(), "player." + parsed.getPath(),
            parsed.getPath().replaceFirst("^(generic|player)\\.", ""))) {
            ResourceLocation candidate = ResourceIds.of(parsed.getNamespace(), path);
            if (BuiltInRegistries.ATTRIBUTE.containsKey(candidate)) {
                return BuiltInRegistries.ATTRIBUTE.get(candidate);
            }
        }
        return null;
    }

    @Override
    public boolean isInstantenous() {
        return def.isInstant();
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return def.tickFunction() != null && duration % def.tickInterval() == 0;
    }

    @Override
    public void applyEffectTick(LivingEntity mob, int amplifier) {
        ScriptBlockCalls.invoke(ScriptType.STARTUP, "mob_effect." + def.fullId() + ".onTick", def.tickFunction(), mob, amplifier);
    }

    /** Called by {@link MobEffectRegistry} when this effect is newly put on an entity. */
    void appliedTo(LivingEntity mob, int amplifier) {
        if (!mob.level().isClientSide()) {
            ScriptBlockCalls.invoke(ScriptType.STARTUP, "mob_effect." + def.fullId() + ".onApplied", def.appliedFunction(), mob, amplifier);
        }
    }

    /** Called by {@link MobEffectRegistry} when this effect leaves an entity. */
    void removedFrom(LivingEntity mob, int amplifier) {
        if (!mob.level().isClientSide()) {
            ScriptBlockCalls.invoke(ScriptType.STARTUP, "mob_effect." + def.fullId() + ".onRemoved", def.removedFunction(), mob, amplifier);
        }
    }

    static void applied(LivingEntity mob, MobEffectInstance instance) {
        if (instance != null && instance.getEffect() instanceof ScriptMobEffect effect) {
            effect.appliedTo(mob, instance.getAmplifier());
        }
    }

    static void removed(LivingEntity mob, MobEffectInstance instance) {
        if (instance != null && instance.getEffect() instanceof ScriptMobEffect effect) {
            effect.removedFrom(mob, instance.getAmplifier());
        }
    }
}
