package dev.cek32.bo2launcher;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Objects;

/** Says what the chosen button hints are, with the jump hint as an example. */
final class HintExample extends JPanel {

    // Places in buttons.png.
    private static final int XBOX_X = 2;
    private static final int PLAYSTATION_SQUARE = 10;

    private final JLabel title = Theme.text(new JLabel(), Theme.TEXT);
    private final JLabel text = Theme.text(new JLabel(), Theme.MUTED);
    private final JPanel example = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));

    HintExample() {
        super(new BorderLayout(0, 6));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        example.setOpaque(false);
        title.setFont(Theme.BODY.deriveFont(Font.BOLD, 13f));
        text.setFont(Theme.BODY.deriveFont(12f));
        add(title, BorderLayout.NORTH);
        add(text, BorderLayout.CENTER);
        add(example, BorderLayout.SOUTH);
    }

    /** @param language of the game's texts, which the hints follow */
    void show(ButtonPrompts.Style style, String language) {
        title.setText(Strings.get("game.prompts") + ": " + style);
        text.setText("<html><body style='width:470px'>" + Strings.get("prompts." + style.name() + ".text")
                + "</body></html>");
        boolean spanish = TextLanguage.SPANISH.equals(language) && style != ButtonPrompts.Style.ORIGINAL;
        example.removeAll();
        write(Strings.get("prompts.example") + "  ", Theme.MUTED);
        write(spanish ? "«pulsa " : "“press ", Theme.TEXT);
        switch (style) {
            case ORIGINAL, WORDS -> write(spanish ? "salto" : "jump", Theme.TEXT);
            case XBOX -> picture(XBOX_X);
            case PLAYSTATION -> picture(PLAYSTATION_SQUARE);
            case AUTOMATIC -> {
                picture(XBOX_X);
                write(" / ", Theme.MUTED);
                picture(PLAYSTATION_SQUARE);
            }
        }
        write(spanish ? " para saltar»" : " to jump”", Theme.TEXT);
        revalidate();
        repaint();
    }

    private void write(String words, java.awt.Color color) {
        JLabel label = Theme.text(new JLabel(words), color);
        label.setFont(Theme.BODY.deriveFont(13f));
        example.add(label);
    }

    private void picture(int place) {
        example.add(new JLabel(new ImageIcon(Pictures.ALL.getSubimage(place * 28, 0, 19, 20))));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Theme.paintTile(graphics, getWidth(), getHeight(), false);
    }

    private static final class Pictures {
        static final BufferedImage ALL = load();

        private static BufferedImage load() {
            try (InputStream in = Objects.requireNonNull(HintExample.class.getResourceAsStream("buttons.png"))) {
                return ImageIO.read(in);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }
}
