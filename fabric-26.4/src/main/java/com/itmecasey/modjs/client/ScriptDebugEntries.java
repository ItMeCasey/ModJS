package com.itmecasey.modjs.client;

import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.fabric.Bus;
import com.itmecasey.modjs.fabric.event.ClientPlayerNetworkEvent;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.components.debug.DebugGroup;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/**
 * Brings {@code ClientEvents.leftDebugInfo} and {@code rightDebugInfo} to the F3 screen. This version has one debug entry
 * system and no separate left and right text events, so the lines from both script events show as one entry, left ones first.
 */
public final class ScriptDebugEntries {
    private static final ResourceKey<DebugScreenEntry> ID = ResourceKey.create(ClientRegistries.DEBUG_SCREEN_ENTRY, Identifier.fromNamespaceAndPath("modjs", "script_lines"));

    private static final DebugGroup GROUP =
        DebugGroup.Builder.titled("ModJS").build();

    private ScriptDebugEntries() {
    }

    public static void register() {
        Registry.register(BuiltInClientRegistries.DEBUG_SCREEN_ENTRY, ID, (DebugScreenEntry) (displayer, level, clientChunk, serverChunk) -> {
            for (String name : new String[] {"leftDebugInfo", "rightDebugInfo"}) {
                if (EventGroups.CLIENT.hasHandlers(name)) {
                    DebugInfoEventJS js = new DebugInfoEventJS();
                    EventGroups.CLIENT.post(name, js);
                    js.lines().forEach(line -> displayer.addToGroup(GROUP, line));
                }
            }
        });
        // The player's saved debug screen settings do not know this entry, so it would stay off. A script that adds F3 lines
        // wants them shown: switch the entry on when joining a world, whenever it is off.
        Bus.on(ClientPlayerNetworkEvent.LoggingIn.class, e -> {
            if (EventGroups.CLIENT.hasHandlers("leftDebugInfo") || EventGroups.CLIENT.hasHandlers("rightDebugInfo")) {
                var entries = net.minecraft.client.Minecraft.getInstance().debugEntries;
                if (entries.getStatus(ID) == DebugScreenEntryStatus.NEVER) {
                    entries.setStatus(ID, DebugScreenEntryStatus.IN_OVERLAY);
                }
            }
        });
    }
}
