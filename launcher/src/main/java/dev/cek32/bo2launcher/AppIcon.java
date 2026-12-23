package dev.cek32.bo2launcher;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.stream.IntStream;

/** The launcher's own icon, scaled from {@code icon.png}. {@code launcher/icon.ico} holds the same art. */
public final class AppIcon {

    private static final int[] SIZES = {16, 24, 32, 48, 64, 128, 256};

    private AppIcon() {}

    public static List<Image> images() {
        BufferedImage source = load();
        return IntStream.of(SIZES).<Image>mapToObj(size -> scale(source, size)).toList();
    }

    private static BufferedImage load() {
        try (InputStream in = AppIcon.class.getResourceAsStream("icon.png")) {
            if (in == null) {
                throw new IllegalStateException("icon.png is missing from the launcher.");
            }
            return ImageIO.read(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static BufferedImage scale(BufferedImage source, int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.drawImage(source.getScaledInstance(size, size, Image.SCALE_AREA_AVERAGING), 0, 0, null);
        g.dispose();
        return image;
    }
}
