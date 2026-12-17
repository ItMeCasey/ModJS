package com.itmecasey.modjs.unify;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Finds textures in every loaded mod's assets, for {@link ColorSampler}. */
public final class ModTextureFinder {
    private ModTextureFinder() {
    }

    public static ColorSampler.Finder create() {
        ColorSampler.Finder classPath = ColorSampler.classPath();
        return path -> {
            for (var mod : FabricLoader.getInstance().getAllMods()) {
                var file = mod.findPath("assets/" + mod.getMetadata().getId() + "/" + path);
                if (file.isPresent() && Files.isRegularFile(file.get())) {
                    try (InputStream in = Files.newInputStream(file.get())) {
                        return javax.imageio.ImageIO.read(in);
                    } catch (IOException e) {
                        // try the next mod
                    }
                }
            }
            return classPath.apply(path);
        };
    }
}
