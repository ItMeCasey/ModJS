package com.itmecasey.modjs.library;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.modjs.script.ScriptManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Manages the ModJS Script Library: bundled versioned packages, user-dropped zip/folder packages
 * in {@code modjs/library/}, persistent enable/version state in {@code modjs/library/state.json},
 * and synchronization with {@link ScriptManager} extra roots.
 */
public final class ScriptLibrary {
    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String RESOURCE_BASE = "/modjs_library/";

    private static final Set<String> ENABLED = new LinkedHashSet<>();
    private static final Map<String, String> INSTALLED_VERSIONS = new LinkedHashMap<>();
    private static final List<Path> ACTIVE_ROOTS = new ArrayList<>();
    private static volatile boolean loadedState = false;
    private static volatile boolean restartNeeded = false;

    private ScriptLibrary() {
    }

    /** A library package entry combining installed disk state and bundled catalog metadata. */
    public record Entry(
        PackageManifest manifest,
        PackageManifest bundledManifest,
        boolean installed,
        boolean enabled,
        boolean updateAvailable,
        Path rootPath
    ) {
        public String id() {
            return manifest.id();
        }
    }

    public static Path libraryDir() {
        return ScriptManager.root().resolve("library");
    }

    private static Path disabledDir() {
        return ScriptManager.root().resolve("disabled-library");
    }

    public static Path stateFile() {
        return libraryDir().resolve("state.json");
    }

    public static boolean isRestartNeeded() {
        return restartNeeded;
    }

    /** Initializes {@code modjs/library/}, extracts any dropped zips, loads state, and registers enabled roots. */
    public static synchronized void init() {
        loadedState = false;
        ensureInitialized();
        syncRoots();
    }

    private static void ensureInitialized() {
        if (loadedState) {
            return;
        }
        loadedState = true;
        try {
            Files.createDirectories(libraryDir());
        } catch (IOException e) {
            LOGGER.warn("Could not create library directory {}: {}", libraryDir(), e.getMessage());
        }
        unpackDroppedZips();
        loadState();
    }

    private static void loadState() {
        ENABLED.clear();
        INSTALLED_VERSIONS.clear();
        Path file = stateFile();
        if (!Files.exists(file)) {
            return;
        }
        try {
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
            if (obj.has("enabled") && obj.get("enabled").isJsonArray()) {
                for (JsonElement el : obj.getAsJsonArray("enabled")) {
                    if (!el.isJsonNull()) {
                        ENABLED.add(el.getAsString());
                    }
                }
            }
            if (obj.has("installedVersions") && obj.get("installedVersions").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : obj.getAsJsonObject("installedVersions").entrySet()) {
                    if (!entry.getValue().isJsonNull()) {
                        INSTALLED_VERSIONS.put(entry.getKey(), entry.getValue().getAsString());
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Could not read library state {}: {}", file, e.getMessage());
        }
    }

    private static void saveState() {
        try {
            Files.createDirectories(libraryDir());
            JsonObject obj = new JsonObject();
            JsonArray enabledArr = new JsonArray();
            for (String id : ENABLED) {
                enabledArr.add(id);
            }
            obj.add("enabled", enabledArr);
            JsonObject versionsObj = new JsonObject();
            for (Map.Entry<String, String> entry : INSTALLED_VERSIONS.entrySet()) {
                versionsObj.addProperty(entry.getKey(), entry.getValue());
            }
            obj.add("installedVersions", versionsObj);
            Files.writeString(stateFile(), GSON.toJson(obj), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.error("Failed to save library state {}: {}", stateFile(), e.getMessage());
        }
    }

    /** Returns all known packages (bundled + local folders in {@code modjs/library/}). */
    public static synchronized List<Entry> list() {
        ensureInitialized();
        unpackDroppedZips();
        Map<String, PackageManifest> bundled = loadBundledCatalog();
        Map<String, PackageManifest> local = loadLocalPackages(libraryDir());
        Map<String, PackageManifest> disabled = loadLocalPackages(disabledDir());

        Set<String> allIds = new LinkedHashSet<>();
        allIds.addAll(bundled.keySet());
        allIds.addAll(local.keySet());
        allIds.addAll(disabled.keySet());

        List<Entry> entries = new ArrayList<>(allIds.size());
        for (String id : allIds) {
            PackageManifest b = bundled.get(id);
            PackageManifest l = local.get(id);
            boolean installed = l != null;
            PackageManifest saved = installed ? l : disabled.get(id);
            PackageManifest manifest = saved == null ? b : saved;
            boolean enabled = installed && ENABLED.contains(id);
            boolean updateAvailable = saved != null && b != null && PackageManifest.compareVersion(b.version(), saved.version()) > 0;
            Path root = !installed && saved != null ? disabledDir() : libraryDir();
            entries.add(new Entry(manifest, b, installed, enabled, updateAvailable, root.resolve(id)));
        }
        return Collections.unmodifiableList(entries);
    }

    public static synchronized Entry get(String id) {
        for (Entry entry : list()) {
            if (entry.id().equals(id)) {
                return entry;
            }
        }
        return null;
    }

    /** Enables a package, extracting it from the bundled library if not already on disk. */
    public static synchronized Entry enable(String id) {
        ensureInitialized();
        Entry entry = get(id);
        if (entry == null) {
            throw new IllegalArgumentException("Unknown library package: " + id);
        }
        if (!entry.installed()) {
            if (entry.rootPath().getParent().equals(disabledDir())) {
                movePackage(id, disabledDir(), libraryDir());
            } else if (entry.bundledManifest() != null) {
                extractBundledPackage(entry.bundledManifest(), libraryDir());
            }
        }
        ENABLED.add(id);
        if (entry.manifest().requiresRestart()) {
            restartNeeded = true;
        }
        saveState();
        syncRoots();
        return get(id);
    }

    /** Removes the package from the active library and keeps a recoverable copy. */
    public static synchronized Entry disable(String id) {
        ensureInitialized();
        Entry entry = get(id);
        if (entry == null) {
            throw new IllegalArgumentException("Unknown library package: " + id);
        }
        if (entry.installed()) {
            movePackage(id, libraryDir(), disabledDir());
        }
        if (entry.manifest().requiresRestart()) {
            restartNeeded = true;
        }
        ENABLED.remove(id);
        saveState();
        syncRoots();
        return get(id);
    }

    /** Updates an installed bundled package to the bundled version while preserving user configs. */
    public static synchronized Entry update(String id) {
        ensureInitialized();
        Entry entry = get(id);
        if (entry == null || entry.bundledManifest() == null) {
            throw new IllegalArgumentException("No bundled update available for: " + id);
        }
        extractBundledPackage(entry.bundledManifest(), entry.rootPath().getParent());
        if (entry.bundledManifest().requiresRestart()) {
            restartNeeded = true;
        }
        saveState();
        syncRoots();
        return get(id);
    }

    /** Synchronizes enabled package roots with {@link ScriptManager}. */
    public static synchronized void syncRoots() {
        ensureInitialized();
        for (Path oldRoot : ACTIVE_ROOTS) {
            ScriptManager.removeRoot(oldRoot);
        }
        ACTIVE_ROOTS.clear();
        for (String id : ENABLED) {
            Path pkgRoot = libraryDir().resolve(id);
            if (Files.isDirectory(pkgRoot) && Files.exists(pkgRoot.resolve("modjs-pack.json"))) {
                ScriptManager.addRoot(pkgRoot);
                ACTIVE_ROOTS.add(pkgRoot);
            }
        }
    }

    private static Map<String, PackageManifest> loadBundledCatalog() {
        Map<String, PackageManifest> map = new LinkedHashMap<>();
        String indexText = readResourceText(RESOURCE_BASE + "index.json");
        if (indexText == null) {
            return map;
        }
        try {
            JsonArray arr = JsonParser.parseString(indexText).getAsJsonArray();
            for (JsonElement el : arr) {
                String id = el.getAsString();
                String packText = readResourceText(RESOURCE_BASE + id + "/modjs-pack.json");
                if (packText != null) {
                    PackageManifest manifest = PackageManifest.parse(packText);
                    map.put(manifest.id(), manifest);
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to parse bundled library index: {}", e.getMessage());
        }
        return map;
    }

    private static Map<String, PackageManifest> loadLocalPackages(Path dir) {
        Map<String, PackageManifest> map = new LinkedHashMap<>();
        if (!Files.isDirectory(dir)) {
            return map;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            Path expectedDir = ScriptManager.root().toRealPath().resolve(dir.getFileName());
            if (!dir.toRealPath().equals(expectedDir)) {
                return map;
            }
            for (Path child : stream) {
                if (!Files.isDirectory(child) || !child.toRealPath().equals(expectedDir.resolve(child.getFileName()))) {
                    continue;
                }
                Path manifestFile = child.resolve("modjs-pack.json");
                if (Files.exists(manifestFile)) {
                    try {
                        PackageManifest m = PackageManifest.parse(Files.readString(manifestFile, StandardCharsets.UTF_8));
                        if (m.id().equals(child.getFileName().toString())) {
                            map.put(m.id(), m);
                        }
                    } catch (Exception e) {
                        LOGGER.warn("Invalid package manifest {}: {}", manifestFile, e.getMessage());
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Could not scan library folder {}: {}", dir, e.getMessage());
        }
        return map;
    }

    private static void movePackage(String id, Path sourceDir, Path destinationDir) {
        try {
            Path root = ScriptManager.root().toRealPath();
            Path source = sourceDir.resolve(id);
            Path destination = destinationDir.resolve(id);
            Path realSource = root.resolve(sourceDir.getFileName()).resolve(id);
            Path realDestinationDir = root.resolve(destinationDir.getFileName());
            if (!source.toRealPath().equals(realSource)
                || (Files.exists(destinationDir) && !destinationDir.toRealPath().equals(realDestinationDir))) {
                throw new IOException("Package path is outside the library folders");
            }
            Files.createDirectories(destinationDir);
            Files.move(source, destination);
        } catch (IOException e) {
            LOGGER.warn("Could not move library package '{}'", id, e);
            throw new IllegalArgumentException("Could not move library package " + id + ". See the ModJS log.", e);
        }
    }

    private static void extractBundledPackage(PackageManifest manifest, Path directory) {
        Path targetDir = directory.resolve(manifest.id());
        try {
            Files.createDirectories(targetDir);
            String packJson = readResourceText(RESOURCE_BASE + manifest.id() + "/modjs-pack.json");
            if (packJson != null) {
                Files.writeString(targetDir.resolve("modjs-pack.json"), packJson, StandardCharsets.UTF_8);
            }
            for (String rel : manifest.files()) {
                Path dest = targetDir.resolve(rel).normalize();
                if (!dest.startsWith(targetDir)) {
                    continue;
                }
                byte[] bytes = readResourceBytes(RESOURCE_BASE + manifest.id() + "/" + rel);
                if (bytes != null) {
                    Files.createDirectories(dest.getParent());
                    Files.write(dest, bytes);
                } else {
                    LOGGER.warn("Bundled library resource missing: {}{}/{}", RESOURCE_BASE, manifest.id(), rel);
                }
            }
            INSTALLED_VERSIONS.put(manifest.id(), manifest.version());
        } catch (IOException e) {
            LOGGER.error("Failed to extract library package '{}': {}", manifest.id(), e.getMessage());
        }
    }

    /** Extracts any user-dropped {@code .zip} archives in {@code modjs/library/} into {@code modjs/library/<id>/}. */
    private static void unpackDroppedZips() {
        Path dir = libraryDir();
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.zip")) {
            for (Path zipPath : stream) {
                unpackSingleZip(zipPath);
            }
        } catch (IOException e) {
            LOGGER.warn("Could not scan library zips in {}: {}", dir, e.getMessage());
        }
    }

    private static void unpackSingleZip(Path zipPath) {
        PackageManifest manifest = null;
        try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(zipPath))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (!entry.isDirectory() && entry.getName().equals("modjs-pack.json")) {
                    manifest = PackageManifest.parse(new String(zis.readAllBytes(), StandardCharsets.UTF_8));
                    break;
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Skipping invalid library zip {}: {}", zipPath.getFileName(), e.getMessage());
            return;
        }
        if (manifest == null) {
            return;
        }
        Path targetDir = libraryDir().resolve(manifest.id()).normalize();
        if (!libraryDir().normalize().equals(targetDir.getParent()) || Files.exists(disabledDir().resolve(manifest.id()))) {
            return;
        }
        try {
            Path installedManifest = targetDir.resolve("modjs-pack.json");
            if (Files.exists(installedManifest)) {
                PackageManifest installed = PackageManifest.parse(Files.readString(installedManifest, StandardCharsets.UTF_8));
                if (PackageManifest.compareVersion(installed.version(), manifest.version()) >= 0) {
                    return;
                }
            }
            Files.createDirectories(targetDir);
            try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(zipPath))) {
                ZipEntry entry;
                while ((entry = zis.getNextEntry()) != null) {
                    if (entry.isDirectory()) {
                        continue;
                    }
                    Path dest = targetDir.resolve(entry.getName()).normalize();
                    if (!dest.startsWith(targetDir)) {
                        continue;
                    }
                    Files.createDirectories(dest.getParent());
                    Files.write(dest, zis.readAllBytes());
                }
            }
            INSTALLED_VERSIONS.put(manifest.id(), manifest.version());
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Failed to unpack library zip {}: {}", zipPath.getFileName(), e.getMessage());
        }
    }

    private static String readResourceText(String path) {
        byte[] bytes = readResourceBytes(path);
        return bytes == null ? null : new String(bytes, StandardCharsets.UTF_8);
    }

    private static byte[] readResourceBytes(String path) {
        try (InputStream in = ScriptLibrary.class.getResourceAsStream(path)) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }
}
