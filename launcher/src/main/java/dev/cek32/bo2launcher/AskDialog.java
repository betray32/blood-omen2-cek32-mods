package dev.cek32.bo2launcher;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.OptionalInt;

/** A question in the launcher's style: some text, an optional list to pick from, and one action. */
final class AskDialog {

    private final JDialog dialog;
    private int answer = -1;

    AskDialog(Window owner, String title, String text, List<String> choices, String action) {
        this(owner, title, text, choices, action, Strings.get("ask.cancel"));
    }

    AskDialog(Window owner, String title, String text, List<String> choices, String action, String close) {
        dialog = new JDialog(owner, "CEK32 Launcher", JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        JLabel heading = Theme.text(new JLabel(title), Theme.TEXT);
        heading.setFont(Theme.BODY.deriveFont(Font.BOLD, 18f));
        add(content, heading, 10);
        add(content, Theme.text(new JLabel("<html><body style='width:340px'>" + text + "</body></html>"),
                Theme.MUTED), 16);
        JComboBox<String> list = Theme.style(new JComboBox<>(choices.toArray(String[]::new)));
        if (!choices.isEmpty()) {
            list.setPreferredSize(new Dimension(300, 32));
            list.setMaximumSize(new Dimension(300, 32));
            add(content, list, 16);
        }

        JButton accept = Theme.playButton(action);
        accept.setFont(Theme.BODY.deriveFont(Font.BOLD, 14f));
        accept.setPreferredSize(new Dimension(200, 40));
        accept.addActionListener(e -> {
            answer = Math.max(0, list.getSelectedIndex());
            dialog.dispose();
        });
        JButton cancel = Theme.link(close);
        cancel.addActionListener(e -> dialog.dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.setOpaque(false);
        buttons.add(accept);
        buttons.add(Box.createHorizontalStrut(18));
        buttons.add(cancel);
        add(content, buttons, 0);

        dialog.setContentPane(content);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
    }

    /** The position picked in the list, 0 if there is no list, or empty if the player cancelled. */
    OptionalInt ask() {
        dialog.setVisible(true);
        return answer < 0 ? OptionalInt.empty() : OptionalInt.of(answer);
    }

    JDialog dialog() {
        return dialog;
    }

    private static void add(JPanel content, JComponent part, int gap) {
        part.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(part);
        content.add(Box.createVerticalStrut(gap));
    }
}
