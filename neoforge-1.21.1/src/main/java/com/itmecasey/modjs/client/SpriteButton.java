package com.itmecasey.modjs.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * A button drawn from three sprites: idle, hover and pressed (the game's own buttons have no pressed look). A sprite is a nine-slice picture
 * in {@code textures/gui/sprites}, named like {@code mypack:widget/button}. The button is pressed while the mouse is down on it and does its
 * action when the mouse is let go over it; the label moves down a pixel while it is pressed.
 */
public final class SpriteButton extends AbstractWidget {
    private final Runnable onPress;
    private final ResourceLocation idle;
    private final ResourceLocation hover;
    private final ResourceLocation pressed;
    private boolean down;

    public SpriteButton(int x, int y, int width, int height, Component label, Runnable onPress, ResourceLocation idle, ResourceLocation hover, ResourceLocation pressed) {
        super(x, y, width, height, label);
        this.onPress = onPress;
        this.idle = idle;
        this.hover = hover;
        this.pressed = pressed;
    }

    /** The state being drawn: 0 idle, 1 hover (or keyboard focus), 2 pressed. */
    public int state() {
        return !active ? 0 : down ? 2 : isHoveredOrFocused() ? 1 : 0;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int state = state();
        graphics.blitSprite(state == 2 ? pressed : state == 1 ? hover : idle, getX(), getY(), getWidth(), getHeight());
        int color = !active ? 0xFF707080 : state == 2 ? 0xFFB4BCCE : state == 1 ? 0xFFFFFFFF : 0xFFE0E6F0;
        int textY = getY() + (getHeight() - 8) / 2 + (state == 2 ? 1 : 0);
        graphics.drawCenteredString(Minecraft.getInstance().font, getMessage(), getX() + getWidth() / 2, textY, color);
    }

    @Override
    public void onClick(double mouseX, double mouseY, int button) {
        down = true;
    }

    @Override
    public void onRelease(double mouseX, double mouseY) {
        boolean fire = down && isMouseOver(mouseX, mouseY);
        down = false;
        if (fire) {
            // no sound here: the game already played it when the button was pressed
            onPress.run();
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (active && visible && CommonInputs.selected(keyCode)) {
            playDownSound(Minecraft.getInstance().getSoundManager());
            onPress.run();
            return true;
        }
        return false;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
