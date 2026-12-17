package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.pack.ModJSPacks;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.repository.ServerPacksSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.LinkedHashSet;
import java.util.Set;

/** Adds ModJS's generated data pack and resource pack to the game's pack repositories. */
@Mixin(PackRepository.class)
public abstract class PackRepositoryMixin {
    @Shadow @Final @Mutable private Set<RepositorySource> sources;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void modjs$addGeneratedPack(RepositorySource[] given, CallbackInfo ci) {
        PackType type = null;
        for (RepositorySource source : given) {
            if (source instanceof ServerPacksSource) {
                type = PackType.SERVER_DATA;
            } else if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT
                && source instanceof net.minecraft.client.resources.ClientPackSource) {
                type = PackType.CLIENT_RESOURCES;
            }
        }
        if (type != null) {
            Set<RepositorySource> all = new LinkedHashSet<>(this.sources);
            all.add(ModJSPacks.source(type));
            this.sources = all;
        }
    }
}
