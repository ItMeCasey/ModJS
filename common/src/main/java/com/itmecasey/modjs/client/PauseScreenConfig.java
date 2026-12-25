package com.itmecasey.modjs.client;

/**
 * What {@code ClientEvents.pauseScreen(event => ...)} describes: a replacement for the in-game Pause menu. The platform
 * module turns it into a screen in place of the vanilla {@code PauseScreen}, the same way {@link TitleScreenConfig} drives
 * the main menu. {@code null} from {@link #current()} means the vanilla pause menu stays.
 *
 * <p>The description itself is a {@link TitleScreenConfig} (the generic screen builder scripts already use), so a script
 * that knows {@code ClientEvents.titleScreen} knows this one: the same {@code button}, {@code text}, {@code input},
 * anchor and {@code background} API. This class is only the holder that keeps the pause description apart from the title
 * description.
 */
public final class PauseScreenConfig {
    private static volatile TitleScreenConfig current;

    private PauseScreenConfig() {
    }

    public static TitleScreenConfig current() {
        return current;
    }

    public static void set(TitleScreenConfig config) {
        current = config;
    }
}
