package com.itmecasey.modjs.library;

import com.itmecasey.modjs.script.ScriptManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class ScriptLibraryTest {
    @TempDir
    Path tempDir;

    @AfterEach
    void cleanup() {
        ScriptManager.clearRoots();
    }

    @Test
    void comparesSemverVersionsCorrectly() {
        assertTrue(PackageManifest.compareVersion("1.10.0", "1.2.0") > 0);
        assertTrue(PackageManifest.compareVersion("1.0.1", "1.0.0") > 0);
        assertEquals(0, PackageManifest.compareVersion("2.0.0", "2.0.0"));
        assertTrue(PackageManifest.compareVersion("0.9.9", "1.0.0") < 0);
    }

    @Test
    void bundledCatalogEnableDisableAndZipInstall() throws IOException {
        ScriptManager.setRoot(tempDir);
        ScriptLibrary.init();

        List<ScriptLibrary.Entry> entries = ScriptLibrary.list();
        assertTrue(entries.size() >= 11, "Expected all bundled example packages");
        assertTrue(entries.stream().anyMatch(e -> e.id().equals("ingame-info")));
        assertTrue(entries.stream().anyMatch(e -> e.id().equals("vein-miner")));

        // Enable ingame-info
        ScriptLibrary.Entry enabled = ScriptLibrary.enable("ingame-info");
        assertNotNull(enabled);
        assertTrue(enabled.installed());
        assertTrue(enabled.enabled());
        assertTrue(Files.exists(tempDir.resolve("library/ingame-info/client_scripts/ingame_info.js")));
        assertTrue(ScriptManager.roots().contains(tempDir.resolve("library/ingame-info")));

        // Reload state from disk
        ScriptLibrary.init();
        assertTrue(ScriptLibrary.get("ingame-info").enabled());

        // Disable ingame-info
        Path script = tempDir.resolve("library/ingame-info/client_scripts/ingame_info.js");
        Files.writeString(script, "// user edit");
        Files.createDirectories(tempDir.resolve("config"));
        Path config = tempDir.resolve("config/ingame_info-client.toml");
        Files.writeString(config, "enabled = false");
        ScriptLibrary.Entry disabled = ScriptLibrary.disable("ingame-info");
        assertFalse(disabled.enabled());
        assertFalse(disabled.installed());
        assertFalse(ScriptManager.roots().contains(tempDir.resolve("library/ingame-info")));
        assertFalse(Files.exists(script));
        assertEquals("// user edit", Files.readString(disabled.rootPath().resolve("client_scripts/ingame_info.js")));
        assertEquals("enabled = false", Files.readString(config));

        ScriptLibrary.init();
        assertFalse(ScriptLibrary.get("ingame-info").enabled());
        assertTrue(ScriptLibrary.enable("ingame-info").installed());
        assertEquals("// user edit", Files.readString(script));
        assertEquals("enabled = false", Files.readString(config));

        // Drop a custom zip package
        Path zipPath = tempDir.resolve("library/custom-pack-1.2.0.zip");
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipPath))) {
            zos.putNextEntry(new ZipEntry("modjs-pack.json"));
            zos.write("""
                {
                  "id": "custom-pack",
                  "name": "Custom Pack",
                  "version": "1.2.0",
                  "description": "User zip pack",
                  "sides": ["server"],
                  "requires_restart": false,
                  "files": ["server_scripts/hello.js"]
                }
                """.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
            zos.putNextEntry(new ZipEntry("server_scripts/hello.js"));
            zos.write("console.log('hi');\n".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }

        ScriptLibrary.Entry custom = ScriptLibrary.enable("custom-pack");
        assertNotNull(custom);
        assertEquals("1.2.0", custom.manifest().version());
        assertTrue(custom.enabled());
        Path customScript = tempDir.resolve("library/custom-pack/server_scripts/hello.js");
        assertTrue(Files.exists(customScript));
        Files.writeString(customScript, "// custom user edit");

        ScriptLibrary.disable("custom-pack");
        ScriptLibrary.init();
        assertFalse(ScriptLibrary.get("custom-pack").installed());
        assertFalse(Files.exists(customScript), "The original zip must not reinstall a disabled package");
        assertFalse(ScriptManager.roots().contains(tempDir.resolve("library/custom-pack")));
        assertTrue(ScriptLibrary.enable("custom-pack").enabled());
        assertEquals("// custom user edit", Files.readString(customScript));
    }
}
