package com.itmecasey.modjs.client;

import com.itmecasey.modjs.worldcraft.WorldCraftAdapters;
import com.itmecasey.modjs.worldcraft.WorldHandles;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.LinkedHashMap;
import java.util.Map;

/** Answers {@code Client.lookingAt()}, {@code Client.getWorld()} and {@code Client.isKeyHeld(id)} from the running game. */
final class ClientQueriesImpl implements ClientQueries.Provider, WindowBranding.Handler {
    private ClientQueriesImpl() {
    }

    static void install() {
        ClientQueriesImpl impl = new ClientQueriesImpl();
        ClientQueries.install(impl);
        WindowBranding.install(impl);
    }

    @Override
    public WorldHandles.LevelHandle level() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? null : new WorldCraftAdapters.Level(mc.level);
    }

    @Override
    public Map<String, Object> lookingAt() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        BlockPos pos = hit.getBlockPos();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("x", pos.getX());
        out.put("y", pos.getY());
        out.put("z", pos.getZ());
        out.put("id", BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(pos).getBlock()).toString());
        out.put("face", hit.getDirection().getName());
        out.put("distance", mc.player.getEyePosition().distanceTo(hit.getLocation()));
        return out;
    }

    @Override
    public boolean keyHeld(String id) {
        KeyMapping mapping = ScriptedKeys.get(id);
        return mapping != null && mapping.isDown();
    }

    @Override
    public boolean keyKnown(String id) {
        return ScriptedKeys.get(id) != null;
    }

    @Override
    public void applyTitle(String title) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return;
        }
        mc.execute(mc::updateTitle);
    }

    @Override
    public void applyIcon(String icon) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return;
        }
        mc.execute(() -> {
            try {
                if (icon == null) {
                    mc.getWindow().setIcon(mc.getVanillaPackResources(), com.mojang.blaze3d.platform.IconSet.RELEASE);
                    return;
                }
                net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.tryParse(icon);
                if (id == null) {
                    return;
                }
                net.minecraft.server.packs.resources.IoSupplier<java.io.InputStream> supplier = null;
                var res = mc.getResourceManager().getResource(id);
                if (res.isPresent()) {
                    supplier = () -> res.get().open();
                } else {
                    java.nio.file.Path local = mc.gameDirectory.toPath().resolve("modjs/assets").resolve(id.getNamespace()).resolve(id.getPath());
                    if (java.nio.file.Files.isRegularFile(local)) {
                        supplier = () -> java.nio.file.Files.newInputStream(local);
                    }
                }
                if (supplier == null) {
                    return;
                }
                final net.minecraft.server.packs.resources.IoSupplier<java.io.InputStream> iconSupplier = supplier;
                net.minecraft.server.packs.PackResources pack = new net.minecraft.server.packs.PackResources() {
                    @Override
                    public net.minecraft.server.packs.PackLocationInfo location() {
                        return new net.minecraft.server.packs.PackLocationInfo("modjs_window_icon", net.minecraft.network.chat.Component.literal("ModJS window icon"), net.minecraft.server.packs.repository.PackSource.BUILT_IN, java.util.Optional.empty());
                    }

                    @Override
                    public net.minecraft.server.packs.resources.IoSupplier<java.io.InputStream> getRootResource(String... paths) {
                        return paths.length > 0 && "icons".equals(paths[0]) ? iconSupplier : null;
                    }

                    @Override
                    public net.minecraft.server.packs.resources.IoSupplier<java.io.InputStream> getResource(net.minecraft.server.packs.PackType type, net.minecraft.resources.Identifier loc) {
                        return null;
                    }

                    @Override
                    public void listResources(net.minecraft.server.packs.PackType type, String ns, String prefix, ResourceOutput out) {
                    }

                    @Override
                    public java.util.Set<String> getNamespaces(net.minecraft.server.packs.PackType type) {
                        return java.util.Set.of();
                    }

                    @Override
                    public <T> T getMetadataSection(net.minecraft.server.packs.metadata.MetadataSectionType<T> type) {
                        return null;
                    }

                    @Override
                    public void close() {
                    }
                };
                mc.getWindow().setIcon(pack, com.mojang.blaze3d.platform.IconSet.RELEASE);
                WindowBranding.markIconApplied();
            } catch (Exception ignored) {
            }
        });
    }
}
