package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.recipe.RecipeReloadHook;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/** Appends ModJS's recipe listener, so it applies after the vanilla recipe manager. */
@Mixin(ReloadableServerResources.class)
public abstract class ReloadableServerResourcesMixin {
    /** The loaded resources do not keep their registries on this version; biome modifier files need them for tags. */
    @Inject(method = "loadResources", at = @At("HEAD"))
    private static void modjs$registries(net.minecraft.server.packs.resources.ResourceManager manager, net.minecraft.core.RegistryAccess.Frozen registries,
            net.minecraft.world.flag.FeatureFlagSet features, net.minecraft.commands.Commands.CommandSelection selection, int permissionLevel,
            java.util.concurrent.Executor prepare, java.util.concurrent.Executor apply,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<java.util.concurrent.CompletableFuture<ReloadableServerResources>> cir) {
        com.itmecasey.modjs.fabric.FabricBiomeModifiers.captureRegistries(registries);
    }

    @Inject(method = "listeners", at = @At("RETURN"), cancellable = true)
    private void modjs$addListener(CallbackInfoReturnable<List<PreparableReloadListener>> cir) {
        List<PreparableReloadListener> listeners = new ArrayList<>(cir.getReturnValue());
        listeners.add(RecipeReloadHook.listener((ReloadableServerResources) (Object) this));
        cir.setReturnValue(listeners);
    }
}
