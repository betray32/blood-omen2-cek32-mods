package dev.cek32.bo2launcher;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.net.URI;
import java.util.List;

/** A popup: who made each part, under which license, and where the project lives. */
final class AboutDialog {

    static final String PROJECT = "https://github.com/betray32/blood-omen2-cek32-mods";

    /** @param name empty for the textures, whose name is translated
     * @param key names the text that says what the author contributed */
    private record Credit(String name, String author, String license, String url, String key) {}

    private static final List<Credit> CREDITS = List.of(
            new Credit("Re-vamped 1.0.0", "Classic REbirth (Gemini)", "CC BY-NC-ND 4.0",
                    "https://classicrebirth.com/index.php/blood-omen-2-re-vamped/", "about.revamped"),
            new Credit("Blood Omen 2 PL", "Grupa Polonizacyjna Nosgothica", "MIT",
                    "https://github.com/Grupa-Polonizacyjna-Nosgothica/blood-omen-2-pl", "about.subtitles"),
            new Credit("Blood Omen 2 Retuner", "suloku", "GPL-3.0",
                    "https://github.com/suloku/BO2_patcher", "about.retuner"),
            new Credit("", "CEK32", "—", PROJECT + "#sharper-textures-and-letters", "about.textures"),
            new Credit("CEK32 Launcher", "CEK32", "MIT", PROJECT, "about.launcher"));

    private final JDialog dialog;

    AboutDialog(Window owner) {
        dialog = new JDialog(owner, Strings.get("card.about"), JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        JButton close = Theme.closeButton(Strings.get("about.close"));
        close.addActionListener(e -> dialog.dispose());
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = Theme.text(new JLabel("Blood Omen 2 — CEK32 Mods"), Theme.TEXT);
        title.setFont(Theme.BODY.deriveFont(Font.BOLD, 18f));
        top.add(title, BorderLayout.WEST);
        top.add(close, BorderLayout.EAST);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Theme.CARD);
        content.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.ACCENT),
                BorderFactory.createEmptyBorder(12, 24, 22, 14)));
        content.add(top, BorderLayout.NORTH);
        content.add(details(), BorderLayout.CENTER);
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
    }

    void show() {
        dialog.setVisible(true);
    }

    JDialog dialog() {
        return dialog;
    }

    private static JComponent details() {
        JPanel page = new JPanel(new GridBagLayout());
        page.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.gridwidth = 4;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0;
        c.insets = new Insets(4, 0, 6, 0);
        page.add(Theme.text(new JLabel(Strings.get("about.text")), Theme.MUTED), c);
        c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(0, 0, 14, 0);
        page.add(link(Strings.get("about.github"), PROJECT), c);

        c.gridwidth = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        row(page, c, 3, heading("about.part"), heading("about.author"), heading("about.does"), heading("about.license"));
        int y = 4;
        for (Credit credit : CREDITS) {
            row(page, c, y++, link(credit.name().isEmpty() ? Strings.get("about.textures.name") : credit.name(), credit.url()), cell(credit.author()),
                    cell(Strings.get(credit.key())), cell(credit.license()));
        }
        c.gridx = 0;
        c.gridy = y;
        c.gridwidth = 4;
        c.insets = new Insets(14, 0, 0, 0);
        JLabel legal = Theme.text(new JLabel("<html><body style='width:640px'>" + Strings.get("about.legal")
                + "</body></html>"), Theme.MUTED);
        legal.setFont(Theme.BODY.deriveFont(12f));
        page.add(legal, c);
        return page;
    }

    private static void row(JPanel page, GridBagConstraints c, int y, JComponent... cells) {
        c.gridy = y;
        for (int x = 0; x < cells.length; x++) {
            c.gridx = x;
            c.weightx = x == 2 ? 1 : 0;
            c.insets = new Insets(5, 0, 5, 24);
            page.add(cells[x], c);
        }
    }

    private static JLabel heading(String key) {
        JLabel label = Theme.text(new JLabel(Strings.get(key)), Theme.MUTED);
        label.setFont(Theme.BODY.deriveFont(Font.BOLD, 12f));
        return label;
    }

    private static JLabel cell(String text) {
        return Theme.text(new JLabel(text), Theme.TEXT);
    }

    private static JButton link(String text, String url) {
        JButton link = Theme.link(text);
        link.setFont(Theme.BODY.deriveFont(Font.BOLD, 13f));
        link.setHorizontalAlignment(JButton.LEFT);
        link.setToolTipText(url);
        link.addActionListener(e -> {
            try {
                Desktop.getDesktop().browse(URI.create(url));
            } catch (IOException | UnsupportedOperationException problem) {
                // No browser to open: show the address so it can be copied by hand.
                JOptionPane.showMessageDialog(link, url, "CEK32 Launcher", JOptionPane.INFORMATION_MESSAGE);
            }
        });
        return link;
    }
}
