package dev.cek32.bo2launcher;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Optional;

/** The window. It only collects choices; it does not touch the game. */
public final class LauncherWindow {

    public record Language(String code, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    public record Choice(Resolution resolution, String language, boolean originalSetup) {}

    private static final Color BACKGROUND = new Color(18, 16, 20);
    private static final Color TEXT = new Color(225, 220, 215);

    private final JDialog dialog = new JDialog((JDialog) null, "Blood Omen 2 — Launcher CEK32", true);
    private final JComboBox<Resolution> resolutions;
    private final JComboBox<Language> languages;
    private final JCheckBox setup = new JCheckBox("Abrir la configuración original del juego");
    private Choice choice;

    public LauncherWindow(List<Resolution> resolutionChoices, Resolution selected,
                          List<Language> languageChoices, String selectedLanguage,
                          Optional<BufferedImage> cover) {
        resolutions = new JComboBox<>(resolutionChoices.toArray(Resolution[]::new));
        resolutions.setSelectedItem(selected);
        languages = new JComboBox<>(languageChoices.toArray(Language[]::new));
        languageChoices.stream().filter(l -> l.code().equals(selectedLanguage))
                .findFirst().ifPresent(languages::setSelectedItem);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BACKGROUND);
        root.add(banner(cover), BorderLayout.NORTH);
        root.add(form(), BorderLayout.CENTER);
        root.add(buttons(), BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);
        dialog.pack();
        dialog.setLocationRelativeTo(null);
    }

    /** Blocks until the player presses play or closes the window. */
    public Optional<Choice> ask() {
        dialog.setVisible(true);
        return Optional.ofNullable(choice);
    }

    JDialog dialog() {
        return dialog;
    }

    private JComponent form() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(16, 24, 8, 24));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.fill = GridBagConstraints.HORIZONTAL;
        row(form, c, 0, "Resolución", resolutions);
        row(form, c, 1, "Idioma de los textos", languages);
        setup.setOpaque(false);
        setup.setForeground(TEXT);
        c.gridx = 1;
        c.gridy = 2;
        form.add(setup, c);
        return form;
    }

    private static void row(JPanel form, GridBagConstraints c, int y, String text, JComponent field) {
        JLabel label = new JLabel(text);
        label.setForeground(TEXT);
        label.setLabelFor(field);
        c.gridy = y;
        c.gridx = 0;
        c.weightx = 0;
        form.add(label, c);
        c.gridx = 1;
        c.weightx = 1;
        form.add(field, c);
    }

    private JComponent buttons() {
        JButton play = new JButton("▶  JUGAR");
        play.setFont(play.getFont().deriveFont(Font.BOLD, 16f));
        play.addActionListener(e -> {
            choice = new Choice((Resolution) resolutions.getSelectedItem(),
                    ((Language) languages.getSelectedItem()).code(), setup.isSelected());
            dialog.dispose();
        });
        JButton cancel = new JButton("Salir");
        cancel.addActionListener(e -> dialog.dispose());
        dialog.getRootPane().setDefaultButton(play);

        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 14));
        panel.setOpaque(false);
        panel.add(cancel);
        panel.add(play);
        return panel;
    }

    private static JComponent banner(Optional<BufferedImage> cover) {
        JComponent banner = new JComponent() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                if (cover.isPresent()) {
                    BufferedImage image = cover.get();
                    double scale = Math.max((double) getWidth() / image.getWidth(),
                            (double) getHeight() / image.getHeight());
                    int w = (int) Math.ceil(image.getWidth() * scale);
                    int h = (int) Math.ceil(image.getHeight() * scale);
                    g.drawImage(image, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
                } else {
                    g.setPaint(new GradientPaint(0, 0, new Color(90, 8, 12), 0, getHeight(), BACKGROUND));
                    g.fillRect(0, 0, getWidth(), getHeight());
                    g.setColor(TEXT);
                    g.setFont(new Font(Font.SERIF, Font.BOLD, 42));
                    String title = "BLOOD OMEN 2";
                    g.drawString(title, (getWidth() - g.getFontMetrics().stringWidth(title)) / 2,
                            getHeight() / 2);
                }
                g.dispose();
            }
        };
        banner.setPreferredSize(new Dimension(640, 250));
        return banner;
    }
}
