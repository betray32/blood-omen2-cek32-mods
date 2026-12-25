package dev.cek32.bo2launcher;

import dev.cek32.bo2launcher.Controller.Button;
import dev.cek32.bo2launcher.Controller.Look;
import dev.cek32.bo2launcher.Controller.Move;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ControllerTest {

    private static final String XBOX = "5E04FF02000000000000504944564944";
    private static final String SONY = "4C05E60C000000000000504944564944";
    private static final String REAL_XBOX = "USB\\VID_045E&PID_0B12\\1";
    private static final String REAL_SONY = "HID\\{00001124-0000}_VID&0002054C_PID&0CE6\\1";

    @TempDir Path game;

    private Controller find(String device, String connected, Look look) throws IOException {
        return Controller.find(command -> new CommandRunner.Result(0, command.get(0).equals("reg")
                ? "    InputDevice    REG_BINARY    " + device : connected), game, look);
    }

    @Test
    void theRealControllerDecidesTheLook() throws IOException {
        assertEquals(Look.XBOX, find(XBOX, REAL_XBOX, null).look());
        assertEquals(Look.PLAYSTATION, find(XBOX, "HID\\VID_045E&PID_02FF&IG_00\\1\n" + REAL_SONY, null).look());
        assertEquals(Look.PLAYSTATION, find(SONY, "", null).look());
        assertEquals(Look.PLAYSTATION, find(XBOX, REAL_XBOX, Look.PLAYSTATION).look());
    }

    @Test
    void noControllerWhenTheGameUsesTheKeyboard() throws IOException {
        assertNull(find("612B1D6FA0D5CF11BFC7444553540000", REAL_XBOX, null));
    }

    @Test
    void buttonsAreNumberedDifferentlyOnEachBrand() throws IOException {
        assertEquals(Button.WEST, find(XBOX, "", null).buttons().get(Move.JUMP));
        assertEquals(Button.EAST, find(SONY, "", null).buttons().get(Move.JUMP));
    }

    @Test
    void followsTheButtonsThePlayerChose() throws IOException {
        ByteBuffer config = ByteBuffer.allocate(0x310).order(ByteOrder.LITTLE_ENDIAN);
        config.put(java.util.HexFormat.of().parseHex(XBOX));
        for (int move = 0; move < 15; move++) {
            config.putInt(move).putInt(move == 0 ? 0x100 : 0x42D).putInt(0);
        }
        Files.write(game.resolve("settings.cfg"), config.array());
        Controller controller = find(XBOX, "", null);
        assertEquals(java.util.Map.of(Move.JUMP, Button.SOUTH), controller.buttons());
    }
}
