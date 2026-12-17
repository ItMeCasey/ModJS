package com.itmecasey.modjs.registry;

import com.itmecasey.modjs.script.ScriptBlockCalls;
import com.itmecasey.modjs.script.ScriptType;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Optional;

/** The mob effect a script declared with {@code StartupEvents.registry('mob_effect', ...)}: attribute changes plus script callbacks. */
final class ScriptMobEffect extends MobEffect {
    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");

    private final MobEffectBuilderJS def;

    ScriptMobEffect(MobEffectBuilderJS def) {
        super(category(def.category()), def.color());
        this.def = def;
        for (MobEffectBuilderJS.AttributeChange change : def.attributes()) {
            Optional<Holder.Reference<Attribute>> attribute = findAttribute(change.attribute());
            if (attribute.isEmpty()) {
                LOGGER.warn("[mob_effect] {}: the attribute {} does not exist and is left out", def.fullId(), change.attribute());
                continue;
            }
            Identifier modifierId = Identifier.tryParse(EffectRules.modifierId(def.namespace(), def.id(), change.attribute()));
            addAttributeModifier(attribute.get(), modifierId, change.amount(), operation(change.operation()));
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
            case "multiply_base" -> AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
            case "multiply_total" -> AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
            default -> AttributeModifier.Operation.ADD_VALUE;
        };
    }

    /** The attribute for an id; older names with a {@code generic.} or {@code player.} part are tried too. */
    static Optional<Holder.Reference<Attribute>> findAttribute(String id) {
        Identifier parsed = Identifier.tryParse(id);
        if (parsed == null) {
            return Optional.empty();
        }
        for (String path : List.of(parsed.getPath(), "generic." + parsed.getPath(), "player." + parsed.getPath(),
            parsed.getPath().replaceFirst("^(generic|player)\\.", ""))) {
            Identifier candidate = Identifier.fromNamespaceAndPath(parsed.getNamespace(), path);
            Optional<Holder.Reference<Attribute>> found = BuiltInRegistries.ATTRIBUTE.get(candidate);
            if (found.isPresent()) {
                return found;
            }
        }
        return Optional.empty();
    }

    @Override
    public boolean isInstantaneous() {
        return def.isInstant();
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int tickCount, int amplification) {
        return def.tickFunction() != null && tickCount % def.tickInterval() == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity mob, int amplification) {
        ScriptBlockCalls.invoke(ScriptType.STARTUP, "mob_effect." + def.fullId() + ".onTick", def.tickFunction(), mob, amplification);
        return true;
    }

    @Override
    public void onEffectAdded(LivingEntity mob, int amplifier) {
        super.onEffectAdded(mob, amplifier);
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

    static void removed(LivingEntity mob, MobEffectInstance instance) {
        if (instance != null && instance.getEffect().value() instanceof ScriptMobEffect effect) {
            effect.removedFrom(mob, instance.getAmplifier());
        }
    }
}
