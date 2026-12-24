package dev.cek32.bo2launcher;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;

/**
 * An approximation of a caption over the lower part of the game's screen. The panel stands for the
 * whole width of the screen, so the letters keep their proportion to it.
 */
final class CaptionPreview extends JComponent {

    /** Width of one letter at the game's own size, as a part of the screen's width (measured in game). */
    private static final double LETTER = 0.0137;

    private int percent = CaptionSize.DEFAULT;
    private String language = TextLanguage.ENGLISH;

    CaptionPreview() {
        setPreferredSize(new Dimension(10, 92));
        setToolTipText(Strings.get("preview.caption"));
    }

    void show(int percent, String language, boolean enabled) {
        this.percent = percent;
        this.language = language;
        setEnabled(enabled);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int width = getWidth();
        int height = getHeight();
        g.setPaint(new GradientPaint(0, 0, new Color(58, 52, 46), 0, height, new Color(24, 21, 20)));
        g.fillRect(0, 0, width, height);
        // The black bar of the cutscenes, below the captions.
        g.setColor(Color.BLACK);
        g.fillRect(0, height - 16, width, 16);

        g.setFont(Theme.BODY.deriveFont(11f));
        g.setColor(Theme.MUTED);
        g.drawString(Strings.get("preview.caption"), 8, 14);

        List<String> lines = TextLanguage.SPANISH.equals(language)
                ? List.of("SI HUBIERAS VIVIDO, UMAH, HABRÍAS APRENDIDO", "LA DIFERENCIA.   KAIN")
                : List.of("IF YOU HAD LIVED, UMAH, YOU WOULD HAVE", "LEARNED THE DIFFERENCE.   KAIN");
        Font serif = new Font(Font.SERIF, Font.BOLD, 100);
        String longest = lines.get(0);
        double target = longest.length() * LETTER * width * percent / 100;
        g.setFont(serif.deriveFont((float) (100 * target / g.getFontMetrics(serif).stringWidth(longest))));
        FontMetrics metrics = g.getFontMetrics();
        int y = height - 22 - (lines.size() - 1) * metrics.getAscent() - 2;
        for (String line : lines) {
            int x = (width - metrics.stringWidth(line)) / 2;
            g.setColor(Color.BLACK);
            g.drawString(line, x + 1, y + 1);
            g.setColor(isEnabled() ? new Color(232, 230, 222) : new Color(120, 116, 110));
            g.drawString(line, x, y);
            y += metrics.getAscent() + 2;
        }
        g.dispose();
    }
}
