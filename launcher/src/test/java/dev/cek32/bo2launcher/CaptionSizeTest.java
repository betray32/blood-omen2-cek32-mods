package dev.cek32.bo2launcher;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class CaptionSizeTest {

    @Test
    void sendsOnlyTheCaptionCallsToAScaledCopy() {
        byte[] exe = new byte[CaptionSize.COPY + 0x200];
        System.arraycopy(CaptionSize.ORIGINAL, 0, exe, CaptionSize.FUNCTION, CaptionSize.ORIGINAL.length);
        ByteBuffer in = ByteBuffer.wrap(exe).order(ByteOrder.LITTLE_ENDIAN);
        for (int call : CaptionSize.CALLS) {
            in.put(call, (byte) 0xe8).putInt(call + 1, CaptionSize.FUNCTION - (call + 5));
        }
        byte[] result = CaptionSize.apply(exe);
        ByteBuffer out = ByteBuffer.wrap(result).order(ByteOrder.LITTLE_ENDIAN);
        for (int call : CaptionSize.CALLS) {
            assertEquals(CaptionSize.COPY, call + 5 + out.getInt(call + 1));
        }
        assertArrayEquals(CaptionSize.ORIGINAL, Arrays.copyOfRange(result, CaptionSize.FUNCTION,
                CaptionSize.FUNCTION + CaptionSize.ORIGINAL.length));
        int constant = CaptionSize.COPY + CaptionSize.ORIGINAL.length + 12;
        assertEquals(CaptionSize.SCALE, out.getFloat(constant));
        // Each added multiplication comes right after one of the function's own, not inside an instruction.
        String copy = java.util.HexFormat.of().formatHex(result, CaptionSize.COPY, constant);
        assertTrue(copy.contains("d80d08788700d80d"), copy);
        assertTrue(copy.contains("d80d407a8700d80d"), copy);
        // An executable that was already changed, or is not this one, is left alone.
        assertSame(result, CaptionSize.apply(result));
    }
}
