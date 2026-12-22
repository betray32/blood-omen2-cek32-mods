package dev.cek32.bo2launcher;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Asks Direct3D 8 which modes the game can actually use. Writing only the width and height
 * can leave an unsupported colour depth or refresh rate behind, which makes the screen flicker.
 */
public final class GameModes {

    private static final int MIN_WIDTH = 800;

    private GameModes() {}

    /** The best mode for each resolution, largest first. */
    public static List<DisplayMode> detect(CommandRunner runner) throws IOException {
        Path script = Files.createTempFile("bo2-modes", ".ps1");
        try {
            try (InputStream in = Objects.requireNonNull(GameModes.class.getResourceAsStream("/d3d8-modes.ps1"))) {
                Files.copy(in, script, StandardCopyOption.REPLACE_EXISTING);
            }
            String windows = Objects.requireNonNullElse(System.getenv("WINDIR"), "C:\\Windows");
            CommandRunner.Result result = runner.run(List.of(
                    windows + "\\SysWOW64\\WindowsPowerShell\\v1.0\\powershell.exe",
                    "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", script.toString()));
            List<DisplayMode> modes = best(result.output());
            if (result.exitCode() != 0 || modes.isEmpty()) {
                throw new IOException("Could not list the display modes:\n" + result.output().strip());
            }
            return modes;
        } finally {
            Files.deleteIfExists(script);
        }
    }

    /** Parses "index width height refreshRate format" lines. Prefers 60 Hz, which old games expect. */
    static List<DisplayMode> best(String output) {
        Comparator<DisplayMode> preference = Comparator
                .comparingInt((DisplayMode m) -> Math.abs(m.refreshRate() - 60))
                .thenComparing(Comparator.comparingInt(DisplayMode::format));
        Map<Resolution, DisplayMode> best = new LinkedHashMap<>();
        output.lines()
                .map(String::strip)
                .filter(line -> line.matches("\\d+( \\d+){4}"))
                .map(line -> line.split(" "))
                .map(f -> new DisplayMode(Integer.parseInt(f[0]), Integer.parseInt(f[1]),
                        Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4])))
                .filter(m -> m.width() >= MIN_WIDTH)
                .forEach(m -> best.merge(m.resolution(), m,
                        (a, b) -> preference.compare(a, b) <= 0 ? a : b));
        return best.values().stream()
                .sorted(Comparator.comparingInt(DisplayMode::width)
                        .thenComparingInt(DisplayMode::height).reversed())
                .toList();
    }
}
