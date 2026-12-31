package dev.cek32.bo2launcher;

import javax.swing.BorderFactory;
import java.awt.FlowLayout;
import javax.swing.JToggleButton;
import javax.swing.ButtonGroup;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** The window. It only collects choices; it does not touch the game. */
public final class LauncherWindow {

    /** A language offered for the game's texts or subtitles. */
    public record Language(String kind, String code) {
        @Override
        public String toString() {
            return Strings.get(kind + "." + code);
        }
    }

    /** Initial state of a switch; unavailable ones are shown disabled. */
    public record Toggle(boolean available, boolean selected) {}

    /** Copies the saves into a folder and tells where they ended up. */
    public interface SaveExport {
        Path to(Path folder) throws IOException;
    }

    /** What the window starts with; there is no export without saves, nor prompts in an unknown game. */
    public record Setup(List<Resolution> resolutions, Resolution selected, Resolution desktop,
                        ScreenStyle style, List<String> languages, String language, String subtitles,
                        int captionSize, Map<GameMod, Toggle> mods, Map<GameOption, Integer> options,
                        boolean originalSetup, String gameFolder, boolean backupSaves,
                        List<String> saveCopies, Toggle textures, Toggle letters,
                        Optional<ButtonPrompts.Style> prompts,
                        Optional<SaveExport> export) {}

    /** What the player asked for when the window closed. */
    public enum Action { PLAY, CHANGE_FOLDER, RESTORE_GAME, RESTORE_SAVES }

    public record Choice(Resolution resolution, String language, String subtitles, int captionSize,
                         boolean originalSetup, ScreenStyle style, Set<GameMod> mods, Map<GameOption, Integer> options,
                         boolean backupSaves, Set<Textures.Part> sharper, ButtonPrompts.Style prompts, Action action, int saveCopy) {}

    private final JDialog dialog = new JDialog((JDialog) null, "Blood Omen 2 — CEK32 Launcher", true);
    private final BufferedImage cover;
    private final Map<GameMod, JCheckBox> mods = new EnumMap<>(GameMod.class);
    private Setup initial;
    private JComboBox<ScreenStyle> styles;
    private JComboBox<Resolution> resolutions;
    private JComboBox<Language> languages;
    private JComboBox<Language> subtitles;
    private JComboBox<String> captionSize;
    private JComboBox<String> framerate;
    private JComboBox<String> filtering;
    private JComboBox<String> blocking;
    private final Map<ButtonPrompts.Style, JToggleButton> prompts = new EnumMap<>(ButtonPrompts.Style.class);
    private JCheckBox revamped;
    private JCheckBox vsync;
    private JCheckBox antialias;
    private JCheckBox motionBlur;
    private JCheckBox invertMouse;
    private JCheckBox originalSetup;
    private JCheckBox backupSaves;
    private JCheckBox textures;
    private JCheckBox letters;
    private JSlider music;
    private JSlider effects;
    private Choice choice;
    private int tab;

    public LauncherWindow(Setup setup, BufferedImage cover) {
        this.cover = cover;
        Theme.styleToolTips();
        dialog.setIconImages(AppIcon.images());
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        build(setup);
        dialog.setLocationRelativeTo(null);
    }

    /** Creates the whole content; run again when the launcher's language changes. */
    private void build(Setup setup) {
        initial = setup;
        framerate = combo("30 fps", "60 fps", "120 fps");
        filtering = combo(Strings.get("filter.0"), Strings.get("filter.1"), Strings.get("filter.2"),
                Strings.get("filter.3"));
        blocking = combo(Strings.get("blocking.0"), Strings.get("blocking.1"));
        vsync = toggle(Strings.get("display.vsync"));
        antialias = toggle(Strings.get("display.antialias"));
        motionBlur = toggle(Strings.get("display.motionblur"));
        invertMouse = toggle(Strings.get("game.invert"));
        originalSetup = toggle(Strings.get("setup"));
        originalSetup.setSelected(initial.originalSetup());
        backupSaves = toggle(Strings.get("saves.backup"));
        backupSaves.setToolTipText(Strings.get("saves.details"));
        backupSaves.setSelected(initial.backupSaves());

        // Built first: they live inside the subtitles tile.
        subtitles = languageCombo("subtitles", List.of(TextLanguage.ENGLISH, TextLanguage.SPANISH),
                initial.subtitles());
        captionSize = Theme.style(new JComboBox<>(
                CaptionSize.SIZES.stream().map(size -> size + " %").toArray(String[]::new)));
        int size = CaptionSize.SIZES.indexOf(initial.captionSize());
        captionSize.setSelectedIndex(size >= 0 ? size : CaptionSize.SIZES.indexOf(CaptionSize.DEFAULT));
        modSwitches();
        revamped = mods.get(GameMod.REVAMPED);
        styles = Theme.style(new JComboBox<>(ScreenStyle.values()));
        resolutions = Theme.style(new JComboBox<>(initial.resolutions().toArray(Resolution[]::new)));
        languages = languageCombo("text", initial.languages(), initial.language());
        resolutions.setSelectedItem(initial.selected());
        offerStyles(initial.style());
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
        textures = toggle(Strings.get("textures.title"));
        textures.setFont(Theme.BODY.deriveFont(Font.BOLD, 14f));
        textures.setSelected(initial.textures().selected());
        letters = toggle(Strings.get("letters.title"));
        letters.setFont(textures.getFont());
        letters.setSelected(initial.letters().selected());
        fitTextures();
        revamped.addActionListener(e -> {
            fitTextures();
            offerStyles((ScreenStyle) styles.getSelectedItem());
            framerate.setEnabled(revamped.isSelected());
        });
        JCheckBox captions = mods.get(GameMod.SUBTITLES);
        subtitles.setEnabled(captions.isSelected());
        captionSize.setEnabled(captions.isSelected());
        CaptionPreview preview = new CaptionPreview(GameFont.load(Path.of(initial.gameFolder())));
        Runnable showPreview = () -> preview.show(CaptionSize.SIZES.get(captionSize.getSelectedIndex()),
                ((Language) subtitles.getSelectedItem()).code(), captions.isSelected());
        captions.addItemListener(e -> {
            subtitles.setEnabled(captions.isSelected());
            captionSize.setEnabled(captions.isSelected());
            showPreview.run();
        });
        captionSize.addActionListener(e -> showPreview.run());
        subtitles.addActionListener(e -> showPreview.run());
        showPreview.run();
        languages.addActionListener(e -> Spinner.during(dialog, () -> {}));
        subtitles.addActionListener(e -> Spinner.during(dialog, () -> {}));

        JComponent modsPage = card(modList());
        JComponent textPage = card(row("game.text", languages), hints(),
                tile(captions, summary(GameMod.SUBTITLES), GameMod.SUBTITLES.tooltip(), captionChoices()), preview);
        JComponent displayPage = card(columns(
                column(section("section.image"), row("display.mode", styles), row("display.resolution", resolutions),
                        row("display.framerate", framerate), row("display.filter", filtering)),
                column(section("section.effects"), vsync, antialias, motionBlur,
                        section("section.sound"), row("game.music", music), row("game.effects", effects))));
        JComponent gamePage = card(columns(
                column(section("section.controls"), row("game.blocking", blocking), invertMouse,
                        section("section.saves"), backupSaves, saveButtons()),
                column(section("game.folder"), folder(),
                        section("section.original"), originalSetup, restoreButton())));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);
        JPanel options = new JPanel(new BorderLayout());
        options.setOpaque(false);
        options.setBorder(BorderFactory.createEmptyBorder(20, 14, 20, 24));
        options.add(header(), BorderLayout.NORTH);
        options.add(tabs(modsPage, textPage, displayPage, gamePage), BorderLayout.CENTER);
        options.add(footer(), BorderLayout.SOUTH);
        root.add(new ArtPanel(cover, 360), BorderLayout.WEST);
        root.add(options, BorderLayout.CENTER);
        dialog.setContentPane(root);
        dialog.pack();
    }

    /** Blocks until the player presses play or closes the window. */
    public Optional<Choice> ask() {
        dialog.setVisible(true);
        return Optional.ofNullable(choice);
    }

    JDialog dialog() {
        return dialog;
    }

    private void finish(Action action, int saveCopy) {
        choice = collect(action, saveCopy);
        dialog.dispose();
    }

    /** Rebuilds the window in another language, keeping what the player had chosen. */
    private void translate(String code) {
        if (code.equals(Strings.language())) {
            return;
        }
        Spinner.during(dialog, () -> {
            Choice now = collect(Action.PLAY, -1);
            Map<GameMod, Toggle> states = new EnumMap<>(GameMod.class);
            mods.forEach((mod, box) -> states.put(mod, new Toggle(box.isEnabled(), box.isSelected())));
            Map<GameOption, Integer> options = new EnumMap<>(now.options());
            options.put(GameOption.FRAMERATE, framerate.getSelectedIndex());
            Strings.use(code);
            build(new Setup(initial.resolutions(), now.resolution(), initial.desktop(), now.style(),
                    // The subtitles follow the language just picked; their own list can still change it.
                    initial.languages(), now.language(), code, now.captionSize(),
                    states, options,
                    now.originalSetup(), initial.gameFolder(), now.backupSaves(), initial.saveCopies(),
                    new Toggle(initial.textures().available(), textures.isSelected()),
                    new Toggle(initial.letters().available(), letters.isSelected()),
                    initial.prompts().map(style -> now.prompts()), initial.export()));
        });
    }

    private Choice collect(Action action, int saveCopy) {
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
                ((Language) languages.getSelectedItem()).code(),
                ((Language) subtitles.getSelectedItem()).code(),
                CaptionSize.SIZES.get(captionSize.getSelectedIndex()), originalSetup.isSelected(),
                (ScreenStyle) styles.getSelectedItem(), selectedMods(), options,
                backupSaves.isSelected(), sharper(), prompt(), action, saveCopy);
    }

    private Set<Textures.Part> sharper() {
        Set<Textures.Part> parts = EnumSet.noneOf(Textures.Part.class);
        if (textures.isSelected()) {
            parts.add(Textures.Part.TEXTURES);
        }
        if (letters.isSelected()) {
            parts.add(Textures.Part.LETTERS);
        }
        return parts;
    }

    private Set<GameMod> selectedMods() {
        Set<GameMod> selected = EnumSet.noneOf(GameMod.class);
        mods.forEach((mod, box) -> {
            if (box.isSelected()) {
                selected.add(mod);
            }
        });
        return selected;
    }

    private void modSwitches() {
        mods.clear();
        for (GameMod mod : GameMod.values()) {
            Toggle state = initial.mods().getOrDefault(mod, new Toggle(false, false));
            JCheckBox box = toggle(mod.title());
            box.setFont(Theme.BODY.deriveFont(Font.BOLD, 14f));
            box.setEnabled(state.available());
            box.setSelected(state.selected());
            mods.put(mod, box);
        }
    }

    private String summary(GameMod mod) {
        return mods.get(mod).isEnabled() ? mod.summary() : Strings.get("mods.unavailable");
    }

    /** One switch per mod. The list scrolls, so the pack can grow without growing the window. */
    private JComponent modList() {
        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setOpaque(false);
        mods.forEach((mod, box) -> {
            // The subtitles are with the other texts.
            if (mod != GameMod.SUBTITLES) {
                list.add(tile(box, summary(mod), mod.tooltip(), null));
            }
        });
        list.add(tile(textures, Strings.get(initial.textures().available() ? "textures.text" : "textures.none"),
                null, null));
        list.add(tile(letters, Strings.get(initial.letters().available() ? "letters.text" : "textures.none"),
                null, null));
        return Theme.scroll(list, new Dimension(660, 400));
    }

    private JComponent captionChoices() {
        JPanel pick = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pick.setOpaque(false);
        pick.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        labelled(pick, "game.subtitles", subtitles, 130);
        pick.add(Box.createHorizontalStrut(18));
        labelled(pick, "game.captionsize", captionSize, 80);
        return pick;
    }

    /** Every kind of button hints in sight, with an example of the chosen one. */
    private JComponent hints() {
        JLabel title = Theme.text(new JLabel(Strings.get("game.prompts")), Theme.TEXT);
        title.setFont(Theme.BODY.deriveFont(Font.BOLD, 14f));
        HintExample example = new HintExample();
        Runnable show = () -> example.show(prompt(), ((Language) languages.getSelectedItem()).code());
        JPanel choices = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        choices.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        prompts.clear();
        for (ButtonPrompts.Style style : ButtonPrompts.Style.values()) {
            JToggleButton chip = Theme.chip(style.toString());
            chip.setEnabled(initial.prompts().isPresent());
            chip.setSelected(style == initial.prompts().orElse(ButtonPrompts.Style.ORIGINAL));
            chip.addActionListener(e -> show.run());
            prompts.put(style, chip);
            group.add(chip);
            choices.add(chip);
            choices.add(Box.createHorizontalStrut(6));
        }
        languages.addActionListener(e -> show.run());
        show.run();
        JPanel tile = new JPanel(new BorderLayout(0, 8)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Theme.paintTile(graphics, getWidth(), getHeight(), prompt() != ButtonPrompts.Style.ORIGINAL);
            }
        };
        prompts.values().forEach(chip -> chip.addItemListener(e -> tile.repaint()));
        tile.setOpaque(false);
        tile.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        tile.add(title, BorderLayout.NORTH);
        tile.add(choices, BorderLayout.CENTER);
        tile.add(example, BorderLayout.SOUTH);
        return tile;
    }

    private ButtonPrompts.Style prompt() {
        return prompts.entrySet().stream().filter(entry -> entry.getValue().isSelected())
                .map(Map.Entry::getKey).findFirst().orElse(ButtonPrompts.Style.ORIGINAL);
    }

    /** A switch with its description, and optionally more choices under it. */
    private static JComponent tile(JCheckBox box, String summary, String tooltip, JComponent choices) {
        JLabel text = Theme.text(new JLabel("<html><body style='width:440px'>" + summary + "</body></html>"),
                Theme.TEXT);
        text.setVerticalAlignment(JLabel.TOP);
        box.getAccessibleContext().setAccessibleDescription(summary);

        JPanel labels = new JPanel(new BorderLayout(0, 2));
        labels.setOpaque(false);
        // Lines up with the mod name, after the switch.
        labels.setBorder(BorderFactory.createEmptyBorder(0, 52, 0, 0));
        labels.add(text, BorderLayout.CENTER);
        if (choices != null) {
            labels.add(choices, BorderLayout.SOUTH);
        }
        JPanel tile = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Theme.paintTile(graphics, getWidth(), getHeight(), box.isSelected());
            }
        };
        tile.setOpaque(false);
        tile.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 8));
        tile.add(box, BorderLayout.NORTH);
        tile.add(labels, BorderLayout.CENTER);
        box.addItemListener(e -> tile.repaint());
        for (JComponent part : List.of(tile, box, text)) {
            part.setToolTipText(tooltip);
        }
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 2));
        row.add(tile);
        return row;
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

    /** Both are drawn through Re-vamped, so they go off with it. */
    private void fitTextures() {
        textures.setEnabled(initial.textures().available() && revamped.isSelected());
        letters.setEnabled(initial.letters().available() && revamped.isSelected());
        if (!revamped.isSelected()) {
            textures.setSelected(false);
            letters.setSelected(false);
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

    private static void labelled(JPanel row, String key, JComboBox<?> combo, int width) {
        JLabel label = Theme.text(new JLabel(Strings.get(key)), Theme.TEXT);
        label.setFont(Theme.BODY.deriveFont(Font.BOLD, 12f));
        label.setLabelFor(combo);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 10));
        combo.setPreferredSize(new Dimension(width, 28));
        row.add(label);
        row.add(combo);
    }

    private JComboBox<Language> languageCombo(String kind, List<String> codes, String selected) {
        JComboBox<Language> combo = Theme.style(new JComboBox<>(
                codes.stream().map(code -> new Language(kind, code)).toArray(Language[]::new)));
        combo.setSelectedItem(new Language(kind, codes.contains(selected) ? selected : codes.get(0)));
        return combo;
    }

    /** Where the game is, with the way to choose another one. */
    private JComponent folder() {
        JButton change = Theme.button(Strings.get("game.change"));
        change.addActionListener(e -> finish(Action.CHANGE_FOLDER, -1));
        JLabel path = Theme.text(new JLabel(initial.gameFolder()), Theme.TEXT);
        path.setToolTipText(initial.gameFolder());
        // A long path is cut off instead of widening the card.
        path.setPreferredSize(new Dimension(10, 18));
        JPanel folder = new JPanel(new BorderLayout(0, 8));
        folder.setOpaque(false);
        folder.add(path, BorderLayout.NORTH);
        folder.add(buttons(change), BorderLayout.SOUTH);
        return folder;
    }

    /** Taking the saves elsewhere, or going back to an earlier copy of them. */
    private JComponent saveButtons() {
        JButton saves = Theme.button(Strings.get("saves.restore"));
        saves.setEnabled(!initial.saveCopies().isEmpty());
        saves.setToolTipText(Strings.get(saves.isEnabled() ? "saves.restore.text" : "saves.none"));
        saves.addActionListener(e -> new AskDialog(dialog, Strings.get("saves.restore.title"),
                Strings.get("saves.restore.text"), initial.saveCopies(), Strings.get("saves.restore.action"))
                .ask().ifPresent(copy -> finish(Action.RESTORE_SAVES, copy)));
        JButton export = Theme.button(Strings.get("saves.export"));
        export.setEnabled(initial.export().isPresent());
        export.setToolTipText(Strings.get(export.isEnabled() ? "saves.export.text" : "saves.export.none"));
        export.addActionListener(e -> exportSaves());
        return buttons(export, saves);
    }

    /** The way back to the game before the launcher. */
    private JComponent restoreButton() {
        JButton game = Theme.button(Strings.get("original.restore"));
        game.addActionListener(e -> new AskDialog(dialog, Strings.get("original.title"),
                Strings.get("original.text"), List.of(), Strings.get("original.action"))
                .ask().ifPresent(ok -> finish(Action.RESTORE_GAME, -1)));
        return buttons(game);
    }

    private static JComponent buttons(JButton... buttons) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        for (JButton button : buttons) {
            row.add(button);
            row.add(Box.createHorizontalStrut(8));
        }
        return row;
    }

    /** The heading over a group of options. */
    private static JComponent section(String key) {
        JLabel heading = Theme.text(new JLabel(Strings.get(key)), Theme.LINK);
        heading.setFont(Theme.BODY.deriveFont(Font.BOLD, 14f));
        heading.setBorder(BorderFactory.createEmptyBorder(6, 0, 2, 0));
        return heading;
    }

    private void exportSaves() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setDialogTitle(Strings.get("saves.export.text"));
        if (chooser.showDialog(dialog, Strings.get("saves.export.action")) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            Path copy = initial.export().orElseThrow().to(chooser.getSelectedFile().toPath());
            if (new AskDialog(dialog, Strings.get("saves.exported"), copy.toString(), List.of(),
                    Strings.get("saves.export.open"), Strings.get("about.close")).ask().isPresent()) {
                Desktop.getDesktop().open(copy.toFile());
            }
        } catch (IOException | UnsupportedOperationException problem) {
            JOptionPane.showMessageDialog(dialog, Strings.get("saves.export.failed") + "\n" + problem.getMessage(),
                    "CEK32 Launcher", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static JComponent row(String key, JComponent field) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        JLabel label = Theme.text(new JLabel(Strings.get(key)), Theme.TEXT);
        label.setLabelFor(field);
        label.setPreferredSize(new Dimension(135, 30));
        field.setPreferredSize(new Dimension(170, 30));
        row.add(label, BorderLayout.WEST);
        row.add(field, BorderLayout.CENTER);
        return row;
    }

    private static JComponent card(JComponent... rows) {
        JPanel card = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Theme.paintCard(graphics, getWidth(), getHeight());
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 0, 4, 0);
        for (JComponent row : rows) {
            card.add(row, c);
        }
        c.weighty = 1;
        card.add(Box.createGlue(), c);
        return card;
    }

    /** One page at a time, chosen with the buttons above it. */
    private JComponent tabs(JComponent... pages) {
        CardLayout layout = new CardLayout();
        JPanel holder = new JPanel(layout);
        holder.setOpaque(false);
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        bar.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        String[] names = {"card.mods", "card.text", "card.display", "card.game"};
        for (int i = 0; i < pages.length; i++) {
            int index = i;
            holder.add(pages[i], names[i]);
            JToggleButton button = Theme.tab(Strings.get(names[i]));
            button.setSelected(i == tab);
            button.addActionListener(e -> {
                tab = index;
                layout.show(holder, names[index]);
            });
            group.add(button);
            bar.add(button);
        }
        layout.show(holder, names[tab]);
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.EDGE));
        JPanel tabs = new JPanel(new BorderLayout(0, 12));
        tabs.setOpaque(false);
        tabs.add(bar, BorderLayout.NORTH);
        tabs.add(holder, BorderLayout.CENTER);
        return tabs;
    }

    private static JComponent columns(JComponent left, JComponent right) {
        JPanel columns = new JPanel(new GridLayout(1, 2, 36, 0));
        columns.setOpaque(false);
        columns.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        columns.add(left);
        columns.add(right);
        return columns;
    }

    private static JComponent column(JComponent... rows) {
        JPanel column = new JPanel(new GridBagLayout());
        column.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 10, 0);
        for (JComponent row : rows) {
            column.add(row, c);
        }
        c.weighty = 1;
        column.add(Box.createGlue(), c);
        return column;
    }

    /**
     * One big play button. Closing the window or pressing Escape leaves.
     * Steam shows its overlay message in the bottom right corner, so nothing goes there.
     */
    private JComponent footer() {
        JButton play = Theme.playButton(Strings.get("play"));
        play.setIcon(Theme.triangle(Theme.TEXT, true));
        play.setIconTextGap(12);
        play.setPreferredSize(new Dimension(327, 50));
        play.addActionListener(e -> finish(Action.PLAY, -1));
        dialog.getRootPane().setDefaultButton(play);

        Theme.text(originalSetup, Theme.TEXT);
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));
        footer.add(play);
        return footer;
    }

    private void languageSwitcher(JPanel tools) {
        ButtonGroup group = new ButtonGroup();
        for (String code : Strings.LANGUAGES) {
            JToggleButton chip = Theme.chip(code.toUpperCase(Locale.ROOT));
            chip.setSelected(code.equals(Strings.language()));
            chip.addActionListener(e -> translate(code));
            group.add(chip);
            tools.add(chip);
        }
    }

    /** The name of the game, and on the right what is about the launcher itself. */
    private JComponent header() {
        JLabel title = Theme.text(new JLabel("BLOOD OMEN 2"), Theme.TEXT);
        title.setFont(new Font(Font.SERIF, Font.BOLD, 28));
        JLabel pack = Theme.text(new JLabel("CEK32 MODS"), Theme.LINK);
        pack.setFont(Theme.BODY.deriveFont(Font.BOLD, 12f));
        JPanel names = new JPanel(new BorderLayout());
        names.setOpaque(false);
        names.add(title, BorderLayout.NORTH);
        names.add(pack, BorderLayout.SOUTH);

        JButton about = Theme.link(Strings.get("card.about"));
        about.addActionListener(e -> new AboutDialog(dialog).show());
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        tools.setOpaque(false);
        tools.add(about);
        tools.add(Box.createHorizontalStrut(10));
        languageSwitcher(tools);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
        header.add(names, BorderLayout.WEST);
        header.add(tools, BorderLayout.EAST);
        return header;
    }
}
