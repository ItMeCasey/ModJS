package com.itmecasey.modjs.client;

import com.itmecasey.modjs.event.EventGroups;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import java.util.LinkedHashMap;
import java.util.Map;

/** Client-only platform registration and click delivery for script key bindings. */
public final class ScriptedKeys {
    private static final Map<String, KeyMapping> KEYS = new LinkedHashMap<>();
    private ScriptedKeys() {}

    public static void register() {
        var scripts = com.itmecasey.modjs.script.ScriptManager.of(com.itmecasey.modjs.script.ScriptType.CLIENT);
        if (scripts.scope() == null) scripts.reload();
        KeyBindingEventJS.rebuild();
        for (KeyBindingEventJS.Spec spec : KeyBindingEventJS.current()) {
            KeyMapping mapping = new KeyMapping(spec.translationKey(),
                InputConstants.Type.KEYSYM, spec.defaultKey(), KeyBindingEventJS.LEGACY_CATEGORY);
            KEYS.put(spec.id(), mapping);
            KeyBindingHelper.registerKeyBinding(mapping);
        }
    }

    /** Useful to client scripts that need to inspect the user's current binding. */
    public static KeyMapping get(String id) { return KEYS.get(id); }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        KEYS.forEach((id, mapping) -> {
            while (mapping.consumeClick()) {
                if (KeyDispatch.modifiersMatch(KeyBindingEventJS.modifiersOf(id))) EventGroups.CLIENT.post("keyBindingPressed", id, new KeyBindingEventJS.Pressed(id));
            }
        });
    }
}
