package dev.cek32.bo2launcher;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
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
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The window. It only collects choices; it does not touch the game. */
public final class LauncherWindow {

    public record Language(String code, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    /** Initial state of a switch; unavailable ones are shown disabled. */
    public record Toggle(boolean available, boolean selected) {}

    /** What the window starts with. */
    public record Setup(List<Resolution> resolutions, Resolution selected, Resolution desktop,
                        ScreenStyle style, Toggle revamped, List<Language> languages,
                        String language, Toggle skipIntros, Map<GameOption, Integer> options) {}

    public record Choice(Resolution resolution, String language, boolean originalSetup,
                         ScreenStyle style, boolean revamped, boolean skipIntros, Map<GameOption, Integer> options) {}

    private final JDialog dialog = new JDialog((JDialog) null, "Blood Omen 2 — CEK32 Launcher", true);
    private final Setup initial;
    private final JComboBox<ScreenStyle> styles;
    private final JComboBox<Resolution> resolutions;
    private final JComboBox<Language> languages;
    private final JComboBox<String> framerate = combo("30 fps", "60 fps", "120 fps");
    private final JComboBox<String> filtering = combo("None", "Bilinear", "Trilinear", "Anisotropic");
    private final JComboBox<String> blocking = combo("Assisted", "Expert");
    private final JCheckBox revamped = toggle("Re-vamped patch (by Classic REbirth)");
    private final JCheckBox vsync = toggle("VSync");
    private final JCheckBox antialias = toggle("Anti-aliasing");
    private final JCheckBox motionBlur = toggle("Motion blur");
    private final JCheckBox invertMouse = toggle("Invert mouse");
    private final JCheckBox skipIntros = toggle("Skip intro logos");
    private final JCheckBox originalSetup = toggle("Open the game's original setup");
    private final JSlider music;
    private final JSlider effects;
    private Choice choice;

    public LauncherWindow(Setup initial, Optional<BufferedImage> cover) {
        this.initial = initial;
        styles = Theme.style(new JComboBox<>(ScreenStyle.values()));
        resolutions = Theme.style(new JComboBox<>(initial.resolutions().toArray(Resolution[]::new)));
        languages = Theme.style(new JComboBox<>(initial.languages().toArray(Language[]::new)));
        resolutions.setSelectedItem(initial.selected());
        revamped.setEnabled(initial.revamped().available());
        revamped.setSelected(initial.revamped().selected());
        revamped.setToolTipText("Borderless window, widescreen and frame limit. Free, non-commercial.");
        offerStyles(initial.style());
        initial.languages().stream().filter(l -> l.code().equals(initial.language()))
                .findFirst().ifPresent(languages::setSelectedItem);
        styles.addActionListener(e -> fitResolution());
        resolutions.addActionListener(e -> fitResolution());
        fitResolution();

        select(framerate, GameOption.FRAMERATE);
        select(filtering, GameOption.FILTER);
        select(blocking, GameOption.BLOCKING);
        check(vsync, GameOption.VSYNC);
        check(antialias, GameOption.ANTIALIAS);
        check(motionBlur, GameOption.MOTION_BLUR);
        check(invertMouse, GameOption.INVERT_MOUSE);
        music = volume(GameOption.MUSIC);
        effects = volume(GameOption.EFFECTS);
        framerate.setEnabled(revamped.isSelected());
        revamped.addActionListener(e -> {
            offerStyles((ScreenStyle) styles.getSelectedItem());
            framerate.setEnabled(revamped.isSelected());
        });
        skipIntros.setEnabled(initial.skipIntros().available());
        skipIntros.setSelected(initial.skipIntros().selected());

        JPanel cards = new JPanel(new GridLayout(1, 2, 16, 0));
        cards.setOpaque(false);
        cards.setBorder(BorderFactory.createEmptyBorder(4, 20, 4, 20));
        cards.add(card("DISPLAY",
                row("Display mode", styles), row("Resolution", resolutions),
                row("Frame limit", framerate), row("Texture filter", filtering),
                revamped, vsync, antialias, motionBlur));
        cards.add(card("GAME",
                row("Text language", languages), row("Blocking", blocking),
                row("Music", music), row("Effects", effects),
                invertMouse, skipIntros));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);
        root.add(banner(cover), BorderLayout.NORTH);
        root.add(cards, BorderLayout.CENTER);
        root.add(footer(), BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setIconImages(AppIcon.images());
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

    private Choice collect() {
        Map<GameOption, Integer> options = new EnumMap<>(GameOption.class);
        if (revamped.isSelected()) {
            options.put(GameOption.FRAMERATE, framerate.getSelectedIndex());
        }
        options.put(GameOption.FILTER, filtering.getSelectedIndex());
        options.put(GameOption.BLOCKING, blocking.getSelectedIndex());
        options.put(GameOption.VSYNC, vsync.isSelected() ? 1 : 0);
        options.put(GameOption.ANTIALIAS, antialias.isSelected() ? 1 : 0);
        options.put(GameOption.MOTION_BLUR, motionBlur.isSelected() ? 1 : 0);
        options.put(GameOption.INVERT_MOUSE, invertMouse.isSelected() ? 1 : 0);
        options.put(GameOption.MUSIC, music.getValue());
        options.put(GameOption.EFFECTS, effects.getValue());
        return new Choice((Resolution) resolutions.getSelectedItem(),
                ((Language) languages.getSelectedItem()).code(), originalSetup.isSelected(),
                (ScreenStyle) styles.getSelectedItem(), revamped.isSelected(), skipIntros.isSelected(), options);
    }

    /** Borderless is only offered while Re-vamped is on. */
    private void offerStyles(ScreenStyle wanted) {
        boolean borderless = revamped.isSelected() && initial.resolutions().contains(initial.desktop());
        ScreenStyle[] offered = Arrays.stream(ScreenStyle.values())
                .filter(style -> style != ScreenStyle.BORDERLESS || borderless)
                .toArray(ScreenStyle[]::new);
        styles.setModel(new DefaultComboBoxModel<>(offered));
        styles.setSelectedItem(!borderless && wanted == ScreenStyle.BORDERLESS ? ScreenStyle.WINDOW : wanted);
        if (resolutions.getSelectedItem() != null) {
            fitResolution();
        }
    }

    private void fitResolution() {
        ScreenStyle style = (ScreenStyle) styles.getSelectedItem();
        Resolution current = (Resolution) resolutions.getSelectedItem();
        Resolution fitted = style.fit(current, initial.desktop(), initial.resolutions());
        if (!fitted.equals(current)) {
            resolutions.setSelectedItem(fitted);
        }
        resolutions.setEnabled(style != ScreenStyle.BORDERLESS);
    }

    private int value(GameOption option) {
        return initial.options().getOrDefault(option, option.fallback());
    }

    private void select(JComboBox<?> combo, GameOption option) {
        combo.setSelectedIndex(Math.max(0, Math.min(value(option), combo.getItemCount() - 1)));
    }

    private void check(JCheckBox box, GameOption option) {
        box.setSelected(value(option) != 0);
    }

    private JSlider volume(GameOption option) {
        int current = Math.max(0, value(option));
        return Theme.style(new JSlider(0, Math.max(9, current), current));
    }

    private static JComboBox<String> combo(String... items) {
        return Theme.style(new JComboBox<>(items));
    }

    private static JCheckBox toggle(String text) {
        return Theme.style(new JCheckBox(text));
    }

    private static JComponent row(String text, JComponent field) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        JLabel label = Theme.text(new JLabel(text), Theme.MUTED);
        label.setLabelFor(field);
        label.setPreferredSize(new Dimension(105, 30));
        field.setPreferredSize(new Dimension(200, 30));
        row.add(label, BorderLayout.WEST);
        row.add(field, BorderLayout.CENTER);
        return row;
    }

    private static JComponent card(String title, JComponent... rows) {
        JPanel card = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Theme.CARD);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 6, 0);
        JLabel heading = Theme.text(new JLabel(title), Theme.TEXT);
        heading.setFont(Theme.BODY.deriveFont(Font.BOLD, 12f));
        heading.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, Theme.ACCENT));
        card.add(heading, c);
        c.insets = new Insets(4, 0, 4, 0);
        for (JComponent row : rows) {
            card.add(row, c);
        }
        c.weighty = 1;
        card.add(Box.createGlue(), c);
        return card;
    }

    private JComponent footer() {
        JButton play = Theme.button("PLAY", true);
        play.setIcon(Theme.triangle(Theme.TEXT, true));
        play.setIconTextGap(12);
        play.addActionListener(e -> {
            choice = collect();
            dialog.dispose();
        });
        JButton cancel = Theme.button("Exit", false);
        cancel.addActionListener(e -> dialog.dispose());
        dialog.getRootPane().setDefaultButton(play);

        Theme.text(originalSetup, Theme.MUTED);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        right.add(cancel);
        right.add(play);

        JPanel footer = new JPanel();
        footer.setLayout(new BoxLayout(footer, BoxLayout.X_AXIS));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(14, 24, 18, 14));
        footer.add(originalSetup);
        footer.add(Box.createHorizontalGlue());
        footer.add(right);
        return footer;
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
                    g.setPaint(new GradientPaint(0, 0, new Color(90, 8, 12), 0, getHeight(), Theme.BACKGROUND));
                    g.fillRect(0, 0, getWidth(), getHeight());
                    g.setColor(Theme.TEXT);
                    g.setFont(new Font(Font.SERIF, Font.BOLD, 42));
                    String title = "BLOOD OMEN 2";
                    g.drawString(title, (getWidth() - g.getFontMetrics().stringWidth(title)) / 2,
                            getHeight() / 2);
                }
                g.setPaint(new GradientPaint(0, getHeight() - 70, new Color(14, 12, 16, 0),
                        0, getHeight(), Theme.BACKGROUND));
                g.fillRect(0, getHeight() - 70, getWidth(), 70);
                g.dispose();
            }
        };
        banner.setPreferredSize(new Dimension(820, 250));
        return banner;
    }
}
