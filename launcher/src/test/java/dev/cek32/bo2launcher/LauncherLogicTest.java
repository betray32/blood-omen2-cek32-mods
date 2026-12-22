package dev.cek32.bo2launcher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LauncherLogicTest {

    @Test
    void writesToTheKeyThatAlreadyHoldsTheResolution() throws IOException {
        List<List<String>> calls = new ArrayList<>();
        String key = "HKEY_CURRENT_USER\\Software\\Crystal Dynamics\\Blood Omen 2\\2.0";
        CommandRunner fake = command -> {
            calls.add(command);
            return new CommandRunner.Result(0, key + "\r\n    ScreenWidth    REG_DWORD    0x400\r\n");
        };
        new RegistryVideoSettings(fake).write(Resolution.QHD);
        assertEquals(List.of("reg", "add", key, "/v", "ScreenWidth", "/t", "REG_DWORD", "/d", "2560", "/f"),
                calls.get(1));
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void roundTripsThroughTheRealRegistry() throws Exception {
        String root = "HKCU\\Software\\BO2LauncherTest";
        CommandRunner runner = CommandRunner.system();
        try {
            RegistryVideoSettings video = new RegistryVideoSettings(runner, root);
            video.write(Resolution.QHD);
            assertEquals(Resolution.QHD, video.read().orElseThrow());
        } finally {
            runner.run(List.of("reg", "delete", root, "/f"));
        }
    }

    @Test
    void offersOnlyResolutionsTheMonitorSupports() {
        List<Resolution> choices = Resolution.choices(List.of(new Resolution(1920, 1080)));
        assertEquals(new Resolution(1920, 1080), choices.get(0));
        assertFalse(choices.contains(Resolution.QHD));
    }

    @Test
    void keepsSteamArgumentsAndAddsSetup() {
        GameCommand game = GameCommand.from(new String[] {"bo2.exe", "-x"});
        assertEquals(List.of("bo2.exe", "-x", "-setup"), game.withSetup(true));
    }
}
