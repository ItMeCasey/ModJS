package com.itmecasey.modjs.script;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Writes the VS Code extension that ships inside the mod jar to {@code modjs/vscode/}, so a player can install it from the game folder
 * ("Extensions: Install from VSIX..."). The file name carries the extension's version: a new version of the mod brings a new file, and a
 * file that is already there is never replaced or deleted.
 */
public final class VsixBundle {
    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");

    private VsixBundle() {
    }

    /** The name of the bundled file, or null when this jar has none. */
    public static String bundledName() {
        try (InputStream in = VsixBundle.class.getResourceAsStream("/modjs/vscode/bundle.txt")) {
            if (in == null) {
                return null;
            }
            String name = new String(in.readAllBytes(), StandardCharsets.UTF_8).strip();
            return name.matches("modjs-[A-Za-z0-9.+-]+\\.vsix") ? name : null;
        } catch (IOException e) {
            return null;
        }
    }

    /** Creates {@code <root>/vscode/<name>.vsix} when it is not there yet. Returns the file, or null when the jar has none. */
    public static Path extract(Path root) {
        String name = bundledName();
        if (name == null) {
            return null;
        }
        try (InputStream in = VsixBundle.class.getResourceAsStream("/modjs/vscode/" + name)) {
            if (in == null) {
                return null;
            }
            Path dir = root.resolve("vscode");
            Files.createDirectories(dir);
            Path target = dir.resolve(name);
            if (SafeFiles.createIfAbsent(target, in.readAllBytes())) {
                LOGGER.info("Wrote the VS Code extension to {}", target);
            }
            return target;
        } catch (IOException e) {
            LOGGER.warn("Could not write the VS Code extension to {}", root.resolve("vscode"), e);
            return null;
        }
    }
}
