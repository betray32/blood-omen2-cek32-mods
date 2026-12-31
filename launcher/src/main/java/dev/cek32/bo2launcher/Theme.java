package dev.cek32.bo2launcher;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JToggleButton;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicSliderUI;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/** Dark styling with a crimson accent for the standard Swing controls. */
final class Theme {

    static final Color BACKGROUND = new Color(14, 12, 16);
    static final Color CARD = new Color(27, 24, 32);
    static final Color FIELD = new Color(42, 38, 50);
    static final Color TEXT = new Color(235, 230, 226);
    static final Color MUTED = new Color(160, 152, 160);
    static final Color ACCENT = new Color(176, 24, 36);
    static final Color ACCENT_HOVER = new Color(208, 36, 48);
    static final Color EDGE = new Color(58, 52, 68);
    static final Color LINK = new Color(232, 110, 118);
    static final Font BODY = new Font("Segoe UI", Font.PLAIN, 13);

    private Theme() {}

    static <T> JComboBox<T> style(JComboBox<T> combo) {
        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton arrow = new JButton(triangle(MUTED, false));
                arrow.setBackground(FIELD);
                arrow.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                arrow.setContentAreaFilled(false);
                arrow.setFocusPainted(false);
                return arrow;
            }

            @Override
            public void paintCurrentValue(Graphics g, Rectangle bounds, boolean focus) {
                // The default implementation brings back the light system colours.
                Component value = comboBox.getRenderer()
                        .getListCellRendererComponent(listBox, comboBox.getSelectedItem(), -1, false, false);
                value.setFont(BODY);
                currentValuePane.paintComponent(g, value, comboBox,
                        bounds.x, bounds.y, bounds.width, bounds.height, true);
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean focus) {
                g.setColor(FIELD);
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }
        });
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                setBackground(index >= 0 && selected ? ACCENT : FIELD);
                setForeground(combo.isEnabled() ? TEXT : MUTED);
                setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                return this;
            }
        });
        combo.setFont(BODY);
        combo.setBackground(FIELD);
        combo.setOpaque(true);
        combo.setBorder(BorderFactory.createLineBorder(FIELD.brighter()));
        return combo;
    }

    /** Turns a checkbox into an on/off switch. It stays a checkbox for keyboard and screen readers. */
    static JCheckBox style(JCheckBox box) {
        box.setFont(BODY);
        box.setForeground(TEXT);
        box.setOpaque(false);
        box.setFocusPainted(false);
        box.setIconTextGap(10);
        box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        box.setIcon(new Icon() {
            @Override
            public int getIconWidth() {
                return 38;
            }

            @Override
            public int getIconHeight() {
                return 20;
            }

            @Override
            public void paintIcon(Component c, Graphics graphics, int x, int y) {
                Graphics2D g = smooth(graphics);
                g.setColor(!box.isEnabled() ? FIELD : box.isSelected() ? ACCENT : FIELD.brighter());
                g.fillRoundRect(x, y, 38, 20, 20, 20);
                g.setColor(box.isEnabled() ? TEXT : MUTED);
                g.fillOval(x + (box.isSelected() ? 20 : 2), y + 2, 16, 16);
                if (box.isFocusOwner()) {
                    g.setColor(TEXT);
                    g.drawRoundRect(x, y, 37, 19, 20, 20);
                }
                g.dispose();
            }
        });
        return box;
    }

    static JSlider style(JSlider slider) {
        slider.setOpaque(false);
        slider.setUI(new BasicSliderUI(slider) {
            @Override
            public void paintTrack(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                int y = trackRect.y + trackRect.height / 2 - 3;
                g.setColor(FIELD.brighter());
                g.fillRoundRect(trackRect.x, y, trackRect.width, 6, 6, 6);
                g.setColor(ACCENT);
                g.fillRoundRect(trackRect.x, y, thumbRect.x + thumbRect.width / 2 - trackRect.x, 6, 6, 6);
                g.dispose();
            }

            @Override
            public void paintThumb(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                g.setColor(TEXT);
                g.fillOval(thumbRect.x, thumbRect.y + thumbRect.height / 2 - 7, 14, 14);
                g.dispose();
            }

            @Override
            protected java.awt.Dimension getThumbSize() {
                return new java.awt.Dimension(14, 20);
            }

            @Override
            public void paintFocus(Graphics g) {
                g.setColor(MUTED);
                g.drawRoundRect(focusRect.x, focusRect.y, focusRect.width - 1, focusRect.height - 1, 8, 8);
            }
        });
        return slider;
    }

    static void styleToolTips() {
        UIManager.put("ToolTip.background", FIELD);
        UIManager.put("ToolTip.foreground", TEXT);
        UIManager.put("ToolTip.font", BODY);
        UIManager.put("ToolTip.border", BorderFactory.createLineBorder(ACCENT));
        // Long enough to read a whole description.
        ToolTipManager.sharedInstance().setDismissDelay(30_000);
    }

    static JScrollPane scroll(JComponent content, Dimension size) {
        JScrollPane pane = new JScrollPane(content, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pane.setOpaque(false);
        pane.getViewport().setOpaque(false);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.setPreferredSize(size);
        JScrollBar bar = pane.getVerticalScrollBar();
        bar.setUnitIncrement(20);
        bar.setOpaque(false);
        bar.setPreferredSize(new Dimension(8, 0));
        bar.setUI(new BasicScrollBarUI() {
            @Override
            protected void paintTrack(Graphics g, JComponent c, Rectangle bounds) {
                // only the thumb is drawn
            }

            @Override
            protected void paintThumb(Graphics graphics, JComponent c, Rectangle bounds) {
                Graphics2D g = smooth(graphics);
                g.setColor(MUTED);
                g.fillRoundRect(bounds.x + 1, bounds.y, bounds.width - 2, bounds.height, 6, 6);
                g.dispose();
            }

            @Override
            protected JButton createDecreaseButton(int orientation) {
                return noButton();
            }

            @Override
            protected JButton createIncreaseButton(int orientation) {
                return noButton();
            }

            private JButton noButton() {
                JButton none = new JButton();
                none.setPreferredSize(new Dimension(0, 0));
                return none;
            }
        });
        return pane;
    }

    static JButton playButton(String text) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                boolean hover = getModel().isRollover();
                g.setPaint(new GradientPaint(0, 0, hover ? new Color(232, 50, 62) : ACCENT_HOVER,
                        0, getHeight(), hover ? ACCENT_HOVER : new Color(138, 14, 26)));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                if (isFocusOwner()) {
                    g.setColor(TEXT);
                    g.drawRoundRect(3, 3, getWidth() - 7, getHeight() - 7, 10, 10);
                }
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setFont(BODY.deriveFont(Font.BOLD, 18f));
        button.setForeground(TEXT);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 48, 10, 48));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /** A small triangle pointing right (play) or down (drop-down). Fonts may lack those symbols. */
    static Icon triangle(Color color, boolean right) {
        int size = right ? 14 : 8;
        return new Icon() {
            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }

            @Override
            public void paintIcon(Component c, Graphics graphics, int x, int y) {
                Graphics2D g = smooth(graphics);
                g.setColor(color);
                g.fillPolygon(right ? new int[] {x, x + size, x} : new int[] {x, x + size, x + size / 2},
                        right ? new int[] {y, y + size / 2, y + size} : new int[] {y + 2, y + 2, y + size - 1}, 3);
                g.dispose();
            }
        };
    }

    /** A card: soft vertical gradient with a thin edge. */
    static void paintCard(Graphics graphics, int width, int height) {
        Graphics2D g = smooth(graphics);
        g.setPaint(new GradientPaint(0, 0, new Color(34, 29, 40), 0, height, new Color(23, 20, 28)));
        g.fillRoundRect(0, 0, width - 1, height - 1, 18, 18);
        g.setColor(EDGE);
        g.drawRoundRect(0, 0, width - 1, height - 1, 18, 18);
        g.dispose();
    }

    /** The tile behind a mod; a switched-on one gets a crimson wash and edge. */
    static void paintTile(Graphics graphics, int width, int height, boolean on) {
        Graphics2D g = smooth(graphics);
        g.setColor(on ? new Color(176, 24, 36, 34) : new Color(255, 255, 255, 8));
        g.fillRoundRect(0, 0, width - 1, height - 1, 12, 12);
        g.setColor(on ? new Color(176, 24, 36, 150) : EDGE);
        g.drawRoundRect(0, 0, width - 1, height - 1, 12, 12);
        g.dispose();
    }

    /** One option of the language switcher. */
    static JToggleButton chip(String text) {
        JToggleButton chip = new JToggleButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                g.setColor(isSelected() ? ACCENT : getModel().isRollover() ? FIELD.brighter()
                        : new Color(14, 12, 16, 200));
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g.setColor(isFocusOwner() ? TEXT : EDGE);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        chip.setFont(BODY.deriveFont(Font.BOLD, 12f));
        chip.setForeground(TEXT);
        chip.setContentAreaFilled(false);
        chip.setFocusPainted(false);
        chip.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
        chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return chip;
    }

    /** A button for what is not the main action of the window. */
    static JButton button(String text) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                g.setColor(isEnabled() && getModel().isRollover() ? FIELD.brighter() : FIELD);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g.setColor(isFocusOwner() ? TEXT : FIELD.brighter());
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setFont(BODY.deriveFont(Font.BOLD, 12f));
        button.setForeground(TEXT);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /** One page of the window; the open one is underlined. */
    static JToggleButton tab(String text) {
        JToggleButton tab = new JToggleButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                setForeground(isSelected() || getModel().isRollover() ? TEXT : MUTED);
                super.paintComponent(graphics);
                Graphics2D g = smooth(graphics);
                if (isSelected()) {
                    g.setColor(ACCENT_HOVER);
                    g.fillRect(0, getHeight() - 3, getWidth(), 3);
                }
                if (isFocusOwner()) {
                    g.setColor(MUTED);
                    g.drawRoundRect(4, 4, getWidth() - 9, getHeight() - 12, 8, 8);
                }
                g.dispose();
            }
        };
        tab.setFont(BODY.deriveFont(Font.BOLD, 13f));
        tab.setContentAreaFilled(false);
        tab.setFocusPainted(false);
        tab.setBorder(BorderFactory.createEmptyBorder(9, 22, 12, 22));
        tab.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return tab;
    }

    /** The small cross that closes a popup. */
    static JButton closeButton(String name) {
        JButton close = new JButton() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                if (getModel().isRollover() || isFocusOwner()) {
                    g.setColor(FIELD);
                    g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                }
                g.setColor(getModel().isRollover() ? TEXT : MUTED);
                g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int x = getWidth() / 2;
                int y = getHeight() / 2;
                g.drawLine(x - 5, y - 5, x + 5, y + 5);
                g.drawLine(x - 5, y + 5, x + 5, y - 5);
                g.dispose();
            }
        };
        close.setPreferredSize(new Dimension(32, 32));
        close.setContentAreaFilled(false);
        close.setBorder(BorderFactory.createEmptyBorder());
        close.setToolTipText(name);
        close.getAccessibleContext().setAccessibleName(name);
        close.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return close;
    }

    /** A text button that looks like a link. */
    static JButton link(String text) {
        JButton link = new JButton(text);
        link.setFont(BODY.deriveFont(Font.BOLD, 12f));
        link.setForeground(LINK);
        link.setContentAreaFilled(false);
        link.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return link;
    }

    static <C extends JComponent> C text(C component, Color color) {
        component.setFont(BODY);
        component.setForeground(color);
        return component;
    }

    private static Graphics2D smooth(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return g;
    }
}
