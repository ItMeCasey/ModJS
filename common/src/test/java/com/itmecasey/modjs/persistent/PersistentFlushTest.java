package com.itmecasey.modjs.persistent;

import com.itmecasey.modjs.script.ScriptManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Writes are coalesced: {@code set}/{@code remove} only mark the store dirty, and the single atomic file rewrite
 * happens on {@code flush()} (driven per server tick and on stop), never once per call.
 */
class PersistentFlushTest {
    @TempDir
    Path root;

    @BeforeEach
    void setUp() {
        ScriptManager.setRoot(root);
        PersistentBinding.resetCache();
    }

    @Test
    void manySetsDoNotWriteUntilFlush() {
        PersistentStore store = new PersistentBinding().store("counts");
        Path file = root.resolve("persistent/counts.json");

        for (int i = 0; i < 50; i++) {
            store.set("k" + i, i);
        }
        assertFalse(Files.exists(file), "no file write happens on set() before a flush/tick");
        // get() reads from memory, so it sees the latest value immediately after a set.
        assertEquals(49.0, store.get("k49"));

        store.flush();
        assertTrue(Files.isRegularFile(file), "flush writes the file exactly once");

        // The written contents are correct: read them back from a fresh store.
        PersistentBinding.resetCache();
        PersistentStore reread = new PersistentBinding().store("counts");
        assertEquals(0.0, reread.get("k0"));
        assertEquals(49.0, reread.get("k49"));
    }

    @Test
    void flushIsANoOpWhenNothingChanged() {
        PersistentStore store = new PersistentBinding().store("notes");
        Path file = root.resolve("persistent/notes.json");

        store.flush();
        assertFalse(Files.exists(file), "a clean store writes nothing");

        store.set("a", 1);
        store.flush();
        assertTrue(Files.isRegularFile(file));
        long firstModified = file.toFile().lastModified();

        // A second flush with no intervening change must not rewrite the file.
        store.flush();
        assertEquals(firstModified, file.toFile().lastModified(), "flush with no new changes does not rewrite");
    }

    @Test
    void flushAllAndResetCacheWritePendingData() {
        PersistentBinding binding = new PersistentBinding();
        binding.set("kills", 7);
        binding.store("world_notes").set("title", 2);

        // flushAll writes every dirty store (the per-tick / server-stop path).
        PersistentBinding.flushAll();
        assertTrue(Files.isRegularFile(root.resolve("persistent/main.json")));
        assertTrue(Files.isRegularFile(root.resolve("persistent/world_notes.json")));
        assertEquals(7.0, binding.get("kills"));

        // resetCache flushes before clearing, so data set but not yet flushed is not lost on reload.
        binding.set("later", 9);
        PersistentBinding.resetCache();
        PersistentStore reread = new PersistentBinding().store("main");
        assertEquals(9.0, reread.get("later"));
        assertEquals(7.0, reread.get("kills"));
    }
}
