package com.itmecasey.modjs.registry;

import com.itmecasey.modjs.event.EventJS;

import java.util.ArrayList;
import java.util.List;

/** The event passed to {@code StartupEvents.modifyCreativeTab('minecraft:building_blocks', event => event.add('modjs:ruby'))}. */
public final class ModifyTabEventJS extends EventJS {
    private final String tab;
    private final List<String> added = new ArrayList<>();

    public ModifyTabEventJS(String tab) {
        this.tab = tab;
    }

    public String getTab() {
        return tab;
    }

    /** Adds items by id to the end of the tab. */
    public void add(String... itemIds) {
        for (String id : itemIds) {
            added.add(id.contains(":") ? id : "minecraft:" + id);
        }
    }

    public List<String> added() {
        return added;
    }

    private final List<String> removed = new ArrayList<>();
    private boolean removeAll;

    /** Removes items by id from the tab (ids without a namespace mean {@code minecraft:}). Wins over items added by other mods that load earlier. */
    public void remove(String... itemIds) {
        for (String id : itemIds) {
            removed.add(id.contains(":") ? id : "minecraft:" + id);
        }
    }

    /** Empties the tab of everything added so far (vanilla and other mods); items added with {@code add} in the same handler stay. */
    public void removeAll() {
        removeAll = true;
    }

    public List<String> removed() {
        return removed;
    }

    public boolean isRemoveAll() {
        return removeAll;
    }
}
