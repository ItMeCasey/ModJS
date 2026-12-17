package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.unify.OreUnifier;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.feature.ScatteredOreFeature;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** Makes ore features place the canonical ore block while {@code Unify.ores()} is on; NeoForge does this with a biome modifier. */
@Mixin({OreFeature.class, ScatteredOreFeature.class})
public abstract class OreFeatureMixin {
    @ModifyExpressionValue(method = "*", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/world/level/levelgen/feature/configurations/OreConfiguration;targetStates:Ljava/util/List;"))
    private List<OreConfiguration.TargetBlockState> modjs$canonicalTargets(List<OreConfiguration.TargetBlockState> targets) {
        return OreUnifier.swapTargets(targets);
    }
}
