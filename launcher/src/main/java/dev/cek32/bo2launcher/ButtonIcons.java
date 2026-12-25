package dev.cek32.bo2launcher;

import dev.cek32.bo2launcher.Controller.Button;
import dev.cek32.bo2launcher.Controller.Look;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * The eight buttons in the game's font, which it draws for codes such as \x. They are PlayStation
 * ones; for other controllers their places in the font get other pictures.
 */
final class ButtonIcons {

    /** A place in the font: its code, position, and whether it is one of the wide ones. */
    private enum Slot {
        CROSS("\\x", 126, 84), CIRCLE("\\c", 147, 84), SQUARE("\\q", 105, 84), TRIANGLE("\\g", 84, 84),
        L1("\\1", 168, 84), R1("\\3", 21, 105), L2("\\2", 210, 84), R2("\\4", 63, 105);

        final String code;
        final int x;
        final int y;

        Slot(String code, int x, int y) {
            this.code = code;
            this.x = x;
            this.y = y;
        }

        int width() {
            return ordinal() < 4 ? 20 : 31;
        }
    }

    private static final int SIDE = 256;
    private static final int CELL = 28;
    // Order of the pictures in buttons.png, made by tools/textures/Buttons.java.
    private static final int XBOX = 0;
    private static final int SHARE = 16;

    private ButtonIcons() {}

    /** The place in the font used for each button; buttons that do not fit are left out. */
    static Map<Button, String> codes(Collection<Button> used) {
        Map<Button, String> codes = new EnumMap<>(Button.class);
        codes.put(Button.SOUTH, Slot.CROSS.code);
        codes.put(Button.EAST, Slot.CIRCLE.code);
        codes.put(Button.WEST, Slot.SQUARE.code);
        codes.put(Button.NORTH, Slot.TRIANGLE.code);
        codes.put(Button.LEFT, Slot.L1.code);
        codes.put(Button.RIGHT, Slot.R1.code);
        // View and Menu share their places with the triggers: a controller only has one of the pairs as buttons.
        if (used.contains(Button.LEFT_TRIGGER) || used.contains(Button.RIGHT_TRIGGER)) {
            codes.put(Button.LEFT_TRIGGER, Slot.L2.code);
            codes.put(Button.RIGHT_TRIGGER, Slot.R2.code);
        } else {
            codes.put(Button.VIEW, Slot.L2.code);
            codes.put(Button.MENU, Slot.R2.code);
        }
        return codes;
    }

    /**
     * Where the font's picture is in Code.big, from its header on.
     *
     * @return -1 if it is not there
     */
    static int find(byte[] archive) {
        ByteBuffer data = ByteBuffer.wrap(archive).order(ByteOrder.LITTLE_ENDIAN);
        for (int at = 0; at + 128 + SIDE * SIDE * 4 <= archive.length; at++) {
            if (archive[at] == 'D' && archive[at + 1] == 'D' && archive[at + 2] == 'S' && archive[at + 3] == ' '
                    && data.getInt(at + 12) == SIDE && data.getInt(at + 16) == SIDE && data.getInt(at + 88) == 32) {
                return at;
            }
        }
        return -1;
    }

    /** Draws the controller's buttons over the font, whose first pixel is at the offset. */
    static void draw(byte[] archive, int pixels, Look look, Collection<Button> used) throws IOException {
        boolean triggers = used.contains(Button.LEFT_TRIGGER) || used.contains(Button.RIGHT_TRIGGER);
        if (look == Look.PLAYSTATION && triggers) {
            return;
        }
        BufferedImage pictures;
        try (InputStream in = Objects.requireNonNull(ButtonIcons.class.getResourceAsStream("buttons.png"))) {
            pictures = ImageIO.read(in);
        }
        for (Slot slot : Slot.values()) {
            boolean last = slot == Slot.L2 || slot == Slot.R2;
            if (look == Look.XBOX) {
                draw(archive, pixels, slot, pictures, XBOX + slot.ordinal());
            } else if (last) {
                draw(archive, pixels, slot, pictures, SHARE + slot.ordinal() - Slot.L2.ordinal());
            }
        }
    }

    private static void draw(byte[] archive, int pixels, Slot slot, BufferedImage pictures, int picture) {
        for (int y = 0; y < pictures.getHeight(); y++) {
            for (int x = 0; x < slot.width(); x++) {
                int color = x < CELL ? pictures.getRGB(picture * CELL + x, y) : 0;
                // The font is stored upside down, in blue, green, red, alpha order.
                int at = pixels + ((SIDE - 1 - slot.y - y) * SIDE + slot.x + x) * 4;
                for (int part = 0; part < 4; part++) {
                    archive[at + part] = (byte) (color >> 8 * part);
                }
            }
        }
    }
}
