package com.itmecasey.modjs.script;

import java.util.ArrayList;
import java.util.List;

/**
 * Snapshot model for the in-game Script Inspector ({@code /modjs ui}) and status commands.
 * Summarizes loaded script counts and errors across startup, server, and client script managers.
 */
public final class ScriptInspector {
    public record GroupSummary(ScriptType type, int loadedCount, List<String> errors) {
        public boolean hasErrors() {
            return !errors.isEmpty();
        }
    }

    public record Snapshot(List<GroupSummary> groups) {
        public int totalLoaded() {
            int total = 0;
            for (GroupSummary group : groups) {
                total += group.loadedCount();
            }
            return total;
        }

        public int totalErrors() {
            int total = 0;
            for (GroupSummary group : groups) {
                total += group.errors().size();
            }
            return total;
        }

        /** Formats a plain-text report suitable for chat, logs, or a scrollable screen. */
        public List<String> lines() {
            List<String> out = new ArrayList<>();
            out.add("ModJS Script Inspector - " + totalLoaded() + " script(s), " + totalErrors() + " error(s)");
            for (GroupSummary group : groups) {
                out.add("[" + group.type().name() + "] " + group.loadedCount() + " loaded, " + group.errors().size() + " error(s)");
                for (String error : group.errors()) {
                    out.add("  ! " + error);
                }
            }
            return out;
        }
    }

    private ScriptInspector() {
    }

    public static Snapshot capture() {
        List<GroupSummary> groups = new ArrayList<>(ScriptType.values().length);
        for (ScriptType type : ScriptType.values()) {
            ScriptManager manager = ScriptManager.of(type);
            groups.add(new GroupSummary(type, manager.loadedCount(), List.copyOf(manager.errors())));
        }
        return new Snapshot(List.copyOf(groups));
    }
}
