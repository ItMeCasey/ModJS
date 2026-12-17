package com.itmecasey.modjs.client;

import com.itmecasey.modjs.library.PackageManifest;
import com.itmecasey.modjs.library.ScriptLibrary;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * In-game browser for ModJS versioned script packages ({@code /modjs library}).
 */
public final class ScriptLibraryScreen extends Screen {
    private static final int ROW_HEIGHT = 24;

    private final Screen previous;
    private EditBox searchBox;
    private Button toggleButton;
    private Button updateButton;
    private Button configButton;
    private Button applyButton;

    private List<ScriptLibrary.Entry> allEntries = List.of();
    private List<ScriptLibrary.Entry> filteredEntries = List.of();
    private String selectedId;
    private int scrollOffset = 0;

    private int listX, listY, listW, listH;
    private int detailX, detailY, detailW, detailH;

    public ScriptLibraryScreen(Screen previous) {
        super(Component.literal("ModJS Script Library"));
        this.previous = previous;
    }

    @Override
    protected void init() {
        allEntries = ScriptLibrary.list();
        int margin = 16;
        int top = 48;
        int bottom = height - 38;
        listW = Math.max(150, Math.min(220, (width - margin * 3) * 42 / 100));
        listX = margin;
        listY = top;
        listH = Math.max(80, bottom - top);

        detailX = listX + listW + 12;
        detailY = top;
        detailW = Math.max(160, width - detailX - margin);
        detailH = listH;

        String prevQuery = searchBox == null ? "" : searchBox.getValue();
        searchBox = new EditBox(font, listX, 22, listW, 18, Component.literal("Search"));
        searchBox.setHint(Component.literal("Filter packages..."));
        searchBox.setValue(prevQuery);
        searchBox.setResponder(q -> {
            scrollOffset = 0;
            applyFilter();
        });
        addRenderableWidget(searchBox);

        int btnY = detailY + detailH - 24;
        int btnW = Math.min(92, (detailW - 12) / 3);

        toggleButton = addRenderableWidget(Button.builder(Component.literal("Enable"), b -> onToggle())
            .bounds(detailX, btnY, btnW, 20).build());
        updateButton = addRenderableWidget(Button.builder(Component.literal("Update"), b -> onUpdate())
            .bounds(detailX + btnW + 6, btnY, btnW, 20).build());
        configButton = addRenderableWidget(Button.builder(Component.literal("Settings"), b -> onConfigure())
            .bounds(detailX + (btnW + 6) * 2, btnY, btnW, 20).build());

        applyButton = addRenderableWidget(Button.builder(Component.literal("Apply & Reload"), b -> onApplyReload())
            .bounds(width / 2 - 126, height - 28, 120, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
            .bounds(width / 2 + 6, height - 28, 120, 20).build());

        applyFilter();
        if (selectedId == null && !filteredEntries.isEmpty()) {
            selectedId = filteredEntries.get(0).id();
        }
        refreshButtons();
    }

    private void applyFilter() {
        String q = searchBox == null ? "" : searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        List<ScriptLibrary.Entry> out = new ArrayList<>();
        for (ScriptLibrary.Entry e : allEntries) {
            if (q.isEmpty()) {
                out.add(e);
                continue;
            }
            PackageManifest m = e.manifest();
            boolean match = m.name().toLowerCase(Locale.ROOT).contains(q)
                || m.id().toLowerCase(Locale.ROOT).contains(q)
                || m.description().toLowerCase(Locale.ROOT).contains(q)
                || m.tags().stream().anyMatch(t -> t.toLowerCase(Locale.ROOT).contains(q));
            if (match) {
                out.add(e);
            }
        }
        filteredEntries = out;
        int maxScroll = Math.max(0, filteredEntries.size() * ROW_HEIGHT - listH);
        if (scrollOffset > maxScroll) {
            scrollOffset = maxScroll;
        }
        refreshButtons();
    }

    private ScriptLibrary.Entry selected() {
        if (selectedId == null) {
            return null;
        }
        for (ScriptLibrary.Entry e : allEntries) {
            if (e.id().equals(selectedId)) {
                return e;
            }
        }
        return null;
    }

    private void reloadEntries() {
        allEntries = ScriptLibrary.list();
        applyFilter();
    }

    private void refreshButtons() {
        ScriptLibrary.Entry entry = selected();
        if (entry == null) {
            toggleButton.active = false;
            updateButton.active = false;
            configButton.active = false;
            return;
        }
        toggleButton.active = true;
        toggleButton.setTooltip(null);
        toggleButton.setMessage(Component.literal(entry.enabled() ? "Disable" : "Enable"));
        updateButton.active = entry.updateAvailable();
        String screenName = entry.manifest().settingsScreen();
        configButton.active = entry.enabled() && screenName != null && ScriptedScreens.get(screenName) != null;
    }

    private void onToggle() {
        ScriptLibrary.Entry entry = selected();
        if (entry == null) {
            return;
        }
        toggleButton.setTooltip(null);
        try {
            if (entry.enabled()) {
                ScriptLibrary.disable(entry.id());
            } else {
                ScriptLibrary.enable(entry.id());
            }
            reloadEntries();
        } catch (IllegalArgumentException e) {
            toggleButton.setTooltip(Tooltip.create(Component.literal(e.getMessage())));
        }
    }

    private void onUpdate() {
        ScriptLibrary.Entry entry = selected();
        if (entry == null || !entry.updateAvailable()) {
            return;
        }
        ScriptLibrary.update(entry.id());
        reloadEntries();
    }

    private void onConfigure() {
        ScriptLibrary.Entry entry = selected();
        if (entry == null || entry.manifest().settingsScreen() == null) {
            return;
        }
        TitleScreenConfig cfg = ScriptedScreens.get(entry.manifest().settingsScreen());
        if (cfg != null && minecraft != null) {
            minecraft.gui.setScreen(new ScriptedTitleScreen(cfg, this));
        }
    }

    private void onApplyReload() {
        if (minecraft == null) {
            return;
        }
        if (minecraft.player != null) {
            minecraft.player.connection.sendCommand("reload");
        }
        minecraft.reloadResourcePacks();
        onClose();
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.gui.setScreen(previous);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && mouseX >= listX && mouseX <= listX + listW && mouseY >= listY && mouseY <= listY + listH) {
            int idx = (int) ((mouseY - listY + scrollOffset) / ROW_HEIGHT);
            if (idx >= 0 && idx < filteredEntries.size()) {
                selectedId = filteredEntries.get(idx).id();
                refreshButtons();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX >= listX && mouseX <= listX + listW && mouseY >= listY && mouseY <= listY + listH) {
            int maxScroll = Math.max(0, filteredEntries.size() * ROW_HEIGHT - listH);
            scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - scrollY * 16));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        super.extractRenderState(graphics);
        graphics.centeredText(font, title, width / 2, 8, 0xFFFFD27A);

        // Left list panel
        graphics.fill(listX - 2, listY - 2, listX + listW + 2, listY + listH + 2, 0x8810141C);
        graphics.enableScissor(listX, listY, listX + listW, listY + listH);
        for (int i = 0; i < filteredEntries.size(); i++) {
            int rowY = listY + i * ROW_HEIGHT - scrollOffset;
            if (rowY + ROW_HEIGHT < listY || rowY > listY + listH) {
                continue;
            }
            ScriptLibrary.Entry e = filteredEntries.get(i);
            boolean isSelected = e.id().equals(selectedId);
            boolean isHovered = mouseX >= listX && mouseX <= listX + listW && mouseY >= Math.max(listY, rowY) && mouseY <= Math.min(listY + listH, rowY + ROW_HEIGHT);
            int bg = isSelected ? 0xCC2C3E55 : isHovered ? 0x88202A38 : 0x44161C24;
            graphics.fill(listX, rowY + 1, listX + listW, rowY + ROW_HEIGHT - 1, bg);

            String badge = e.updateAvailable() ? "UPD" : e.enabled() ? "ON" : "OFF";
            int badgeColor = e.updateAvailable() ? 0xFFFFD27A : e.enabled() ? 0xFF66EE77 : 0xFF888888;
            int badgeW = font.width(badge);
            graphics.text(font, badge, listX + listW - badgeW - 6, rowY + 7, badgeColor);

            String label = font.plainSubstrByWidth(e.manifest().name(), Math.max(40, listW - badgeW - 18));
            graphics.text(font, label, listX + 6, rowY + 3, 0xFFFFFFFF);
            graphics.text(font, "v" + e.manifest().version(), listX + 6, rowY + 13, 0xFF99AABB);
        }
        graphics.disableScissor();

        // Right detail panel
        graphics.fill(detailX - 4, detailY - 2, detailX + detailW + 4, detailY + detailH + 2, 0x8810141C);
        ScriptLibrary.Entry sel = selected();
        if (sel != null) {
            PackageManifest m = sel.manifest();
            int y = detailY + 6;
            graphics.text(font, m.name() + "  v" + m.version(), detailX + 4, y, 0xFFFFD27A);
            y += 12;
            graphics.text(font, "ID: " + m.id() + "  |  Author: " + m.author(), detailX + 4, y, 0xFFAAAAAA);
            y += 12;
            String sides = m.sides().isEmpty() ? "all" : String.join(", ", m.sides());
            String tags = m.tags().isEmpty() ? "" : "  |  Tags: " + String.join(", ", m.tags());
            graphics.text(font, "Sides: " + sides + tags, detailX + 4, y, 0xFF88CCFF);
            y += 16;

            for (FormattedCharSequence line : font.split(Component.literal(m.description()), detailW - 10)) {
                if (y > detailY + detailH - 64) {
                    break;
                }
                graphics.text(font, line, detailX + 4, y, 0xFFEEEEEE);
                y += 11;
            }

            int noticeY = detailY + detailH - 52;
            if (sel.updateAvailable() && sel.bundledManifest() != null) {
                graphics.text(font, "Update available: v" + m.version() + " -> v" + sel.bundledManifest().version(), detailX + 4, noticeY, 0xFFFFD27A);
                noticeY += 11;
            }
            if (m.requiresRestart()) {
                graphics.text(font, "Note: Restart required for keybinds / startup scripts.", detailX + 4, noticeY, 0xFFFFAA55);
            } else {
                graphics.text(font, "Hot-reloadable with Apply & Reload.", detailX + 4, noticeY, 0xFF77DD88);
            }
        }

        if (ScriptLibrary.isRestartNeeded()) {
            graphics.centeredText(font, "Restart game to activate newly enabled keybinds/startup packs.", width / 2, height - 40, 0xFFFFAA55);
        }
    }
}
