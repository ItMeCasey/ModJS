package com.itmecasey.modjs.recipe;

/**
 * Shared layout constants and formatting helpers for custom machine recipe categories across
 * JEI, REI, EMI, and BEI adapters so every viewer stays aligned on slot positions and labels.
 */
public final class MachineViewerLayout {
    public static final int WIDTH = 152;
    public static final int HEIGHT = 54;
    public static final int MAX_SLOTS_PER_SIDE = 6;
    public static final int COLUMNS = 3;
    public static final int SLOT_STEP = 18;
    public static final int INPUT_X = 4;
    public static final int INPUT_Y = 6;
    public static final int OUTPUT_X = 94;
    public static final int OUTPUT_Y = 6;

    private MachineViewerLayout() {
    }

    public static int inputSlotX(int index) {
        return INPUT_X + (index % COLUMNS) * SLOT_STEP;
    }

    public static int inputSlotY(int index) {
        return INPUT_Y + (index / COLUMNS) * SLOT_STEP;
    }

    public static int outputSlotX(int index) {
        return OUTPUT_X + (index % COLUMNS) * SLOT_STEP;
    }

    public static int outputSlotY(int index) {
        return OUTPUT_Y + (index / COLUMNS) * SLOT_STEP;
    }

    public static int chancePercent(double chance) {
        return (int) Math.round(Math.max(0.0, Math.min(1.0, chance)) * 100.0);
    }

    public static String timeLabel(int ticks) {
        if (ticks <= 0) {
            return "";
        }
        return ticks + "t";
    }
}
