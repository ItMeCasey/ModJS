package com.itmecasey.modjs.script;

import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.event.EventJS;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScriptEngineTest {
    @TempDir
    Path root;

    @BeforeEach
    void setUp() {
        ScriptManager.setRoot(root);
        for (ScriptType type : ScriptType.values()) {
            EventGroups.clear(type);
        }
    }

    private void write(ScriptType type, String name, String source) throws IOException {
        Path file = root.resolve(type.directory).resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, source);
    }

    public static final class TestEvent extends EventJS {
        public int value;

        public int getValue() {
            return value;
        }

        public void add(int amount) {
            value += amount;
        }
    }

    @Test
    void runsScriptsAndHandlersInOrder() throws IOException {
        write(ScriptType.SERVER, "a.js", "ServerEvents.recipes(e => e.add(1));");
        write(ScriptType.SERVER, "sub/b.js", "ServerEvents.recipes(function (e) { e.add(10); });");
        ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
        manager.reload();

        assertEquals(2, manager.loadedCount());
        assertTrue(manager.errors().isEmpty(), manager.errors().toString());

        TestEvent event = new TestEvent();
        EventGroups.SERVER.post("recipes", event);
        assertEquals(11, event.getValue());
    }

    @Test
    void idFilteredHandlersOnlyRunForTheirId() throws IOException {
        write(ScriptType.SERVER, "tags.js",
            "ServerEvents.tags('item', e => e.add(1)); ServerEvents.tags('block', e => e.add(100));");
        ScriptManager.of(ScriptType.SERVER).reload();

        TestEvent event = new TestEvent();
        EventGroups.SERVER.post("tags", "item", event);
        assertEquals(1, event.getValue());
    }

    @Test
    void reloadDropsOldHandlers() throws IOException {
        write(ScriptType.SERVER, "a.js", "ServerEvents.recipes(e => e.add(1));");
        ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
        manager.reload();
        manager.reload();

        TestEvent event = new TestEvent();
        EventGroups.SERVER.post("recipes", event);
        assertEquals(1, event.getValue());
    }

    @Test
    void cancelIsReported() throws IOException {
        write(ScriptType.SERVER, "c.js", "BlockEvents.broken(e => e.cancel());");
        ScriptManager.of(ScriptType.SERVER).reload();

        assertTrue(EventGroups.BLOCK.post("broken", new TestEvent()));
        assertFalse(EventGroups.BLOCK.post("placed", new TestEvent()));
    }

    @Test
    void scriptErrorsAreCollectedNotThrown() throws IOException {
        write(ScriptType.SERVER, "bad.js", "this is not javascript (");
        write(ScriptType.SERVER, "good.js", "ServerEvents.recipes(e => e.add(5));");
        ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
        manager.reload();

        assertEquals(1, manager.errors().size());
        assertTrue(manager.errors().get(0).contains("bad.js"));
        TestEvent event = new TestEvent();
        EventGroups.SERVER.post("recipes", event);
        assertEquals(5, event.getValue());
    }

    @Test
    void handlerErrorsAreCollected() throws IOException {
        write(ScriptType.SERVER, "boom.js", "ServerEvents.recipes(e => { throw new Error('boom'); });");
        ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
        manager.reload();
        EventGroups.SERVER.post("recipes", new TestEvent());

        assertEquals(1, manager.errors().size());
        assertTrue(manager.errors().get(0).contains("boom"));
    }

    @Test
    void eventsRejectedInWrongScriptType() throws IOException {
        write(ScriptType.CLIENT, "x.js", "ServerEvents.recipes(e => e.add(1));");
        ScriptManager manager = ScriptManager.of(ScriptType.CLIENT);
        manager.reload();

        assertEquals(1, manager.errors().size());
        TestEvent event = new TestEvent();
        EventGroups.SERVER.post("recipes", event);
        assertEquals(0, event.getValue());
    }

    @Test
    void sandboxBlocksDangerousClasses() throws IOException {
        write(ScriptType.SERVER, "evil.js", "Java.loadClass('java.lang.Runtime');");
        write(ScriptType.SERVER, "evil2.js", "Java.loadClass('java.io.File');");
        write(ScriptType.SERVER, "ok.js", "Java.loadClass('java.util.ArrayList');");
        ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
        manager.reload();

        assertEquals(2, manager.errors().size(), manager.errors().toString());
        assertEquals(1, manager.loadedCount());
    }

    @Test
    void consoleAndGlobalWork() throws IOException {
        write(ScriptType.STARTUP, "g.js", "global.answer = 42; console.log('hello', 1);");
        write(ScriptType.SERVER, "h.js", "ServerEvents.recipes(e => e.add(global.answer));");
        ScriptManager.of(ScriptType.STARTUP).reload();
        ScriptManager.of(ScriptType.SERVER).reload();

        TestEvent event = new TestEvent();
        EventGroups.SERVER.post("recipes", event);
        assertEquals(42, event.getValue());
    }

    public static final class FakeState {
        private final String id;

        public FakeState(String id) {
            this.id = id;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof FakeState other && id.equals(other.id);
        }

        @Override
        public int hashCode() {
            return id.hashCode();
        }

        @Override
        public String toString() {
            return "Block{" + id + "}[]";
        }
    }

    public static final class FakeStateFacade implements org.mozilla.javascript.Wrapper {
        private final FakeState state;

        public FakeStateFacade(FakeState state) {
            this.state = state;
        }

        public String getBlockId() {
            return state.id;
        }

        public boolean isAir() {
            return false;
        }

        @Override
        public Object unwrap() {
            return state;
        }

        @Override
        public String toString() {
            return getBlockId() + "{}";
        }
    }

    public static final class FakeLevel {
        public FakeState getState(String id) {
            return new FakeState(id);
        }

        public FakeStateFacade getFacadeDirectly(String id) {
            return new FakeStateFacade(new FakeState(id));
        }

        public String sendBlockUpdated(String pos, FakeState oldState, FakeState newState, int flags) {
            return pos + ":" + oldState.id + ":" + (oldState == newState) + ":" + flags;
        }
    }

    @Test
    void wrapperFacadeUnwrapsForJavaCallsWhileKeepingFacadeMembers() {
        java.util.function.UnaryOperator<Object> adapter = obj -> obj instanceof FakeState s ? new FakeStateFacade(s) : null;
        ModJSContextFactory.addWrapAdapter(adapter);
        try {
            ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
            manager.reload();
            org.mozilla.javascript.ScriptableObject.putProperty(manager.scope(), "fakeLevel", new FakeLevel());
            Object result = manager.eval(
                "var s = fakeLevel.getState('minecraft:stone');"
                    + "var sSame = fakeLevel.getState('minecraft:stone');"
                    + "var d = fakeLevel.getFacadeDirectly('minecraft:oak_log');"
                    + "var fn = s.getBlockId;"
                    + "[s.getBlockId(), s.blockId, s.air, s.isAir(), fn(), s.getBlockId.call(d), String(s),"
                    + " s.getBlockId === s.getBlockId, s.equals(s), s.equals(sSame), s.equals(d), s.equals(null),"
                    + " s.hashCode() === sSame.hashCode(),"
                    + " fakeLevel.sendBlockUpdated('p', s, s, 3),"
                    + " fakeLevel.sendBlockUpdated('q', d, d, 3)].join('|');",
                "facade_unwrap.js"
            );
            assertTrue(manager.errors().isEmpty(), manager.errors().toString());
            assertEquals(
                "minecraft:stone|minecraft:stone|false|false|minecraft:stone|minecraft:oak_log|minecraft:stone{}|"
                    + "true|true|true|false|false|true|"
                    + "p:minecraft:stone:true:3|q:minecraft:oak_log:true:3",
                String.valueOf(result)
            );
            manager.eval("s.getBlockId.call({});", "bad_receiver.js");
            assertEquals(1, manager.errors().size(), manager.errors().toString());
        } finally {
            ModJSContextFactory.removeWrapAdapter(adapter);
        }
    }

    @Test
    void getClassRemainsBlockedBySandbox() throws IOException {
        write(ScriptType.SERVER, "cls.js", "Java.loadClass('java.lang.Class');");
        write(ScriptType.SERVER, "obj_cls.js", "var ArrayList = Java.loadClass('java.util.ArrayList'); var x = new ArrayList(); x.getClass();");
        ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
        manager.reload();

        assertEquals(2, manager.errors().size(), manager.errors().toString());
        assertTrue(manager.errors().stream().allMatch(e -> e.contains("java.lang.Class")), manager.errors().toString());
    }

    @Test
    void letIsBlockScopedInRhino193WhileConstIsFunctionScoped() throws IOException {
        write(ScriptType.SERVER, "let_ok.js",
            "if (true) { let t = 1; } if (true) { let t = 2; }"
                + "var out = []; for (var i = 0; i < 3; i++) { let v = i; out.push(v); }"
                + "global.letLoop = out.join(',');");
        write(ScriptType.SERVER, "const_sibling.js", "if (true) { const t = 1; } if (true) { const t = 2; }");
        ScriptManager manager = ScriptManager.of(ScriptType.SERVER);
        manager.reload();

        assertEquals("0,1,2", String.valueOf(manager.eval("global.letLoop", "check.js")));
        assertEquals(1, manager.errors().size(), manager.errors().toString());
        assertTrue(manager.errors().get(0).contains("redeclaration of const t"), manager.errors().toString());
        Object constLoop = manager.eval("var c = []; for (var j = 0; j < 3; j++) { const v = j; c.push(v); } c.join(',');", "const_loop.js");
        assertEquals("0,0,0", String.valueOf(constLoop));
    }
}
