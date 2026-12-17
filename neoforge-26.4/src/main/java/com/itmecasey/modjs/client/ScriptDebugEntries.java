package com.itmecasey.modjs.client;

import com.itmecasey.modjs.event.EventGroups;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.gui.components.debug.DebugScreenProfile;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.client.event.AppendDebugScreenProfilesEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Brings {@code ClientEvents.leftDebugInfo} and {@code rightDebugInfo} to the F3 screen. This version has one debug entry
 * system and no separate left and right text events, so the lines from both script events show as one entry, left ones first.
 */
public final class ScriptDebugEntries {
    private static final ResourceKey<DebugScreenEntry> ID = ResourceKey.create(ClientRegistries.DEBUG_SCREEN_ENTRY, Identifier.fromNamespaceAndPath("modjs", "script_lines"));

    private static final net.minecraft.client.gui.components.debug.DebugGroup GROUP =
        net.minecraft.client.gui.components.debug.DebugGroup.Builder.titled("ModJS").build();

    private ScriptDebugEntries() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(ScriptDebugEntries::onRegister);
        modBus.addListener(ScriptDebugEntries::onProfiles);
        // The player's saved debug screen settings do not know this entry, so it would stay off. A script that adds F3 lines
        // wants them shown: switch the entry on when joining a world, whenever it is off.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingIn e) -> {
            if (EventGroups.CLIENT.hasHandlers("leftDebugInfo") || EventGroups.CLIENT.hasHandlers("rightDebugInfo")) {
                var entries = net.minecraft.client.Minecraft.getInstance().debugEntries;
                if (entries.getStatus(ID) == DebugScreenEntryStatus.NEVER) {
                    entries.setStatus(ID, DebugScreenEntryStatus.IN_OVERLAY);
                }
            }
        });
    }

    private static void onRegister(RegisterEvent event) {
        event.register(ClientRegistries.DEBUG_SCREEN_ENTRY, ID.identifier(), () -> (displayer, level, clientChunk, serverChunk) -> {
            for (String name : new String[] {"leftDebugInfo", "rightDebugInfo"}) {
                if (EventGroups.CLIENT.hasHandlers(name)) {
                    DebugInfoEventJS js = new DebugInfoEventJS();
                    EventGroups.CLIENT.post(name, js);
                    js.lines().forEach(line -> displayer.addToGroup(GROUP, line));
                }
            }
        });
    }

    private static void onProfiles(AppendDebugScreenProfilesEvent event) {
        event.includeInProfile(ID, DebugScreenProfile.DEFAULT, DebugScreenEntryStatus.IN_OVERLAY);
        event.includeInProfile(ID, DebugScreenProfile.PERFORMANCE, DebugScreenEntryStatus.IN_OVERLAY);
    }
}
