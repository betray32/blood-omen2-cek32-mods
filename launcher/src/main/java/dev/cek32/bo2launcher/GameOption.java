package dev.cek32.bo2launcher;

/**
 * A setting the game (or Re-vamped, for the frame rate) keeps as a DWORD in its registry key.
 * The meaning of the numbers is taken from the order of the game's own menu entries.
 */
public enum GameOption {
    FRAMERATE("Framerate", 1),          // 0 = 30, 1 = 60, 2 = 120 fps (Re-vamped)
    VSYNC("VSync", 1),
    ANTIALIAS("Antialias", 1),
    FILTER("Filter", 2),                // none, bilinear, trilinear, anisotropic
    MOTION_BLUR("MotionBlur", 0),
    MUSIC("MusicVolume", 9),
    EFFECTS("SfxVolume", 9),
    BLOCKING("BlockingMode", 0),        // assisted, expert
    INVERT_MOUSE("InvertMouse", 0);

    private final String valueName;
    private final int fallback;

    GameOption(String valueName, int fallback) {
        this.valueName = valueName;
        this.fallback = fallback;
    }

    public String valueName() {
        return valueName;
    }

    public int fallback() {
        return fallback;
    }
}
