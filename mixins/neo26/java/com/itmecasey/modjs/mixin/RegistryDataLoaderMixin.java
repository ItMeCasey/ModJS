package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.data.BrokenDataRetry;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.ReportedException;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 26.x NeoForge: a registry load broken by a file of the ModJS data pack is run again without that file. */
@Mixin(RegistryDataLoader.class)
public abstract class RegistryDataLoaderMixin {
    @Inject(method = "load(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/List;Ljava/util/List;"
        + "Ljava/util/concurrent/Executor;Ljava/util/List;)Ljava/util/concurrent/CompletableFuture;", at = @At("HEAD"), cancellable = true)
    private static void modjs$retryWithoutBrokenFiles(ResourceManager resources, List<HolderLookup.RegistryLookup<?>> context,
            List<RegistryDataLoader.RegistryData<?>> registries, Executor executor, List<Registry.PendingTags<?>> pendingTags,
            CallbackInfoReturnable<CompletableFuture<RegistryAccess.Frozen>> callback) {
        if (!BrokenDataRetry.inside()) {
            callback.setReturnValue(BrokenDataRetry.later(registries.stream().map(data -> String.valueOf(data.key())).toList(),
                () -> RegistryDataLoader.load(resources, context, registries, executor, pendingTags)));
        }
    }

    @Inject(method = "logErrors", at = @At("RETURN"))
    private static void modjs$keepErrors(Map<?, Exception> errors, CallbackInfoReturnable<ReportedException> callback) {
        BrokenDataRetry.record(errors, callback.getReturnValue());
    }
}
