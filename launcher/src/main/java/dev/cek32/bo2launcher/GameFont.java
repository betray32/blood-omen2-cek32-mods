package dev.cek32.bo2launcher;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** The game's own letters, read from the player's copy. Measures are in pixels of the font's image. */
final class GameFont {

    /** Distance between two lines, and the width of a space, as measured in game. */
    static final double LINE = 17.5;
    private static final double SPACE = 9.5;

    private static final int SIDE = 256;
    private static final int HEADER = 128;
    /** The name of the font's record and its size, before the table of letters. */
    private static final String TABLE = "texfont\0\u00f4\u0006\0\0";
    private static final int TABLE_HEADER = 40;

    private record Letter(int x, int y, int width, int height) {}

    private final BufferedImage image;
    private final Map<Integer, Letter> letters;

    private GameFont(BufferedImage image, Map<Integer, Letter> letters) {
        this.image = image;
        this.letters = letters;
    }

    static Optional<GameFont> load(Path gameFolder) {
        try {
            byte[] data = Files.readAllBytes(gameFolder.resolve("DATA").resolve("Code.big"));
            return read(data);
        } catch (IOException | RuntimeException e) {
            // Another version of the game: the preview manages without its font.
            return Optional.empty();
        }
    }

    private static Optional<GameFont> read(byte[] data) {
        // ISO-8859-1 maps every byte to one char, so string offsets are file offsets.
        String content = new String(data, StandardCharsets.ISO_8859_1);
        ByteBuffer in = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        int picture = content.indexOf("DDS ");
        while (picture >= 0 && !(in.getInt(picture + 12) == SIDE && in.getInt(picture + 16) == SIDE
                && in.getInt(picture + 88) == 32)) {
            picture = content.indexOf("DDS ", picture + 4);
        }
        int table = content.indexOf(TABLE);
        if (picture < 0 || table < 0) {
            return Optional.empty();
        }
        BufferedImage image = new BufferedImage(SIDE, SIDE, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < SIDE; y++) {
            for (int x = 0; x < SIDE; x++) {
                // The game keeps the image upside down.
                image.setRGB(x, SIDE - 1 - y, in.getInt(picture + HEADER + (y * SIDE + x) * 4));
            }
        }
        Map<Integer, Letter> letters = new HashMap<>();
        int count = in.get(table + TABLE_HEADER - 2) & 0xff;
        for (int i = 0; i < count; i++) {
            int at = table + TABLE_HEADER + i * 20;
            letters.put(in.getInt(at) & 0xff, new Letter((int) in.getFloat(at + 4), (int) in.getFloat(at + 8),
                    (int) in.getFloat(at + 12), (int) in.getFloat(at + 16)));
        }
        return Optional.of(new GameFont(image, letters));
    }

    double width(String text) {
        double width = 0;
        for (byte code : codes(text)) {
            Letter letter = letters.get(code & 0xff);
            width += letter == null ? SPACE : letter.width();
        }
        return width;
    }

    /** Draws a line with its top left corner at the given place of an already scaled graphics. */
    void draw(Graphics2D g, String text, double x, double y) {
        for (byte code : codes(text)) {
            Letter letter = letters.get(code & 0xff);
            if (letter == null) {
                x += SPACE;
                continue;
            }
            Graphics2D at = (Graphics2D) g.create();
            at.translate(x, y);
            at.drawImage(image, 0, 0, letter.width(), letter.height(), letter.x(), letter.y(),
                    letter.x() + letter.width(), letter.y() + letter.height(), null);
            at.dispose();
            x += letter.width();
        }
    }

    private static byte[] codes(String text) {
        try {
            return Subtitles.encode(text);
        } catch (IOException e) {
            throw new IllegalArgumentException(text, e);
        }
    }
}
