package com.itmecasey.modjs.client;

import com.itmecasey.modjs.script.ModJSContextFactory;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.renderer.PanoramaRenderer;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.RhinoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The main menu described by {@code ClientEvents.titleScreen}. */
public class ScriptedTitleScreen extends Screen implements ScriptedScreens.Context {
    private final java.util.List<java.util.Map.Entry<net.minecraft.client.gui.components.AbstractWidget, TitleScreenConfig.Button>> iconButtons = new java.util.ArrayList<>();

    private static final Logger LOGGER = LoggerFactory.getLogger("modjs");

    private final TitleScreenConfig config;
    private final Screen previous;
    private final java.util.Map<String, net.minecraft.client.gui.components.EditBox> boxes = new java.util.HashMap<>();
    private final java.util.Map<String, String> kept = new java.util.HashMap<>();
    private final PanoramaRenderer panorama = new PanoramaRenderer(TitleScreen.CUBE_MAP);
    private final LogoRenderer logoRenderer = new LogoRenderer(false);
    private ResourceLocation backgroundTexture;
    private final java.util.List<ResourceLocation> rotation = new java.util.ArrayList<>();
    private final long openedAt = System.currentTimeMillis();
    private ResourceLocation logoTexture;
    private SplashRenderer splash;

    public ScriptedTitleScreen(TitleScreenConfig config) {
        this(config, null);
    }

    public ScriptedTitleScreen(TitleScreenConfig config, Screen previous) {
        super(Component.translatable("narrator.screen.title"));
        this.config = config;
        this.previous = previous;
        String bg = config.backgroundKind();
        if (bg.contains(":")) {
            backgroundTexture = ResourceLocation.tryParse(bg);
        }
        for (String texture : config.backgroundRotation()) {
            ResourceLocation id = ResourceLocation.tryParse(texture);
            if (id != null) {
                rotation.add(id);
            }
        }
        String logo = config.logoKind();
        if (logo.contains(":")) {
            logoTexture = ResourceLocation.tryParse(logo);
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return config.closesOnEsc();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(previous);
    }

    @Override
    public void removed() {
        if (config.onCloseCallback() != null) {
            config.onCloseCallback().run();
        }
        super.removed();
    }

    @Override
    public String getValue(String id) {
        net.minecraft.client.gui.components.EditBox box = boxes.get(id);
        return box != null ? box.getValue() : kept.getOrDefault(id, "");
    }

    @Override
    public void setValue(String id, String value) {
        net.minecraft.client.gui.components.EditBox box = boxes.get(id);
        if (box != null) {
            box.setValue(value);
        }
        kept.put(id, value);
    }

    @Override
    public void close() {
        onClose();
    }

    @Override
    public void open(String name) {
        TitleScreenConfig next = ScriptedScreens.get(name);
        if (next != null) {
            minecraft.setScreen(new ScriptedTitleScreen(next, this));
        }
    }

    @Override
    protected void init() {
        if (config.onOpenCallback() != null) {
            config.onOpenCallback().run();
        }
        if (config.splashShown() && splash == null) {
            splash = minecraft.getSplashManager().getSplash();
        }
        boxes.forEach((id, box) -> kept.put(id, box.getValue()));
        boxes.clear();
        for (TitleScreenConfig.Input input : config.inputs()) {
            int[] inputAt = input.place(width, height);
            net.minecraft.client.gui.components.EditBox box = new net.minecraft.client.gui.components.EditBox(font, inputAt[0], inputAt[1], input.width(), input.height(), Component.literal(input.id()));
            box.setMaxLength(input.maxLength());
            box.setHint(Component.literal(input.placeholder()));
            box.setValue(kept.getOrDefault(input.id(), input.initial()));
            addRenderableWidget(box);
            boxes.put(input.id(), box);
        }
        int stackY = height / 4 + 48;
        for (TitleScreenConfig.Button spec : config.buttons()) {
            int w = spec.width();
            int h = spec.height();
            int[] at = spec.place(width, height);
            int x = at[0];
            int y;
            if (at[1] != TitleScreenConfig.Spot.STACK) {
                y = at[1];
            } else {
                y = stackY;
                stackY += h + 4;
            }
            net.minecraft.client.gui.components.AbstractWidget widget;
            String[] sprites = config.buttonSprites();
            if (sprites != null) {
                widget = new SpriteButton(x, y, w, h, Component.literal(spec.label()), () -> run(spec),
                    net.minecraft.resources.ResourceLocation.parse(sprites[0]), net.minecraft.resources.ResourceLocation.parse(sprites[1]), net.minecraft.resources.ResourceLocation.parse(sprites[2]));
            } else {
                widget = Button.builder(Component.literal(spec.label()), button -> run(spec)).bounds(x, y, w, h).build();
            }
            addRenderableWidget(widget);
            if (spec.icon() != null) {
                iconButtons.add(java.util.Map.entry(widget, spec));
            }
        }
    }

    private void run(TitleScreenConfig.Button spec) {
        if (spec.callback() != null) {
            Function fn = spec.callback();
            try {
                ModJSContextFactory.INSTANCE.call(cx -> fn.call(cx, fn.getParentScope(), fn.getParentScope(), new Object[] {this}));
            } catch (RhinoException e) {
                LOGGER.error("Title screen button '{}' failed: {}", spec.label(), e.getMessage());
            }
            return;
        }
        String action = spec.action() == null ? "" : spec.action();
        if (action.startsWith("connect:")) {
            String host = action.substring("connect:".length()).strip();
            ConnectScreen.startConnecting(this, minecraft, ServerAddress.parseString(host),
                new ServerData(spec.label(), host, ServerData.Type.OTHER), false, null);
        } else if (action.equals("close")) {
            onClose();
        } else if (action.startsWith("open:")) {
            open(action.substring("open:".length()).strip());
        } else if (action.startsWith("url:")) {
            Util.getPlatform().openUri(action.substring("url:".length()).strip());
        } else if (!runAction(action)) {
            LOGGER.warn("Unknown title screen action '{}'", action);
        }
    }

    /** Runs a built-in named action; returns false when the name is not one this screen knows (a subclass can add its own). */
    protected boolean runAction(String action) {
            switch (action) {
                case "singleplayer" -> minecraft.setScreen(new SelectWorldScreen(this));
                case "multiplayer" -> minecraft.setScreen(new JoinMultiplayerScreen(this));
                case "options" -> minecraft.setScreen(new OptionsScreen(this, minecraft.options));
                case "languages" -> minecraft.setScreen(new LanguageSelectScreen(this, minecraft.options, minecraft.getLanguageManager()));
                case "mods" -> openModList();
                case "quit" -> minecraft.stop();
                default -> {
                    return false;
                }
            }
        return true;
    }

    /** Fabric has no mod list of its own: the button opens Mod Menu's screen when that mod is installed. */
    private void openModList() {
        try {
            Object screen = Class.forName("com.terraformersmc.modmenu.api.ModMenuApi").getMethod("createModsScreen", Screen.class).invoke(null, this);
            minecraft.setScreen((Screen) screen);
        } catch (ReflectiveOperationException | LinkageError e) {
            LOGGER.warn("The 'mods' title screen action needs Mod Menu on Fabric");
        }
    }

    private static final ResourceLocation DIRT = ResourceLocation.withDefaultNamespace("textures/block/dirt.png");

    /** The dirt block texture tiled over the screen at twice its size and darkened, like the options background of older versions. */
    private void drawDirtBackground(GuiGraphics graphics) {
        graphics.setColor(0.25f, 0.25f, 0.25f, 1.0f);
        for (int x = 0; x < width; x += 32) {
            for (int y = 0; y < height; y += 32) {
                graphics.blit(DIRT, x, y, 0, 0.0f, 0.0f, Math.min(32, width - x), Math.min(32, height - y), 32, 32);
            }
        }
        graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (!rotation.isEmpty()) {
            if (config.backgroundKind().equals("panorama")) {
                panorama.render(graphics, width, height, 1.0f, partialTick);
            } else if (config.backgroundKind().equals("dirt")) {
                drawDirtBackground(graphics);
            } else if (config.backgroundKind().equals("default")) {
                super.renderBackground(graphics, mouseX, mouseY, partialTick);
            } else if (config.backgroundKind().equals("color")) {
                graphics.fill(0, 0, width, height, config.backgroundColor());
            }
            long elapsed = System.currentTimeMillis() - openedAt;
            int interval = config.rotationMs(), fade = config.fadeMs(), n = rotation.size();
            long step = elapsed / interval;
            int now = (int) (step % n), before = (int) ((step + n - 1) % n);
            long into = elapsed % interval;
            if (step > 0 && n > 1 && into < fade) {
                float alpha = (float) into / Math.max(1, fade);
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f - alpha);
                graphics.blit(rotation.get(before), 0, 0, 0, 0.0f, 0.0f, width, height, width, height);
                graphics.setColor(1.0f, 1.0f, 1.0f, alpha);
                graphics.blit(rotation.get(now), 0, 0, 0, 0.0f, 0.0f, width, height, width, height);
                graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
            } else {
                graphics.blit(rotation.get(now), 0, 0, 0, 0.0f, 0.0f, width, height, width, height);
            }
            return;
        }
        switch (config.backgroundKind()) {
            case "panorama" -> panorama.render(graphics, width, height, 1.0f, partialTick);
            case "dirt" -> drawDirtBackground(graphics);
            case "default" -> super.renderBackground(graphics, mouseX, mouseY, partialTick);
            case "color" -> graphics.fill(0, 0, width, height, config.backgroundColor());
            default -> {
                if (backgroundTexture != null) {
                    graphics.blit(backgroundTexture, 0, 0, 0, 0.0f, 0.0f, width, height, width, height);
                } else {
                    graphics.fill(0, 0, width, height, config.backgroundColor());
                }
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        switch (config.logoKind()) {
            case "none" -> {
            }
            case "vanilla" -> logoRenderer.renderLogo(graphics, width, 1.0f);
            default -> {
                if (logoTexture != null) {
                    int w = Math.min(width - 40, 256);
                    int h = w / 4;
                    graphics.blit(logoTexture, width / 2 - w / 2, 30, 0, 0.0f, 0.0f, w, h, w, h);
                }
            }
        }
        if (splash != null) {
            splash.render(graphics, width, font, 0xFFFFFFFF);
        }
        for (TitleScreenConfig.Text text : config.texts()) {
            int[] at = text.place(width, height, font.width(text.text()), font.lineHeight);
            graphics.drawString(font, text.text(), at[0], at[1], text.color());
        }
        if (config.versionShown()) {
            graphics.drawString(font, "Minecraft " + SharedConstants.getCurrentVersion().getName(), 2, height - 10, 0xFFFFFFFF);
        }
        drawOverlays(graphics);
    }

    /** Draws button icons and the retained overlay elements made for screens. */
    private void drawOverlays(GuiGraphics graphics) {
        GuiOverlayCanvas canvas = new GuiOverlayCanvas(graphics);
        for (java.util.Map.Entry<net.minecraft.client.gui.components.AbstractWidget, TitleScreenConfig.Button> entry : iconButtons) {
            net.minecraft.client.gui.components.AbstractWidget widget = entry.getKey();
            TitleScreenConfig.Button spec = entry.getValue();
            int size = spec.iconSize();
            int ix = switch (spec.iconSide()) {
                case "right" -> widget.getX() + widget.getWidth() - 4 - size;
                case "center" -> widget.getX() + (widget.getWidth() - size) / 2;
                default -> widget.getX() + 4;
            };
            int iy = widget.getY() + (widget.getHeight() - size) / 2;
            String icon = spec.icon();
            if (icon.contains("/") || icon.endsWith(".png")) {
                canvas.texture(icon, ix, iy, size, size, 0.0f, 0.0f, 1, 1, 1, 1, 0xFFFFFFFF);
            } else {
                canvas.item(icon.contains(":") ? icon : "minecraft:" + icon, ix, iy, size / 16.0f);
            }
        }
        com.itmecasey.modjs.client.overlay.OverlayRenderer.draw(canvas, "screen");
    }
}
