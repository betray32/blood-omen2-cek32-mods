package dev.cek32.bo2launcher;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** Fills one side of the window with the picture and fades it into the background. */
final class ArtPanel extends JComponent {

    private static final int FADE = 110;
    private static final Color CLEAR = new Color(14, 12, 16, 0);

    private final BufferedImage image;

    ArtPanel(BufferedImage image, int width) {
        this.image = image;
        setPreferredSize(new Dimension(width, 10));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        double scale = Math.max((double) getWidth() / image.getWidth(), (double) getHeight() / image.getHeight());
        int w = (int) Math.ceil(image.getWidth() * scale);
        int h = (int) Math.ceil(image.getHeight() * scale);
        double pixels = w * g.getTransform().getScaleX();
        BufferedImage source = image;
        // Shrinking a lot in one step leaves jagged edges.
        while (source.getWidth() >= pixels * 2) {
            source = half(source);
        }
        g.drawImage(source, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
        g.setPaint(new GradientPaint(getWidth() - FADE, 0, CLEAR, getWidth(), 0, Theme.BACKGROUND));
        g.fillRect(getWidth() - FADE, 0, FADE, getHeight());
        g.dispose();
    }

    static BufferedImage half(BufferedImage image) {
        BufferedImage half = new BufferedImage(image.getWidth() / 2, image.getHeight() / 2, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = half.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, 0, 0, half.getWidth(), half.getHeight(), null);
        g.dispose();
        return half;
    }
}
