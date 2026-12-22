package com.itmecasey.modjs.game;

import com.itmecasey.modjs.script.ModJSContextFactory;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mozilla.javascript.Function;

import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A runaway scheduled task must not freeze or crash the server tick: the execution budget aborts it and {@link Scheduler#tick}
 * catches the {@link Throwable}, records a script error and cancels the task.
 */
class SchedulerSafetyTest {
    @TempDir
    Path root;

    @BeforeEach
    void setUp() {
        ScriptManager.setRoot(root);
        Scheduler.reset();
        ModJSContextFactory.setLimitMillisForTest(200L);
    }

    @AfterEach
    void tearDown() {
        ModJSContextFactory.setLimitMillisForTest(null);
        Scheduler.reset();
    }

    @Test
    void infiniteLoopTaskIsAbortedAndCancelled() {
        // eval creates the SERVER scope and hands back the function the scheduler will run.
        Function loop = (Function) ScriptManager.of(ScriptType.SERVER).eval("(function () { while (true) {} })", "task");
        assertNotNull(loop, "eval should return the task function");
        Scheduler.Task task = Scheduler.every(1, loop);

        assertTimeoutPreemptively(Duration.ofSeconds(15), () -> assertDoesNotThrow(Scheduler::tick));

        assertTrue(task.isCancelled(), "a task that failed should be cancelled so it does not run again");
        assertFalse(ScriptManager.of(ScriptType.SERVER).errors().isEmpty(), "the abort should be recorded as a script error");
    }
}
