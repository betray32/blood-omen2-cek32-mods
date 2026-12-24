package dev.cek32.bo2launcher;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

/**
 * Makes the captions a bit smaller in {@code bo2.exe}.
 *
 * <p>The function at 0x72fca0 sets the text scale for captions and other on-screen text. It is copied
 * to the unused end of the code section with one extra multiplication per axis, and only the two
 * calls made for captions are pointed at the copy. Addresses are file offsets; virtual addresses
 * are 0x400000 higher.
 */
final class CaptionSize {

    /** Sizes offered to the player, as a percentage of the game's own. */
    static final List<Integer> SIZES = List.of(50, 60, 70, 80, 85, 90, 100);
    static final int DEFAULT = 85;

    static final int FUNCTION = 0x32fca0;
    static final int COPY = 0x43e8c0;
    /** The caption's layout and drawing calls to the function. */
    static final int[] CALLS = {0x11fb86, 0x1205ed};
    static final byte[] ORIGINAL = HexFormat.of().parseHex(
            "83ec0c568b7424188b46108b4e1c8944240c8d44240450894c240c8b0d94a6a6008b118d44241c50ff5210db442418"
            + "8b4c24148b11da74240483ec08d80d08788700d95c2404d9442410d8442414d80d407a8700d91c2456ff52105e"
            + "83c40cc3");

    /** Where in the function the two multiplications by a constant end: height, then width. */
    private static final int[] AFTER_SCALES = {0x42, 0x54};
    /** The function only uses absolute addresses, so the copy works anywhere. */
    private static final int BASE = 0x400000;

    private CaptionSize() {}

    /** Returns the executable with smaller captions, or unchanged if it is not laid out as expected. */
    static byte[] apply(byte[] exe, int percent) {
        if (!matches(exe)) {
            return exe;
        }
        byte[] result = exe.clone();
        int constant = COPY + ORIGINAL.length + 6 * AFTER_SCALES.length;
        ByteBuffer out = ByteBuffer.wrap(result).order(ByteOrder.LITTLE_ENDIAN);
        out.position(COPY);
        int copied = 0;
        for (int end : AFTER_SCALES) {
            out.put(ORIGINAL, copied, end - copied);
            // fmul dword ptr [constant]
            out.put((byte) 0xd8).put((byte) 0x0d).putInt(BASE + constant);
            copied = end;
        }
        out.put(ORIGINAL, copied, ORIGINAL.length - copied);
        out.putFloat(percent / 100f);
        for (int call : CALLS) {
            out.putInt(call + 1, COPY - (call + 5));
        }
        return result;
    }

    private static boolean matches(byte[] exe) {
        if (exe.length < COPY + ORIGINAL.length + 16
                || !Arrays.equals(exe, FUNCTION, FUNCTION + ORIGINAL.length, ORIGINAL, 0, ORIGINAL.length)) {
            return false;
        }
        for (int call : CALLS) {
            ByteBuffer at = ByteBuffer.wrap(exe, call, 5).order(ByteOrder.LITTLE_ENDIAN);
            if (at.get() != (byte) 0xe8 || call + 5 + at.getInt() != FUNCTION) {
                return false;
            }
        }
        for (int i = COPY; i < COPY + ORIGINAL.length + 16; i++) {
            if (exe[i] != 0) {
                return false;
            }
        }
        return true;
    }
}
