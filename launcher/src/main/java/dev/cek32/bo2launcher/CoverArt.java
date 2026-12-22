package dev.cek32.bo2launcher;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Finds the game image on the player's machine. No artwork is shipped in the repo:
 * a cover.jpg/png next to the launcher wins, otherwise Steam's own library cache is used.
 */
public final class CoverArt {

    private static final String APP_ID = "242960";

    private CoverArt() {}

    public static Optional<BufferedImage> load(Path launcherDir, Path gameDir) {
        return find(launcherDir, gameDir).flatMap(file -> {
            try {
                return Optional.ofNullable(ImageIO.read(file.toFile()));
            } catch (IOException e) {
                return Optional.empty();
            }
        });
    }

    static Optional<Path> find(Path launcherDir, Path gameDir) {
        for (String name : new String[] {"cover.jpg", "cover.png"}) {
            Path custom = launcherDir.resolve(name);
            if (Files.isRegularFile(custom)) {
                return Optional.of(custom);
            }
        }
        // <Steam>/steamapps/common/<game>
        Path steam = gameDir;
        for (int i = 0; i < 3 && steam != null; i++) {
            steam = steam.getParent();
        }
        if (steam == null) {
            return Optional.empty();
        }
        Path cache = steam.resolve("appcache").resolve("librarycache");
        Path legacy = cache.resolve(APP_ID + "_library_hero.jpg");
        if (Files.isRegularFile(legacy)) {
            return Optional.of(legacy);
        }
        Path appCache = cache.resolve(APP_ID);
        if (!Files.isDirectory(appCache)) {
            return Optional.empty();
        }
        try (Stream<Path> files = Files.walk(appCache, 2)) {
            return files.filter(f -> f.getFileName().toString().equals("library_hero.jpg")).findFirst();
        } catch (IOException e) {
            return Optional.empty();
        }
    }
}
