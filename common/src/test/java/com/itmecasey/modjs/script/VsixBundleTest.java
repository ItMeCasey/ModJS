package com.itmecasey.modjs.script;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VsixBundleTest {
    @TempDir
    Path root;

    @Test
    void theJarCarriesAnExtensionAndItIsWrittenToTheVscodeFolder() throws IOException {
        String name = VsixBundle.bundledName();
        assertNotNull(name, "no .vsix is bundled; run scripts/bundle_vsix.py");
        Path file = VsixBundle.extract(root);
        assertEquals(root.resolve("vscode").resolve(name), file);
        assertTrue(Files.size(file) > 5_000);
        // a .vsix is a zip with the extension manifest inside
        boolean manifest = false;
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(file))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                manifest |= entry.getName().equals("extension.vsixmanifest");
            }
        }
        assertTrue(manifest, "the bundled file is not a .vsix");
    }

    @Test
    void anExistingFileIsNeverReplacedAndNothingIsDeleted() throws IOException {
        Path dir = root.resolve("vscode");
        Files.createDirectories(dir);
        Path mine = dir.resolve(VsixBundle.bundledName());
        Files.writeString(mine, "edited by hand");
        Path other = dir.resolve("modjs-2020.1.1.vsix");
        Files.writeString(other, "an older version");

        VsixBundle.extract(root);
        VsixBundle.extract(root);

        assertArrayEquals("edited by hand".getBytes(), Files.readAllBytes(mine));
        assertEquals("an older version", Files.readString(other));
    }

    @Test
    void theBundledVersionMatchesTheExtensionSource() throws IOException {
        Path packageJson = Path.of("..", "vscode-modjs", "package.json");
        if (!Files.isRegularFile(packageJson)) {
            packageJson = Path.of("vscode-modjs", "package.json");
        }
        if (!Files.isRegularFile(packageJson)) {
            return; // the unit tests can run from a folder that has no copy of the extension source
        }
        String version = com.google.gson.JsonParser.parseString(Files.readString(packageJson)).getAsJsonObject().get("version").getAsString();
        assertEquals("modjs-" + version + ".vsix", VsixBundle.bundledName(), "vscode-modjs changed; run scripts/bundle_vsix.py");
    }
}
