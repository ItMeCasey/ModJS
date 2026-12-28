package com.itmecasey.modjs.library;

import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Exports a shareable ModJS script pack zip ({@code modjs/exported/<name>.zip}) containing
 * scripts, configs, and a generated {@code modjs-pack.json} manifest via {@code /modjs export <name>}.
 */
public final class PackExporter {
    private static final List<String> FOLDERS = List.of("startup_scripts", "server_scripts", "client_scripts", "config", "tests");

    private PackExporter() {
    }

    public static Path export(Path modjsRoot, String rawName) throws IOException {
        String name = (rawName == null || rawName.isBlank()) ? "modjs-pack" : rawName.trim().replaceAll("[^a-zA-Z0-9._-]", "_");
        Path outDir = modjsRoot.resolve("exported");
        Files.createDirectories(outDir);
        Path zipPath = outDir.resolve(name + ".zip");

        int fileCount = 0;
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipPath))) {
            JsonObject manifest = new JsonObject();
            manifest.addProperty("id", name.toLowerCase(java.util.Locale.ROOT));
            manifest.addProperty("name", name);
            manifest.addProperty("version", "1.0.0");
            manifest.addProperty("description", "Exported ModJS script pack");
            zos.putNextEntry(new ZipEntry("modjs-pack.json"));
            zos.write(manifest.toString().getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();

            for (String folder : FOLDERS) {
                Path dir = modjsRoot.resolve(folder);
                if (!Files.isDirectory(dir)) {
                    continue;
                }
                try (Stream<Path> stream = Files.walk(dir)) {
                    List<Path> files = stream.filter(Files::isRegularFile).toList();
                    for (Path file : files) {
                        String entryName = modjsRoot.relativize(file).toString().replace('\\', '/');
                        zos.putNextEntry(new ZipEntry(entryName));
                        Files.copy(file, zos);
                        zos.closeEntry();
                        fileCount++;
                    }
                }
            }
        }
        return zipPath;
    }
}
