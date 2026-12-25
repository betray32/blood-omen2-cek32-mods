import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Draws the controller buttons in the style of the ones in the game's font, one 28x20 cell each:
 * java Buttons.java scale target.png
 */
class Buttons {

    static final String[] CELLS = {"A", "B", "X", "Y", "LB", "RB", "view", "menu",
            "cross", "circle", "square", "triangle", "L1", "R1", "L2", "R2", "share", "options"};

    public static void main(String[] args) throws Exception {
        int scale = Integer.parseInt(args[0]);
        int fine = 8;
        BufferedImage big = new BufferedImage(28 * CELLS.length * scale * fine, 20 * scale * fine,
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = big.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.scale(scale * fine, scale * fine);
        for (String cell : CELLS) {
            Graphics2D c = (Graphics2D) g.create();
            draw(c, cell);
            c.dispose();
            g.translate(28, 0);
        }
        BufferedImage out = new BufferedImage(28 * CELLS.length * scale, 20 * scale, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < out.getHeight(); y++) {
            for (int x = 0; x < out.getWidth(); x++) {
                out.setRGB(x, y, average(big, x * fine, y * fine, fine));
            }
        }
        ImageIO.write(out, "png", new File(args[1]));
    }

    /** Colours are weighted by their opacity, so edges do not turn dark. */
    static int average(BufferedImage image, int left, int top, int size) {
        long a = 0, r = 0, green = 0, b = 0;
        for (int y = top; y < top + size; y++) {
            for (int x = left; x < left + size; x++) {
                int p = image.getRGB(x, y), alpha = p >>> 24;
                a += alpha;
                r += alpha * (p >> 16 & 255);
                green += alpha * (p >> 8 & 255);
                b += alpha * (p & 255);
            }
        }
        if (a == 0) {
            return 0;
        }
        return (int) (a / (size * size)) << 24 | (int) (r / a) << 16 | (int) (green / a) << 8 | (int) (b / a);
    }

    static void draw(Graphics2D g, String cell) {
        switch (cell) {
            case "A" -> face(g, letter(cell), new Color(0x5FD04A));
            case "B" -> face(g, letter(cell), new Color(0xFF4A3D));
            case "X" -> face(g, letter(cell), new Color(0x4AA8FF));
            case "Y" -> face(g, letter(cell), new Color(0xFFC928));
            case "cross" -> {
                Path2D lines = new Path2D.Double();
                lines.moveTo(5.6, 5.9);
                lines.lineTo(13.4, 13.7);
                lines.moveTo(13.4, 5.9);
                lines.lineTo(5.6, 13.7);
                face(g, stroke(lines), new Color(0x7AD0FF));
            }
            case "circle" -> face(g, stroke(new Ellipse2D.Double(5, 5.3, 9, 9)), new Color(0xFF3B26));
            case "square" -> face(g, stroke(new Rectangle2D.Double(5.4, 5.7, 8.2, 8.2)), new Color(0xFF9FE4));
            case "triangle" -> {
                Path2D shape = new Path2D.Double();
                shape.moveTo(9.5, 4.6);
                shape.lineTo(14.2, 12.8);
                shape.lineTo(4.8, 12.8);
                shape.closePath();
                face(g, stroke(shape), new Color(0x22C04E));
            }
            case "view", "share" -> {
                plate(g);
                if (cell.equals("share")) {
                    label(g, "SHARE", 7);
                } else {
                    g.setStroke(new BasicStroke(1.3f));
                    g.draw(new Rectangle2D.Double(9, 5.6, 7, 5.6));
                    g.setColor(new Color(0x5E5E5C));
                    g.fill(new Rectangle2D.Double(11.6, 8.2, 7.4, 6));
                    g.setColor(Color.WHITE);
                    g.draw(new Rectangle2D.Double(12, 8.6, 7, 5.6));
                }
            }
            case "menu", "options" -> {
                plate(g);
                if (cell.equals("options")) {
                    label(g, "OPT", 9.5f);
                } else {
                    for (int line = 0; line < 3; line++) {
                        g.fill(new Rectangle2D.Double(9, 5.7 + 3.4 * line, 10, 1.5));
                    }
                }
            }
            default -> {
                plate(g);
                label(g, cell, 13);
            }
        }
    }

    static void face(Graphics2D g, Shape mark, Color color) {
        g.setColor(new Color(0x202020));
        g.fill(new Ellipse2D.Double(0.4, 0.7, 18.2, 18.2));
        g.setColor(new Color(0x5A5A58));
        g.setStroke(new BasicStroke(0.7f));
        g.draw(new Ellipse2D.Double(0.9, 1.2, 17.2, 17.2));
        g.setColor(color);
        g.fill(mark);
    }

    /** Leaves white as the colour for what goes on it. */
    static void plate(Graphics2D g) {
        g.setColor(new Color(0x5E5E5C));
        g.fill(new RoundRectangle2D.Double(0.3, 1.6, 27.2, 16.4, 4, 4));
        g.setColor(new Color(0xB4B4B0));
        g.setStroke(new BasicStroke(0.8f));
        g.draw(new RoundRectangle2D.Double(0.7, 2, 26.4, 15.6, 3.4, 3.4));
        g.setColor(Color.WHITE);
    }

    static Shape stroke(Shape shape) {
        return new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(shape);
    }

    static Shape letter(String text) {
        return centred(text, 14.5f, 9.5, 9.8);
    }

    static void label(Graphics2D g, String text, float size) {
        g.fill(centred(text, size, 13.9, 9.8));
    }

    static Shape centred(String text, float size, double x, double y) {
        Font font = new Font("Segoe UI", Font.BOLD, 1).deriveFont(size);
        GlyphVector glyphs = font.createGlyphVector(
                new java.awt.font.FontRenderContext(null, true, true), text);
        Shape outline = glyphs.getOutline();
        Rectangle2D box = outline.getBounds2D();
        return AffineTransform.getTranslateInstance(x - box.getCenterX(), y - box.getCenterY())
                .createTransformedShape(outline);
    }
}
