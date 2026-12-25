package com.itmecasey.modjs.client;

/**
 * The in-game Pause menu described by {@code ClientEvents.pauseScreen}. Mirrors {@link ScriptedTitleScreen}: it reuses
 * every bit of that screen's version-specific rendering, input handling and anchor placement, and only adds the
 * pause-menu {@code resume} action. Escape, and the {@code resume}, {@code back} or {@code backToGame} actions, close
 * the screen, which resumes the game (the screen is opened with no previous screen, so closing sets the screen to null).
 */
public final class ScriptedPauseScreen extends ScriptedTitleScreen {
    public ScriptedPauseScreen(TitleScreenConfig config) {
        super(config, null);
    }

    @Override
    protected boolean runAction(String action) {
        String name = action == null ? "" : action.toLowerCase(java.util.Locale.ROOT);
        if (name.equals("resume") || name.equals("back") || name.equals("backtogame")) {
            onClose();
            return true;
        }
        return super.runAction(action);
    }
}
