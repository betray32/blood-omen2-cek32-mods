package dev.cek32.bo2launcher;

/** One Direct3D 8 display mode: what the game stores in the registry. */
public record DisplayMode(int index, int width, int height, int refreshRate, int format) {

    public Resolution resolution() {
        return new Resolution(width, height);
    }
}
