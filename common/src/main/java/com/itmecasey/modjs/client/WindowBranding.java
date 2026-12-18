package com.itmecasey.modjs.client;

/**
 * Holds script-configured window title and icon ({@code Client.setWindowTitle}, {@code Client.setWindowIcon}) and applies them
 * on the physical client once installed. Calls in {@code startup_scripts} are stored here and applied as soon as the game
 * creates its window and loads resource packs.
 */
public final class WindowBranding {
    public interface Handler {
        void applyTitle(String title);

        void applyIcon(String icon);
    }

    private static volatile String title;
    private static volatile String icon;
    private static volatile boolean iconApplied;
    private static volatile Handler handler;

    private WindowBranding() {
    }

    public static void install(Handler next) {
        handler = next;
        if (next != null) {
            if (title != null) {
                next.applyTitle(title);
            }
            if (icon != null) {
                next.applyIcon(icon);
            }
        }
    }

    public static void setTitle(String next) {
        title = next == null || next.isBlank() ? null : next;
        Handler h = handler;
        if (h != null) {
            h.applyTitle(title);
        }
    }

    public static void setIcon(String next) {
        icon = next == null || next.isBlank() ? null : next;
        iconApplied = false;
        Handler h = handler;
        if (h != null) {
            h.applyIcon(icon);
        }
    }

    public static void reapplyIcon() {
        Handler h = handler;
        if (h != null && icon != null) {
            h.applyIcon(icon);
        }
    }

    public static boolean needsIconApply() {
        return icon != null && !iconApplied;
    }

    public static void markIconApplied() {
        iconApplied = true;
    }

    public static String title() {
        return title;
    }

    public static String icon() {
        return icon;
    }
}
