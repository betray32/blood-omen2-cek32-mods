package dev.cek32.bo2launcher;

public record Resolution(int width, int height) {

    public static final Resolution QHD = new Resolution(2560, 1440);

    @Override
    public String toString() {
        return width + " × " + height;
    }
}
