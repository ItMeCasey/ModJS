package com.itmecasey.modjs.event;

import com.itmecasey.modjs.script.ModJSContextFactory;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Availability guards for event dispatch: a runaway handler is aborted by the per-invocation execution budget, and a handler
 * that throws an {@link Error} is logged and dropped instead of escaping out of {@link EventGroup#post}. Scripts are a trusted
 * model like KubeJS; these protect the server thread from a <em>buggy</em> trusted script, not from a hostile one.
 */
class ScriptBudgetTest {
    @TempDir
    Path root;

    /** An event whose accessor throws an {@link Error} (not a RhinoException), standing in for a handler that blows the stack. */
    public static final class Boom extends EventJS {
        public Object boom() {
            throw new StackOverflowError("simulated deep recursion in a handler");
        }
    }

    @BeforeEach
    void setUp() {
        ScriptManager.setRoot(root);
        for (ScriptType type : ScriptType.values()) {
            EventGroups.clear(type);
        }
        // A short limit so the infinite-loop test aborts in a fraction of a second and never hangs the suite.
        ModJSContextFactory.setLimitMillisForTest(200L);
    }

    @AfterEach
    void tearDown() {
        ModJSContextFactory.setLimitMillisForTest(null);
    }

    private void load(String source) throws IOException {
        Path file = root.resolve(ScriptType.SERVER.directory).resolve("s.js");
        Files.createDirectories(file.getParent());
        Files.writeString(file, source);
        ScriptManager.of(ScriptType.SERVER).reload();
        assertTrue(ScriptManager.of(ScriptType.SERVER).errors().isEmpty(),
            ScriptManager.of(ScriptType.SERVER).errors().toString());
    }

    @Test
    void infiniteLoopHandlerIsAbortedByTheBudget() throws IOException {
        load("ServerEvents.recipes(e => { while (true) {} });");
        // The outer timeout only guards the test: with the budget working, post() returns in ~200 ms, well under this.
        assertTimeoutPreemptively(Duration.ofSeconds(15), () ->
            assertDoesNotThrow(() -> EventGroups.SERVER.post("recipes", new Boom())));
        assertFalse(ScriptManager.of(ScriptType.SERVER).errors().isEmpty(), "the abort should be recorded as a script error");
        assertTrue(ScriptManager.of(ScriptType.SERVER).errors().stream().anyMatch(e -> e.contains("aborted")),
            "the recorded error should name the timeout: " + ScriptManager.of(ScriptType.SERVER).errors());
    }

    @Test
    void handlerThrowingAnErrorDoesNotEscapePost() throws IOException {
        load("ServerEvents.recipes(e => e.boom());");
        // A StackOverflowError from the handler must be caught (Throwable, not just RhinoException) and dropped, not thrown to the caller.
        assertDoesNotThrow(() -> EventGroups.SERVER.post("recipes", new Boom()));
        assertFalse(ScriptManager.of(ScriptType.SERVER).errors().isEmpty(), "the handler error should be recorded");
    }
}
