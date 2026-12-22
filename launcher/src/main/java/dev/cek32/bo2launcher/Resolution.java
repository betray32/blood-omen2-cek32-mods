package dev.cek32.bo2launcher;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public record Resolution(int width, int height) {

    public static final Resolution QHD = new Resolution(2560, 1440);

    /** Monitor modes plus the common 16:9 ones, without duplicates, largest first. */
    public static List<Resolution> choices(Collection<Resolution> monitorModes) {
        int maxWidth = monitorModes.stream().mapToInt(Resolution::width).max().orElse(QHD.width);
        int maxHeight = monitorModes.stream().mapToInt(Resolution::height).max().orElse(QHD.height);
        Stream<Resolution> common = Stream.of(
                new Resolution(1280, 720), new Resolution(1600, 900),
                new Resolution(1920, 1080), QHD, new Resolution(3840, 2160));
        return Stream.concat(monitorModes.stream(), common)
                .filter(r -> r.width >= 800 && r.width <= maxWidth && r.height <= maxHeight)
                .distinct()
                .sorted(Comparator.comparingInt(Resolution::width)
                        .thenComparingInt(Resolution::height).reversed())
                .toList();
    }

    @Override
    public String toString() {
        return width + " × " + height;
    }
}
