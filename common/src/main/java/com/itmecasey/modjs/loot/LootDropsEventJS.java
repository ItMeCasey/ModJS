package com.itmecasey.modjs.loot;

import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.event.EventJS;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * {@code ServerEvents.lootDrops}: runs for every loot table the game rolls (blocks, mobs, chests, fishing, other mods) and may change
 * the items that came out. The platform module builds the drops from the real item stacks and puts the result back.
 */
public final class LootDropsEventJS extends EventJS {
    /** One item stack of the loot. {@code stack} is the platform's own object for it, kept so enchantments and other data survive a count change. */
    public static final class Drop {
        private String id;
        private int count;
        private final Object stack;

        public Drop(String id, int count, Object stack) {
            this.id = id;
            this.count = count;
            this.stack = stack;
        }

        public String getId() {
            return id;
        }

        public int getCount() {
            return count;
        }

        /** The platform's stack when this drop is unchanged from the original, otherwise null (the platform builds a new stack). */
        public Object originalStack(String originalId) {
            return stack != null && id.equals(originalId) ? stack : null;
        }

        public Object stack() {
            return stack;
        }
    }

    private final String table;
    private final String block;
    private final String entity;
    private final String tool;
    private final List<Drop> drops;
    private boolean changed;

    public LootDropsEventJS(String table, String block, String entity, String tool, List<Drop> drops) {
        this.table = table == null ? "" : table;
        this.block = block == null ? "" : block;
        this.entity = entity == null ? "" : entity;
        this.tool = tool == null ? "" : tool;
        this.drops = new ArrayList<>(drops);
    }

    /** True when some script wants this event; the platform checks it first so unmodded loot costs nothing. */
    public static boolean wanted() {
        return EventGroups.SERVER.hasHandlers("lootDrops");
    }

    /** Runs the handlers and returns the event, whose {@link #drops()} hold the result. */
    public static LootDropsEventJS run(String table, String block, String entity, String tool, List<Drop> drops) {
        LootDropsEventJS event = new LootDropsEventJS(table, block, entity, tool, drops);
        EventGroups.SERVER.post("lootDrops", event);
        return event;
    }

    public boolean changed() {
        return changed;
    }

    public List<Drop> drops() {
        return drops;
    }

    // -- script API ----------------------------------------------------------------------------------------------

    /** The loot table id, for example {@code minecraft:blocks/stone} or {@code minecraft:chests/simple_dungeon}. */
    public String getTable() {
        return table;
    }

    /** The block that was broken ({@code minecraft:stone}), or an empty string when the loot does not come from a block. */
    public String getBlock() {
        return block;
    }

    /** The entity the loot belongs to ({@code minecraft:zombie}), or an empty string. */
    public String getEntity() {
        return entity;
    }

    /** The tool used ({@code minecraft:diamond_pickaxe}), or an empty string. */
    public String getTool() {
        return tool;
    }

    /** True when the table id matches a pattern where {@code *} stands for any text: {@code tableMatches('minecraft:blocks/*')}. */
    public boolean tableMatches(String pattern) {
        return matches(pattern, table);
    }

    /** Every drop as {@code {id, count}}, in a real script array so {@code length}, {@code map} and {@code forEach} work on every Rhino version. */
    public Object getDrops() {
        org.mozilla.javascript.Context cx = org.mozilla.javascript.Context.getCurrentContext();
        org.mozilla.javascript.Scriptable scope = com.itmecasey.modjs.script.ScriptManager.of(com.itmecasey.modjs.script.ScriptType.SERVER).scope();
        Object[] rows = new Object[drops.size()];
        for (int i = 0; i < rows.length; i++) {
            org.mozilla.javascript.Scriptable row = cx.newObject(scope);
            org.mozilla.javascript.ScriptableObject.putProperty(row, "id", drops.get(i).id);
            org.mozilla.javascript.ScriptableObject.putProperty(row, "count", (double) drops.get(i).count);
            rows[i] = row;
        }
        return cx.newArray(scope, rows);
    }

    /** How many items of an id (or pattern with {@code *}) are in the drops. */
    public int count(String pattern) {
        int total = 0;
        for (Drop drop : drops) {
            if (matches(pattern, drop.id)) {
                total += drop.count;
            }
        }
        return total;
    }

    public boolean has(String pattern) {
        return count(pattern) > 0;
    }

    /** Adds an item to the drops. */
    public void add(String id, int count) {
        if (count > 0) {
            drops.add(new Drop(id, count, null));
            changed = true;
        }
    }

    public void add(String id) {
        add(id, 1);
    }

    /** Removes every drop whose id matches the pattern ({@code 'minecraft:diamond'} or {@code 'minecraft:*_ore'}). Returns how many stacks went. */
    public int remove(String pattern) {
        int before = drops.size();
        drops.removeIf(drop -> matches(pattern, drop.id));
        if (drops.size() != before) {
            changed = true;
        }
        return before - drops.size();
    }

    /** Swaps one item for another, keeping the count. */
    public void replace(String fromPattern, String toId) {
        for (int i = 0; i < drops.size(); i++) {
            Drop drop = drops.get(i);
            if (matches(fromPattern, drop.id)) {
                drops.set(i, new Drop(toId, drop.count, null));
                changed = true;
            }
        }
    }

    /** Multiplies the count of the matching drops, rounding to the nearest whole number (at least 1 unless the factor is 0). */
    public void multiply(String pattern, double factor) {
        for (Drop drop : drops) {
            if (matches(pattern, drop.id)) {
                int next = factor <= 0 ? 0 : Math.max(1, (int) Math.round(drop.count * factor));
                if (next != drop.count) {
                    drop.count = next;
                    changed = true;
                }
            }
        }
        drops.removeIf(drop -> drop.count <= 0);
    }

    public void clear() {
        if (!drops.isEmpty()) {
            drops.clear();
            changed = true;
        }
    }

    /** Matches {@code text} against a pattern where {@code *} stands for any text. */
    public static boolean matches(String pattern, String text) {
        if (pattern == null || text == null) {
            return false;
        }
        if (!pattern.contains("*")) {
            return pattern.equals(text);
        }
        StringBuilder regex = new StringBuilder();
        for (String part : pattern.split("\\*", -1)) {
            if (regex.length() > 0) {
                regex.append(".*");
            }
            regex.append(Pattern.quote(part));
        }
        return text.matches(regex.toString());
    }
}
