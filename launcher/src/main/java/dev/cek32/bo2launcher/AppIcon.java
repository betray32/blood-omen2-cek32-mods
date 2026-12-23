package dev.cek32.bo2launcher;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.stream.IntStream;

/** The launcher's own icon: a drop of blood with a play button. Drawn in code, no game artwork. */
public final class AppIcon {

    private static final int[] SIZES = {16, 24, 32, 48, 64, 128, 256};

    private AppIcon() {}

    public static List<Image> images() {
        return IntStream.of(SIZES).<Image>mapToObj(AppIcon::draw).toList();
    }

    public static BufferedImage draw(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.scale(size / 256.0, size / 256.0);

        g.setColor(new Color(20, 16, 22));
        g.fillRoundRect(0, 0, 256, 256, 56, 56);

        Path2D drop = new Path2D.Double();
        drop.moveTo(128, 20);
        drop.curveTo(150, 68, 214, 112, 214, 156);
        drop.curveTo(214, 204, 176, 238, 128, 238);
        drop.curveTo(80, 238, 42, 204, 42, 156);
        drop.curveTo(42, 112, 106, 68, 128, 20);
        g.setPaint(new GradientPaint(0, 20, new Color(232, 48, 58), 0, 238, new Color(120, 8, 20)));
        g.fill(drop);

        g.setColor(new Color(245, 240, 236));
        g.fillPolygon(new int[] {104, 176, 104}, new int[] {116, 158, 200}, 3);
        g.dispose();
        return image;
    }
}
