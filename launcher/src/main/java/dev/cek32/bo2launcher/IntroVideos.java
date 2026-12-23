package dev.cek32.bo2launcher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

/**
 * Skips the logo videos shown when the game starts. {@code DATA/game.erg} lists them as
 * {@code LogoMovie1..3}; renaming those keys (same length) hides them from the game and is
 * fully reversible. Story cutscenes use other keys and are not touched.
 */
public final class IntroVideos {

    private static final Pattern SHOWN = Pattern.compile("(?m)^LogoMovie(?=\\d=)");
    private static final Pattern HIDDEN = Pattern.compile("(?m)^XogoMovie(?=\\d=)");

    private final Path file;

    public IntroVideos(Path gameDir) {
        this.file = gameDir.resolve("DATA").resolve("game.erg");
    }

    public boolean isSupported() throws IOException {
        if (!Files.isRegularFile(file)) {
            return false;
        }
        String content = read();
        return SHOWN.matcher(content).find() || HIDDEN.matcher(content).find();
    }

    public boolean isSkipped() throws IOException {
        return Files.isRegularFile(file) && HIDDEN.matcher(read()).find();
    }

    public void setSkipped(boolean skip) throws IOException {
        String content = read();
        String updated = skip
                ? SHOWN.matcher(content).replaceAll("XogoMovie")
                : HIDDEN.matcher(content).replaceAll("LogoMovie");
        if (!updated.equals(content)) {
            Files.writeString(file, updated, StandardCharsets.ISO_8859_1);
        }
    }

    private String read() throws IOException {
        return Files.readString(file, StandardCharsets.ISO_8859_1);
    }
}
