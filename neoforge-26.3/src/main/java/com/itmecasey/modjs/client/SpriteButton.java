package com.itmecasey.modjs.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * A button drawn from three sprites: idle, hover and pressed (the game's own buttons have no pressed look). A sprite is a nine-slice picture
 * in {@code textures/gui/sprites}, named like {@code mypack:widget/button}. The button is pressed while the mouse is down on it and does its
 * action when the mouse is let go over it; the label moves down a pixel while it is pressed.
 */
public final class SpriteButton extends AbstractWidget {
    private final Runnable onPress;
    private final Identifier idle;
    private final Identifier hover;
    private final Identifier pressed;
    private boolean down;

    public SpriteButton(int x, int y, int width, int height, Component label, Runnable onPress, Identifier idle, Identifier hover, Identifier pressed) {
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
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int state = state();
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, state == 2 ? pressed : state == 1 ? hover : idle, getX(), getY(), getWidth(), getHeight());
        int color = !active ? 0xFF707080 : state == 2 ? 0xFFB4BCCE : state == 1 ? 0xFFFFFFFF : 0xFFE0E6F0;
        int textY = getY() + (getHeight() - 8) / 2 + (state == 2 ? 1 : 0);
        graphics.centeredText(Minecraft.getInstance().font, getMessage(), getX() + getWidth() / 2, textY, color);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        down = true;
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        boolean fire = down && isMouseOver(event.x(), event.y());
        down = false;
        if (fire) {
            // no sound here: the game already played it when the button was pressed
            onPress.run();
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (active && visible && event.isSelection()) {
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
