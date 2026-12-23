package dev.cek32.bo2launcher;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.KeyStroke;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.event.KeyEvent;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Offers the copies of the game that were found, with the best one already chosen. */
final class FolderDialog {

    private static final int WIDTH = 600;
    private static final int SHOWN = 4;

    private final JDialog dialog = new JDialog((JDialog) null, "CEK32 Launcher", true);
    private Path chosen;

    FolderDialog(List<Path> games) {
        Theme.styleToolTips();
        dialog.setIconImages(AppIcon.images());
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        JLabel title = Theme.text(new JLabel(Strings.get(games.isEmpty() ? "folder.missing.title" : "folder.title")),
                Theme.TEXT);
        title.setFont(Theme.BODY.deriveFont(Font.BOLD, 18f));
        title.setIcon(new ImageIcon(AppIcon.images().get(4)));
        title.setIconTextGap(14);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 0, 24));
        add(content, title, 12);
        add(content, Theme.text(new JLabel("<html><body style='width:400px'>"
                + Strings.get(games.isEmpty() ? "folder.missing" : "folder.found") + "</body></html>"),
                Theme.MUTED), 12);

        ButtonGroup group = new ButtonGroup();
        JRadioButton[] options = new JRadioButton[Math.min(games.size(), SHOWN)];
        for (int i = 0; i < options.length; i++) {
            options[i] = option(games.get(i), i == 0, group);
            add(content, tile(options[i]), 8);
        }

        JButton choose = Theme.link(Strings.get("folder.other"));
        choose.addActionListener(e -> browse().ifPresent(this::accept));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.setOpaque(false);
        if (options.length > 0) {
            JButton use = Theme.playButton(Strings.get("folder.use"));
            use.setFont(Theme.BODY.deriveFont(Font.BOLD, 14f));
            use.setPreferredSize(new Dimension(220, 40));
            use.addActionListener(e -> {
                for (int i = 0; i < options.length; i++) {
                    if (options[i].isSelected()) {
                        accept(games.get(i));
                    }
                }
            });
            dialog.getRootPane().setDefaultButton(use);
            buttons.add(use);
            buttons.add(Box.createHorizontalStrut(18));
        }
        buttons.add(choose);
        content.add(Box.createVerticalStrut(8));
        add(content, buttons, 0);
        // Steam's overlay message covers the bottom right corner; this keeps it off the buttons.
        content.add(Box.createVerticalStrut(104));

        dialog.setContentPane(content);
        dialog.pack();
        dialog.setSize(Math.max(WIDTH, dialog.getWidth()), dialog.getHeight());
        dialog.setLocationRelativeTo(null);
    }

    /** Blocks until a game is chosen or the dialog is closed. */
    Optional<Path> ask() {
        dialog.setVisible(true);
        return Optional.ofNullable(chosen);
    }

    JDialog dialog() {
        return dialog;
    }

    private void accept(Path game) {
        chosen = game;
        dialog.dispose();
    }

    static Optional<Path> browse() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(Strings.get("folder.choose"));
        chooser.setFileFilter(new FileNameExtensionFilter("Blood Omen 2 (bo2.exe)", "exe"));
        return chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION
                ? Optional.of(chooser.getSelectedFile().toPath())
                : Optional.empty();
    }

    private static void add(JPanel content, JComponent part, int gap) {
        part.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(part);
        content.add(Box.createVerticalStrut(gap));
    }

    private static JRadioButton option(Path game, boolean recommended, ButtonGroup group) {
        String folder = game.getParent().toString();
        JRadioButton option = new JRadioButton("<html><body style='width:400px'>"
                + (recommended ? "<font color='#e86e76'><b>" + Strings.get("folder.recommended") + "</b></font><br>" : "")
                + folder.replace("&", "&amp;").replace("<", "&lt;") + "</body></html>", recommended);
        option.setFont(Theme.BODY);
        option.setForeground(Theme.TEXT);
        option.setOpaque(false);
        option.setFocusPainted(true);
        option.setIconTextGap(12);
        option.setToolTipText(folder);
        group.add(option);
        return option;
    }

    private static JComponent tile(JRadioButton option) {
        JPanel tile = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Theme.paintTile(graphics, getWidth(), getHeight(), option.isSelected());
            }

            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        tile.setOpaque(false);
        tile.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        tile.add(option);
        option.addItemListener(e -> tile.repaint());
        return tile;
    }
}
