package dev.cek32.bo2launcher;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The controller the game uses: what it looks like and which button does what. */
record Controller(Look look, Map<Move, Button> buttons) {

    enum Look { XBOX, PLAYSTATION }

    /** What the hints talk about, in the order of the game's settings.cfg. */
    enum Move { JUMP, BLOODSUCK, GIFT, ACTION, MENU, AUTOFACE, BLOCK }

    /** By place, as the same place has another name on each controller. */
    enum Button { SOUTH, EAST, WEST, NORTH, LEFT, RIGHT, LEFT_TRIGGER, RIGHT_TRIGGER, VIEW, MENU }

    // How DirectInput numbers the buttons of each brand.
    private static final List<Button> XBOX_ORDER = List.of(Button.SOUTH, Button.EAST, Button.WEST, Button.NORTH,
            Button.LEFT, Button.RIGHT, Button.VIEW, Button.MENU);
    private static final List<Button> SONY_ORDER = List.of(Button.WEST, Button.SOUTH, Button.EAST, Button.NORTH,
            Button.LEFT, Button.RIGHT, Button.LEFT_TRIGGER, Button.RIGHT_TRIGGER, Button.VIEW, Button.MENU);
    /** The game's own choice for a controller it has not seen before. */
    private static final int[] DEFAULTS = {2, 0, 1, 3, 4, 7, 6};

    private static final int MICROSOFT = 0x045E;
    private static final int SONY = 0x054C;
    private static final Pattern SONY_CONTROLLER = Pattern.compile(
            "VID[_&](?:0002)?054C[_&]PID[_&](?:0268|05C4|09CC|0BA0|0CE6|0DF2|0E5F)");
    private static final Pattern XBOX_CONTROLLER = Pattern.compile("VID[_&](?:0002)?045E[_&]PID[_&](?!02FF)[0-9A-F]{4}[^\\r\\n]*IG_"
            + "|USB\\\\VID_045E&PID_(?:028E|02D1|02DD|02E3|02EA|0B00|0B12)");

    private static final int RECORD = 0x310;
    private static final String GAMEPAD = "504944564944"; // "PIDVID" ends the id of every controller

    /**
     * @param look null to find out
     * @return null when the game is not set to use a controller, or an unknown one
     */
    static Controller find(CommandRunner runner, Path gameDir, Look look) throws IOException {
        byte[] device = device(runner.run(List.of("reg", "query", RegistryVideoSettings.ROOT, "/s", "/v",
                "InputDevice")).output());
        if (device == null) {
            return null;
        }
        int vendor = Short.toUnsignedInt(ByteBuffer.wrap(device).order(ByteOrder.LITTLE_ENDIAN).getShort());
        if (vendor != MICROSOFT && vendor != SONY) {
            return null;
        }
        if (look == null) {
            look = vendor == SONY ? Look.PLAYSTATION : look(connected(runner));
        }
        Path settings = gameDir.resolve("settings.cfg");
        byte[] config = Files.isRegularFile(settings) ? Files.readAllBytes(settings) : new byte[0];
        return new Controller(look, buttons(config, device, vendor == SONY ? SONY_ORDER : XBOX_ORDER));
    }

    static byte[] device(String registry) {
        Matcher found = Pattern.compile("InputDevice\\s+REG_BINARY\\s+([0-9A-Fa-f]{32})").matcher(registry);
        return found.find() && found.group(1).toUpperCase(Locale.ROOT).endsWith(GAMEPAD)
                ? HexFormat.of().parseHex(found.group(1)) : null;
    }

    /** Steam can present a PlayStation controller to the game as an Xbox one, so the real devices decide. */
    static Look look(String connected) {
        String devices = connected.toUpperCase(Locale.ROOT);
        return SONY_CONTROLLER.matcher(devices).find() && !XBOX_CONTROLLER.matcher(devices).find()
                ? Look.PLAYSTATION : Look.XBOX;
    }

    private static String connected(CommandRunner runner) {
        try {
            String windows = Objects.requireNonNullElse(System.getenv("WINDIR"), "C:\\Windows");
            return runner.run(List.of(windows + "\\System32\\pnputil.exe", "/enum-devices", "/connected")).output();
        } catch (IOException notAvailable) {
            return "";
        }
    }

    /** Moves on a button without a known place, or only on the keyboard, are left out. */
    static Map<Move, Button> buttons(byte[] config, byte[] device, List<Button> order) {
        int[] numbers = DEFAULTS.clone();
        ByteBuffer data = ByteBuffer.wrap(config).order(ByteOrder.LITTLE_ENDIAN);
        for (int at = 0; at + RECORD <= config.length; at += RECORD) {
            if (!Arrays.equals(config, at, at + 16, device, 0, 16)) {
                continue;
            }
            Arrays.fill(numbers, -1);
            for (int entry = at + 16; entry < at + 16 + 15 * 12; entry += 12) {
                int move = data.getInt(entry);
                for (int code : new int[] {data.getInt(entry + 8), data.getInt(entry + 4)}) {
                    // 0x1nn is a controller button, 0x4nn a key.
                    if (move >= 0 && move < numbers.length && code >> 8 == 1) {
                        numbers[move] = code & 0xFF;
                    }
                }
            }
        }
        Map<Move, Button> buttons = new EnumMap<>(Move.class);
        for (Move move : Move.values()) {
            int number = numbers[move.ordinal()];
            if (number >= 0 && number < order.size()) {
                buttons.put(move, order.get(number));
            }
        }
        return buttons;
    }
}
