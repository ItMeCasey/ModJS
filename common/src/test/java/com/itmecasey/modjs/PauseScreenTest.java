package com.itmecasey.modjs;

import com.itmecasey.modjs.client.PauseScreenConfig;
import com.itmecasey.modjs.client.TitleScreenConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Mirrors {@link TitleScreenTest} for the Pause menu: the pause description is a {@link TitleScreenConfig} built with
 * {@link TitleScreenConfig#forPause()} and held by {@link PauseScreenConfig}, so the same builder, anchors and holder
 * contract that the title screen relies on must hold for the pause screen.
 */
class PauseScreenTest {
    private static org.mozilla.javascript.NativeObject options(Object... pairs) {
        org.mozilla.javascript.NativeObject object = new org.mozilla.javascript.NativeObject();
        for (int i = 0; i < pairs.length; i += 2) {
            object.put((String) pairs[i], object, pairs[i + 1]);
        }
        return object;
    }

    @Test
    void pauseScreenHasTheDimmedScreenDefaults() {
        TitleScreenConfig pause = TitleScreenConfig.forPause();
        // the game dimmed behind it, no logo/splash/version, Escape resumes — the usual pause look
        assertEquals("default", pause.backgroundKind());
        assertEquals("none", pause.logoKind());
        assertFalse(pause.splashShown());
        assertFalse(pause.versionShown());
        assertTrue(pause.closesOnEsc());
    }

    @Test
    void pauseScreenTakesTheSameButtonTextAndInputApiAsTheTitleScreen() {
        TitleScreenConfig pause = TitleScreenConfig.forPause();
        pause.button("Back to Game", "resume");
        pause.button("Options", "options");
        pause.button("Say hi", options("x", 130, "y", 60, "width", 60));
        pause.text("Paused", options("y", 8, "color", 0xFFD700));
        pause.input("note", options("placeholder", "note", "y", 90));
        assertEquals(3, pause.buttons().size());
        assertEquals("resume", pause.buttons().get(0).action());
        assertEquals(60, pause.buttons().get(2).width());
        assertEquals(1, pause.texts().size());
        assertTrue(pause.texts().get(0).centered());
        assertEquals(1, pause.inputs().size());
        assertEquals("note", pause.inputs().get(0).id());
    }

    @Test
    void anchorsWorkOnThePauseScreenToo() {
        TitleScreenConfig pause = TitleScreenConfig.forPause();
        pause.button("Corner", "resume", options("anchor", "bottomright", "x", -8, "y", -8, "width", 50, "height", 20));
        assertEquals(960 - 50 - 8, pause.buttons().get(0).place(960, 540)[0]);
        assertEquals(540 - 20 - 8, pause.buttons().get(0).place(960, 540)[1]);
        assertEquals(1920 - 50 - 8, pause.buttons().get(0).place(1920, 1080)[0]);
    }

    @Test
    void theHolderKeepsThePauseConfigApartFromTheTitleConfigAndClears() {
        TitleScreenConfig pause = TitleScreenConfig.forPause();
        pause.button("Back to Game", "resume");
        PauseScreenConfig.set(pause);
        assertSame(pause, PauseScreenConfig.current());
        // the two holders are independent: setting one does not touch the other
        assertEquals("resume", PauseScreenConfig.current().buttons().get(0).action());
        PauseScreenConfig.set(null);
        assertNull(PauseScreenConfig.current());
    }
}
