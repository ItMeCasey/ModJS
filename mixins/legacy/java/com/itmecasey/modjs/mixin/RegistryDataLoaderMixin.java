package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.data.BrokenDataRetry;
import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.20.1 and 1.21.1: a registry load broken by a file of the ModJS data pack is run again without that file. The second name of
 * each method is the one a 1.20.1 Forge game outside the dev environment has, so no reference map is needed.
 */
@Mixin(RegistryDataLoader.class)
public abstract class RegistryDataLoaderMixin {
    @Inject(method = {"load(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/core/RegistryAccess;Ljava/util/List;)"
        + "Lnet/minecraft/core/RegistryAccess$Frozen;", "m_247207_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private static void modjs$retryWithoutBrokenFiles(ResourceManager resources, RegistryAccess context,
            List<RegistryDataLoader.RegistryData<?>> registries, CallbackInfoReturnable<RegistryAccess.Frozen> callback) {
        if (!BrokenDataRetry.inside()) {
            callback.setReturnValue(BrokenDataRetry.now(registries.stream().map(data -> String.valueOf(data.key())).toList(),
                () -> RegistryDataLoader.load(resources, context, registries)));
        }
    }

    @Inject(method = {"logErrors", "m_245896_"}, at = @At("HEAD"), remap = false)
    private static void modjs$keepErrors(Map<?, Exception> errors, CallbackInfo callback) {
        BrokenDataRetry.record(errors, null);
    }
}
