package dev.cek32.bo2launcher;

import java.util.List;

/** How the game is shown on screen. */
public enum ScreenStyle {
    BORDERLESS("Borderless fullscreen"),
    WINDOW("Window"),
    FULLSCREEN("Exclusive fullscreen");

    private final String label;

    ScreenStyle(String label) {
        this.label = label;
    }

    public boolean windowed() {
        return this != FULLSCREEN;
    }

    /** The style matching what is currently in the registry. */
    public static ScreenStyle current(boolean windowed, Resolution resolution, Resolution desktop,
                                      boolean borderlessAvailable) {
        if (!windowed) {
            return FULLSCREEN;
        }
        return borderlessAvailable && resolution.equals(desktop) ? BORDERLESS : WINDOW;
    }

    /**
     * Borderless needs the desktop resolution. A window needs a smaller one, because at the
     * desktop resolution Re-vamped turns it into borderless fullscreen.
     *
     * @param choices available resolutions, largest first
     */
    public Resolution fit(Resolution selected, Resolution desktop, List<Resolution> choices) {
        if (this == BORDERLESS) {
            return desktop;
        }
        if (this == FULLSCREEN || smaller(selected, desktop)) {
            return selected;
        }
        return choices.stream().filter(r -> smaller(r, desktop)).findFirst().orElse(selected);
    }

    private static boolean smaller(Resolution r, Resolution desktop) {
        return r.width() < desktop.width() && r.height() < desktop.height();
    }

    @Override
    public String toString() {
        return label;
    }
}
