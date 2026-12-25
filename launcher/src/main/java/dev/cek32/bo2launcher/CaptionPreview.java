package dev.cek32.bo2launcher;

import javax.swing.JComponent;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A caption as the game draws it: its own letters, the speaker on the left beside the last line. The
 * panel stands for the whole width of the screen, so the letters keep their proportion to it.
 */
final class CaptionPreview extends JComponent {

    /** Parts of the screen's width, measured in game on a 16:9 picture. */
    private static final double FONT_PIXEL = 0.001003;
    private static final double GAP = 0.028;
    private static final double MARGIN = 0.039;

    private final Optional<GameFont> font;
    private int percent = CaptionSize.DEFAULT;
    private String language = TextLanguage.ENGLISH;

    CaptionPreview(Optional<GameFont> font) {
        this.font = font;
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
        // Drawn four times larger and then shrunk, which keeps such small letters smooth.
        BufferedImage large = new BufferedImage(getWidth() * 4, getHeight() * 4, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = large.createGraphics();
        g.scale(4, 4);
        drawCaption(g);
        g.dispose();
        Graphics2D screen = (Graphics2D) graphics.create();
        double pixels = getWidth() * screen.getTransform().getScaleX();
        while (large.getWidth() >= pixels * 2) {
            large = ArtPanel.half(large);
        }
        screen.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        screen.drawImage(large, 0, 0, getWidth(), getHeight(), null);
        screen.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        screen.setFont(Theme.BODY.deriveFont(11f));
        screen.setColor(Theme.MUTED);
        screen.drawString(Strings.get("preview.caption"), 8, 14);
        screen.dispose();
    }

    private void drawCaption(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setPaint(new GradientPaint(0, 0, new Color(58, 52, 46), 0, getHeight(), new Color(24, 21, 20)));
        g.fillRect(0, 0, getWidth(), getHeight());
        // From here on, in pixels of the font.
        double scale = FONT_PIXEL * getWidth() * percent / 100;
        double screen = getWidth() / scale;
        String speaker = "kain:";
        double column = width(g, speaker) + GAP * screen;
        List<String> lines = wrap(g, TextLanguage.SPANISH.equals(language)
                ? "si hubieras vivido, umah, habrías aprendido la diferencia. debiste confiar en mí."
                : "if you had lived, umah, you would have learned the difference. you should have trusted me.",
                screen * (1 - 2 * MARGIN) - column);
        double block = column + lines.stream().mapToDouble(line -> width(g, line)).max().orElse(0);
        double x = (screen - block) / 2;
        double y = (getHeight() / scale - lines.size() * GameFont.LINE) / 2;
        g.scale(scale, scale);
        if (!isEnabled()) {
            g.setComposite(AlphaComposite.SrcOver.derive(0.4f));
        }
        for (String line : lines) {
            draw(g, line, x + column, y);
            y += GameFont.LINE;
        }
        draw(g, speaker, x, y - GameFont.LINE);
    }

    private List<String> wrap(Graphics2D g, String text, double limit) {
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String word : text.split(" ")) {
            String longer = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && width(g, longer) > limit) {
                lines.add(line);
                longer = word;
            }
            line = longer;
        }
        lines.add(line);
        return lines;
    }

    private static final Font SPARE = new Font(Font.SERIF, Font.BOLD, 15);

    private double width(Graphics2D g, String text) {
        return font.map(own -> own.width(text))
                .orElseGet(() -> (double) g.getFontMetrics(SPARE).stringWidth(text.toUpperCase()));
    }

    private void draw(Graphics2D g, String text, double x, double y) {
        if (font.isPresent()) {
            font.get().draw(g, text, x, y);
        } else {
            g.setFont(SPARE);
            g.setColor(new Color(232, 230, 222));
            g.drawString(text.toUpperCase(), (float) x, (float) y + 13);
        }
    }
}
