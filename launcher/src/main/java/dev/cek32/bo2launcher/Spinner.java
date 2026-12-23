package dev.cek32.bo2launcher;

import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;

/** Covers the window for a moment while a language change is applied. */
final class Spinner extends JComponent {

    private static final int MILLIS = 700;

    private final Timer animation = new Timer(16, e -> repaint());
    private Timer end;

    Spinner() {
        // Swallows clicks while it is visible.
        addMouseListener(new MouseAdapter() {});
    }

    /** @param change run once the spinner is on screen */
    static void during(JDialog dialog, Runnable change) {
        if (!dialog.isShowing()) {
            change.run();
            return;
        }
        Spinner spinner = dialog.getGlassPane() instanceof Spinner current ? current : new Spinner();
        dialog.setGlassPane(spinner);
        spinner.setVisible(true);
        spinner.animation.start();
        if (spinner.end != null) {
            spinner.end.stop();
        }
        Timer apply = new Timer(120, e -> change.run());
        apply.setRepeats(false);
        apply.start();
        spinner.end = new Timer(MILLIS, e -> {
            spinner.animation.stop();
            dialog.getGlassPane().setVisible(false);
        });
        spinner.end.setRepeats(false);
        spinner.end.start();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(14, 12, 16, 205));
        g.fillRect(0, 0, getWidth(), getHeight());
        int size = 58;
        int x = (getWidth() - size) / 2;
        int y = (getHeight() - size) / 2;
        g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.FIELD);
        g.drawOval(x, y, size, size);
        g.setColor(Theme.ACCENT_HOVER);
        g.drawArc(x, y, size, size, -(int) (System.currentTimeMillis() / 3 % 360), 100);
        g.setFont(Theme.BODY.deriveFont(14f));
        g.setColor(Theme.TEXT);
        String text = Strings.get("spinner");
        g.drawString(text, (getWidth() - g.getFontMetrics().stringWidth(text)) / 2, y + size + 30);
        g.dispose();
    }
}
