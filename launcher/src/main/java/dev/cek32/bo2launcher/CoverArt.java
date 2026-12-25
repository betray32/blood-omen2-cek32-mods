package dev.cek32.bo2launcher;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** The picture beside the options: a cover.jpg/png next to the launcher wins, otherwise the bundled one. */
public final class CoverArt {

    private CoverArt() {}

    public static BufferedImage load(Path launcherDir) {
        for (String name : new String[] {"cover.jpg", "cover.png"}) {
            Path custom = launcherDir.resolve(name);
            if (Files.isRegularFile(custom)) {
                try {
                    BufferedImage image = ImageIO.read(custom.toFile());
                    if (image != null) {
                        return image;
                    }
                } catch (IOException e) {
                    // Not a readable picture: the bundled one is used.
                }
            }
        }
        try (InputStream bundled = CoverArt.class.getResourceAsStream("art.jpg")) {
            return ImageIO.read(bundled);
        } catch (IOException e) {
            throw new IllegalStateException("The launcher's picture is missing", e);
        }
    }
}
