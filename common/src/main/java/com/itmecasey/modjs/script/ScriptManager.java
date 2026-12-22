package com.itmecasey.modjs.script;

import com.itmecasey.modjs.ModJSInfo;
import com.itmecasey.modjs.event.EventGroups;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.RhinoException;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

/** Loads and runs the scripts of one {@link ScriptType}, and collects their errors. */
public final class ScriptManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(ModJSInfo.MOD_ID);
    private static final Map<ScriptType, ScriptManager> MANAGERS = new EnumMap<>(ScriptType.class);
    private static final ThreadLocal<ScriptType> LOADING = new ThreadLocal<>();
    private static Path root = Path.of("modjs");

    static {
        for (ScriptType type : ScriptType.values()) {
            MANAGERS.put(type, new ScriptManager(type));
        }
    }

    public static ScriptManager of(ScriptType type) {
        return MANAGERS.get(type);
    }

    /** The script type a scope belongs to (the scope a script was run in), or null when it is none of them. */
    public static ScriptType typeOf(Scriptable scope) {
        if (scope == null) {
            return null;
        }
        Scriptable top = ScriptableObject.getTopLevelScope(scope);
        for (ScriptType type : ScriptType.values()) {
            if (MANAGERS.get(type).scope == top) {
                return type;
            }
        }
        return null;
    }

    /** The type whose scripts are currently being loaded on this thread, or null. */
    public static ScriptType currentType() {
        return LOADING.get();
    }

    public static void setRoot(Path scriptRoot) {
        root = scriptRoot;
    }

    public static Path root() {
        return root;
    }

    /** Extra script packs, for example the {@code modjs/} folder inside another mod's jar. They load before the game folder's scripts. */
    private static final List<Path> EXTRA_ROOTS = new CopyOnWriteArrayList<>();

    /**
     * Adds a script pack: a folder (or a folder inside a jar) laid out like the game's {@code modjs/} folder, with
     * {@code startup_scripts}, {@code server_scripts}, {@code client_scripts}, {@code assets} and {@code data}. Call it before
     * the startup scripts run. Its scripts, assets and data load first, so the game folder's own files can override them.
     */
    public static void addRoot(Path packRoot) {
        if (packRoot != null && !EXTRA_ROOTS.contains(packRoot)) {
            EXTRA_ROOTS.add(packRoot);
        }
    }

    /** Removes a previously added script pack root. */
    public static void removeRoot(Path packRoot) {
        if (packRoot != null) {
            EXTRA_ROOTS.remove(packRoot);
        }
    }

    /** Removes every added pack. For tests; the game never unloads a pack. */
    public static void clearRoots() {
        EXTRA_ROOTS.clear();
    }

    /** Every folder to read assets and data from, in load order: the added packs, then the game folder. */
    public static List<Path> roots() {
        List<Path> all = new ArrayList<>(EXTRA_ROOTS);
        all.add(root);
        return all;
    }

    private final ScriptType type;
    private final ScriptConsole console;
    private final List<String> errors = new CopyOnWriteArrayList<>();
    private volatile Scriptable scope;
    private int loadedCount;
    /** Modules loaded with {@code require} since the last reload, by file; a module is added before it runs so cycles see its partial exports. */
    private final Map<Path, Scriptable> modules = new java.util.HashMap<>();
    /** The folder of the script that is loading right now, for relative requires in a plain script. */
    private volatile Path currentDir;

    private ScriptManager(ScriptType type) {
        this.type = type;
        this.console = new ScriptConsole(type, LOGGER);
    }

    public ScriptType type() {
        return type;
    }

    public Scriptable scope() {
        return scope;
    }

    public List<String> errors() {
        return Collections.unmodifiableList(errors);
    }

    public int loadedCount() {
        return loadedCount;
    }

    /**
     * The most recent errors kept per manager. Load errors are cleared on every reload, but runtime event handlers
     * (such as a {@code NetworkEvents.dataReceived} handler fed a hostile {@code modjs:data} packet) report errors
     * between reloads, so the list is capped to the most recent {@code MAX_ERRORS} to keep a flood of them — for
     * example a client spamming invalid payloads — from growing it without bound.
     */
    static final int MAX_ERRORS = 200;

    public void addError(String message) {
        record(message);
    }

    public void reportError(String where, RhinoException e) {
        String message = where + ": " + e.details()
            + (e.sourceName() != null ? " (" + e.sourceName() + "#" + e.lineNumber() + ")" : "");
        LOGGER.error("[{}] {}", type, message);
        record(message);
    }

    /**
     * Reports any failure of a script call, not only a {@link RhinoException}: an {@link Error} a handler provoked (a
     * {@link StackOverflowError}, an {@link OutOfMemoryError}) or the {@link ScriptAbortError} the execution budget throws.
     * Dispatch sites catch {@link Throwable} and route it here so a buggy trusted script is logged and dropped instead of
     * escaping into the game loop. Always logs; never swallows silently.
     */
    public void reportError(String where, Throwable t) {
        if (t instanceof RhinoException rhino) {
            reportError(where, rhino);
            return;
        }
        String reason = t instanceof ScriptAbortError ? t.getMessage() : t.toString();
        String message = where + ": " + reason;
        LOGGER.error("[{}] {}", type, message, t);
        record(message);
    }

    /** Appends an error, dropping the oldest once more than {@link #MAX_ERRORS} have piled up since the last reload. */
    private void record(String message) {
        synchronized (errors) {
            errors.add(message);
            while (errors.size() > MAX_ERRORS) {
                errors.remove(0);
            }
        }
    }

    public Path directory() {
        return root.resolve(type.directory);
    }

    /** Clears this type's handlers and errors, then runs every {@code .js} file under its directory in path order. */
    public synchronized void reload() {
        errors.clear();
        loadedCount = 0;
        modules.clear();
        EventGroups.clear(type);
        com.itmecasey.modjs.config.ConfigManager.scriptsReloading(type);
        com.itmecasey.modjs.villager.TradeOps.scriptsReloading(type);
        if (type == ScriptType.CLIENT) {
            com.itmecasey.modjs.client.overlay.Overlay.clear();
        }
        Path dir = directory();
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            LOGGER.error("Could not create {}", dir, e);
            errors.add("Could not create " + dir + ": " + e.getMessage());
            return;
        }

        List<Loaded> loaded = new ArrayList<>();
        for (Path packRoot : EXTRA_ROOTS) {
            readFolder(packRoot.resolve(type.directory), loaded);
        }
        readFolder(dir, loaded);
        // higher priority first; List.sort is stable, so equal priorities keep path order
        loaded.sort((a, b) -> Integer.compare(b.priority, a.priority));

        LOADING.set(type);
        try {
            scope = newScope();
            for (Loaded script : loaded) {
                runFile(script);
            }
        } finally {
            LOADING.remove();
        }
        if (type == ScriptType.SERVER) {
            com.itmecasey.modjs.worldcraft.WorldRecipes.rebuild();
        }
        LOGGER.info("[{}] loaded {} script(s), {} error(s)", type, loadedCount, errors.size());
    }

    /** Reads every {@code .js} file under a folder in path order; a folder that does not exist is skipped. */
    private void readFolder(Path dir, List<Loaded> loaded) {
        if (!Files.isDirectory(dir)) {
            return;
        }
        List<Path> files = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().endsWith(".js")).sorted().forEach(files::add);
        } catch (IOException e) {
            LOGGER.error("Could not list {}", dir, e);
            errors.add("Could not list " + dir + ": " + e.getMessage());
            return;
        }
        for (Path file : files) {
            readFile(dir, file, loaded);
        }
    }

    /** This type's script folders, absolute and normalized: the game folder first, then each added pack. */
    private List<Path> scriptDirs() {
        List<Path> dirs = new ArrayList<>();
        dirs.add(directory().toAbsolutePath().normalize());
        for (Path packRoot : EXTRA_ROOTS) {
            dirs.add(packRoot.resolve(type.directory).toAbsolutePath().normalize());
        }
        return dirs;
    }

    private Scriptable newScope() {
        return ModJSContextFactory.INSTANCE.call(cx -> {
            ScriptableObject fresh = cx.initSafeStandardObjects();
            Bindings.install(type, cx, fresh, console);
            ScriptableObject.putProperty(fresh, "require", new RequireFunction(this, null));
            return fresh;
        });
    }

    /** Evaluates source text in this type's scope, creating the scope first if needed. Used by tests and tools. */
    public synchronized Object eval(String source, String name) {
        ScriptType previous = LOADING.get();
        LOADING.set(type);
        try {
            if (scope == null) {
                scope = newScope();
            }
            return ModJSContextFactory.INSTANCE.call(cx -> cx.evaluateString(scope, source, name, 1, null));
        } catch (Throwable t) {
            // Throwable, not only RhinoException: the execution budget (ScriptAbortError) and a handler's Error must be reported, not escape.
            reportError(name, t);
            return null;
        } finally {
            if (previous == null) {
                LOADING.remove();
            } else {
                LOADING.set(previous);
            }
        }
    }

    private record Loaded(String name, String source, int priority, Path dir) {
    }

    private static final java.util.regex.Pattern PRIORITY_LINE =
        java.util.regex.Pattern.compile("^//\\s*priority\\s*:\\s*(.*?)\\s*$", java.util.regex.Pattern.CASE_INSENSITIVE);
    private static final java.util.regex.Pattern MODULE_LINE =
        java.util.regex.Pattern.compile("^//\\s*module\\s*$", java.util.regex.Pattern.CASE_INSENSITIVE);

    /** What a script's leading comment lines (blank lines and {@code //} comments before the first code line) declare. */
    private record Header(Integer priority, boolean moduleOnly) {
    }

    private static Header header(String source) {
        Integer priority = 0;
        boolean moduleOnly = false;
        for (String raw : source.split("\\R", -1)) {
            String line = raw.strip();
            if (line.startsWith("\uFEFF")) {
                line = line.substring(1).strip();
            }
            if (line.isEmpty()) {
                continue;
            }
            if (!line.startsWith("//")) {
                break;
            }
            java.util.regex.Matcher m = PRIORITY_LINE.matcher(line);
            if (m.matches()) {
                try {
                    priority = Integer.parseInt(m.group(1));
                } catch (NumberFormatException e) {
                    priority = null;
                }
            } else if (MODULE_LINE.matcher(line).matches()) {
                moduleOnly = true;
            }
        }
        return new Header(priority, moduleOnly);
    }

    /**
     * The load priority a script declares with a {@code // priority: N} line in its leading comment block. Higher numbers load
     * first; no line means 0. Returns null when the line is present but its value is not a whole number.
     */
    public static Integer priorityOf(String source) {
        return header(source).priority;
    }

    /**
     * True for a file that is only loaded by {@code require}: its first comment lines hold {@code // module}, or it sits in a
     * folder named {@code lib}. Such a file is not run on its own.
     */
    public static boolean isModuleOnly(String relativeName, String source) {
        String[] parts = relativeName.split("/");
        for (int i = 0; i < parts.length - 1; i++) {
            if (parts[i].equals("lib")) {
                return true;
            }
        }
        return header(source).moduleOnly;
    }

    private void readFile(Path dir, Path file, List<Loaded> out) {
        String name = dir.relativize(file).toString().replace('\\', '/');
        String source;
        try {
            source = Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.error("[{}] could not read {}", type, name, e);
            errors.add("Could not read " + name + ": " + e.getMessage());
            return;
        }
        if (isModuleOnly(name, source)) {
            return;
        }
        Integer priority = priorityOf(source);
        if (priority == null) {
            errors.add(name + ": priority must be a whole number, for example // priority: 10");
            priority = 0;
        }
        out.add(new Loaded(name, source, priority, file.getParent()));
    }

    private void runFile(Loaded script) {
        currentDir = script.dir;
        try {
            ModJSContextFactory.INSTANCE.call(cx -> cx.evaluateString(scope, script.source, script.name, 1, null));
            loadedCount++;
        } catch (Throwable t) {
            // Throwable, not only RhinoException: a loading script that times out (ScriptAbortError) or blows the stack is reported, not crashed on.
            reportError(script.name, t);
        } finally {
            currentDir = null;
        }
    }

    // -- require -------------------------------------------------------------------------------------------------

    /**
     * Loads a module for {@code require(spec)}: {@code './x'} and {@code '../x'} are relative to the requiring file's folder, anything else
     * is relative to this script type's folder. {@code .js} may be left off, a folder loads its {@code index.js}, and a {@code .json}
     * file gives its parsed content. The result is the module's {@code module.exports}; each file runs once per reload.
     */
    Object require(Context cx, String spec, Path baseDir) {
        List<Path> dirs = scriptDirs();
        Path primary = dirs.get(0);
        Path base = baseDir != null ? baseDir : currentDir != null ? currentDir : primary;
        Path file = null;
        if (spec.startsWith("./") || spec.startsWith("../")) {
            file = locate(base.resolve(spec).toAbsolutePath().normalize());
        } else {
            String bare = spec.startsWith("/") ? spec.substring(1) : spec;
            for (Path dir : dirs) {
                file = locate(dir.resolve(bare).toAbsolutePath().normalize());
                if (file != null) {
                    break;
                }
            }
        }
        Path root = null;
        if (file != null) {
            for (Path dir : dirs) {
                if (file.startsWith(dir)) {
                    root = dir;
                    break;
                }
            }
        }
        if (file == null || root == null) {
            throw Context.reportRuntimeError("Cannot find module '" + spec + "' in " + type.directory + "/ (tried " + spec + ", " + spec + ".js and "
                + spec + "/index.js)");
        }
        Scriptable cached = modules.get(file);
        if (cached != null) {
            return ScriptableObject.getProperty(cached, "exports");
        }
        String name = root.relativize(file).toString().replace('\\', '/');
        String source;
        try {
            source = Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw Context.reportRuntimeError("Could not read module " + name + ": " + e.getMessage());
        }
        Scriptable top = scope;
        Scriptable module = cx.newObject(top);
        Scriptable exports = cx.newObject(top);
        ScriptableObject.putProperty(module, "exports", exports);
        ScriptableObject.putProperty(module, "id", name);
        modules.put(file, module);
        if (name.endsWith(".json")) {
            Object parsed = org.mozilla.javascript.NativeJSON.parse(cx, top, source, (c, s, t, a) -> a[1]);
            ScriptableObject.putProperty(module, "exports", parsed);
            return parsed;
        }
        // the header and the source share line 1, so error lines match the file
        org.mozilla.javascript.Function fn = cx.compileFunction(top, "function (exports, require, module, __filename, __dirname) {" + source + "\n}", name, 1, null);
        Path dir = file.getParent();
        try {
            fn.call(cx, top, top, new Object[] {exports, new RequireFunction(this, dir), module, name, dir.toString()});
        } catch (RuntimeException e) {
            modules.remove(file);
            throw e;
        }
        return ScriptableObject.getProperty(module, "exports");
    }

    private static Path locate(Path wanted) {
        if (Files.isRegularFile(wanted)) {
            return wanted;
        }
        Path js = wanted.resolveSibling(wanted.getFileName() + ".js");
        if (Files.isRegularFile(js)) {
            return js;
        }
        Path json = wanted.resolveSibling(wanted.getFileName() + ".json");
        if (Files.isRegularFile(json)) {
            return json;
        }
        Path index = wanted.resolve("index.js");
        return Files.isRegularFile(index) ? index : null;
    }
}
