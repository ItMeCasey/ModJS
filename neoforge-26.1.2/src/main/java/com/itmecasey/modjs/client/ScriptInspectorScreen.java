package com.itmecasey.modjs.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.itmecasey.modjs.script.ScriptInspector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * In-game Script Inspector screen opened by {@code /modjs ui}.
 * Displays server script counts/errors alongside local client script status.
 */
public final class ScriptInspectorScreen extends Screen {
    private final Screen previous;
    private final List<String> lines = new ArrayList<>();
    private int scroll;

    public ScriptInspectorScreen(Screen previous, String serverLinesJson) {
        super(Component.literal("ModJS Script Inspector"));
        this.previous = previous;
        if (serverLinesJson != null && !serverLinesJson.isBlank()) {
            try {
                JsonElement el = JsonParser.parseString(serverLinesJson);
                if (el.isJsonArray()) {
                    JsonArray arr = el.getAsJsonArray();
                    for (JsonElement item : arr) {
                        if (item.isJsonPrimitive()) {
                            lines.add(item.getAsString());
                        }
                    }
                }
            } catch (RuntimeException ignored) {
                // Fall back to local capture below.
            }
        }
        if (lines.isEmpty()) {
            lines.addAll(ScriptInspector.capture().lines());
        } else {
            ScriptInspector.GroupSummary client = ScriptInspector.capture().groups().stream()
                .filter(g -> g.type() == com.itmecasey.modjs.script.ScriptType.CLIENT)
                .findFirst().orElse(null);
            if (client != null) {
                lines.add("[CLIENT (local)] " + client.loadedCount() + " loaded, " + client.errors().size() + " error(s)");
                for (String err : client.errors()) {
                    lines.add("  ! " + err);
                }
            }
        }
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Reload"), b -> {
            if (minecraft != null && minecraft.player != null) {
                minecraft.player.connection.sendCommand("modjs reload");
            }
            onClose();
        }).bounds(width / 2 - 124, height - 28, 120, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
            .bounds(width / 2 + 4, height - 28, 120, 20).build());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        double d = scrollY;
        int maxScroll = Math.max(0, lines.size() - Math.max(1, (height - 68) / 12));
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(d)));
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xC810141A);
        graphics.fill(16, 26, width - 16, height - 36, 0xE0181D26);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(font, title, width / 2, 10, 0xFFFFD27A);
        int x = 24;
        int y = 34;
        int maxY = height - 44;
        for (int i = scroll; i < lines.size() && y < maxY; i++) {
            String line = lines.get(i);
            int color = 0xFFDCE3EC;
            if (i == 0) {
                color = 0xFFFFD27A;
            } else if (line.trim().startsWith("!")) {
                color = 0xFFFF6B6B;
            } else if (line.contains("0 error(s)")) {
                color = 0xFF7CE38B;
            }
            if (line.length() > 110) {
                line = line.substring(0, 107) + "...";
            }
            graphics.text(font, line, x, y, color);
            y += 12;
        }
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.gui.setScreen(previous);
        }
    }
}
