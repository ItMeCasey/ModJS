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

/** A registry load broken by a file of the ModJS data pack is run again without that file. */
@Mixin(RegistryDataLoader.class)
public abstract class RegistryDataLoaderMixin {
    @Inject(method = "load(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/core/RegistryAccess;Ljava/util/List;)"
        + "Lnet/minecraft/core/RegistryAccess$Frozen;", at = @At("HEAD"), cancellable = true)
    private static void modjs$retryWithoutBrokenFiles(ResourceManager resources, RegistryAccess context,
            List<RegistryDataLoader.RegistryData<?>> registries, CallbackInfoReturnable<RegistryAccess.Frozen> callback) {
        if (!BrokenDataRetry.inside()) {
            callback.setReturnValue(BrokenDataRetry.now(registries.stream().map(data -> String.valueOf(data.key())).toList(),
                () -> RegistryDataLoader.load(resources, context, registries)));
        }
    }

    @Inject(method = "logErrors", at = @At("HEAD"))
    private static void modjs$keepErrors(Map<?, Exception> errors, CallbackInfo callback) {
        BrokenDataRetry.record(errors, null);
    }
}
