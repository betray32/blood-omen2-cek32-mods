package dev.cek32.bo2launcher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class LauncherLogicTest {

    private static final DisplayMode QHD_60 = new DisplayMode(111, 2560, 1440, 60, 22);

    @Test
    void writesToTheKeyThatAlreadyHoldsTheResolution() throws IOException {
        List<List<String>> calls = new ArrayList<>();
        String key = "HKEY_CURRENT_USER\\Software\\Crystal Dynamics\\Blood Omen 2\\2.0";
        CommandRunner fake = command -> {
            calls.add(command);
            return new CommandRunner.Result(0, key + "\r\n    ScreenWidth    REG_DWORD    0x400\r\n");
        };
        new RegistryVideoSettings(fake).write(QHD_60);
        assertTrue(calls.contains(
                List.of("reg", "add", key, "/v", "ScreenWidth", "/t", "REG_DWORD", "/d", "2560", "/f")));
        assertTrue(calls.contains(
                List.of("reg", "add", key, "/v", "RefreshRate", "/t", "REG_DWORD", "/d", "60", "/f")));
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void roundTripsThroughTheRealRegistry() throws Exception {
        String root = "HKCU\\Software\\BO2LauncherTest";
        CommandRunner runner = CommandRunner.system();
        try {
            RegistryVideoSettings video = new RegistryVideoSettings(runner, root);
            video.write(QHD_60);
            assertEquals(Resolution.QHD, video.read().orElseThrow());
        } finally {
            runner.run(List.of("reg", "delete", root, "/f"));
        }
    }

    @Test
    void picksOneModePerResolutionPreferringSixtyHertz() {
        List<DisplayMode> modes = GameModes.best("""
                5 640 480 60 22
                15 800 600 144 22
                108 2560 1440 144 22
                110 2560 1440 59 22
                111 2560 1440 60 22
                noise
                """);
        assertEquals(List.of(QHD_60, new DisplayMode(15, 800, 600, 144, 22)), modes);
    }

    @Test
    void findsTheGameInAnotherSteamLibrary(@TempDir Path temp) throws IOException {
        Path library = temp.resolve("library");
        Path exe = library.resolve("steamapps/common/Blood Omen 2 Legacy of Kain/bo2.exe");
        Files.createDirectories(exe.getParent());
        Files.createFile(exe);
        Path steam = temp.resolve("steam");
        Files.createDirectories(steam.resolve("steamapps"));
        Files.writeString(steam.resolve("steamapps/libraryfolders.vdf"),
                "\"path\"\t\t\"" + library.toString().replace("\\", "\\\\") + "\"");
        assertEquals(exe, SteamInstall.findGame(steam).orElseThrow());
    }

    @Test
    void asksThePlayerOnlyUntilTheGameIsRemembered(@TempDir Path temp) throws IOException {
        Path exe = Files.createFile(temp.resolve("bo2.exe"));
        assertEquals(exe, GameLocator.locate(exe.toString(), Optional.empty(), found -> fail("asked")).orElseThrow());
        assertEquals(exe, GameLocator.locate(null, Optional.of(exe), found -> found).orElseThrow());
        assertEquals(exe, GameLocator.locate("gone", Optional.empty(), found -> Optional.of(exe)).orElseThrow());
        assertTrue(GameLocator.locate(null, Optional.empty(), found -> found).isEmpty());
        Path other = Files.createFile(temp.resolve("other.exe"));
        assertThrows(IOException.class,
                () -> GameLocator.locate(null, Optional.empty(), found -> Optional.of(other)));
    }

    @Test
    void scansForEveryCopyWithTheLaunchedOneFirst(@TempDir Path temp) throws IOException {
        Path gog = temp.resolve("GOG Games/Blood Omen 2/bo2.exe");
        Path launched = temp.resolve("elsewhere/bo2.exe");
        for (Path exe : List.of(gog, launched)) {
            Files.createDirectories(exe.getParent());
            Files.createFile(exe);
        }
        assertEquals(List.of(launched, gog),
                GameScanner.scan(Optional.of(launched), Optional.empty(), List.of(temp)));
        assertEquals(List.of(gog), GameScanner.scan(Optional.empty(), Optional.empty(), List.of(temp)));
    }

    @Test
    void everyLanguageHasTheSameTexts() {
        for (String language : Strings.LANGUAGES) {
            assertEquals(Strings.load("en").keySet(), Strings.load(language).keySet(), language);
        }
    }

    @Test
    void writesOptionsAndRaisesAnisotropyWhenChosen() throws IOException {
        List<List<String>> calls = new ArrayList<>();
        CommandRunner fake = command -> {
            calls.add(command);
            return new CommandRunner.Result(0, "");
        };
        new RegistryVideoSettings(fake, "HKCU\\Test")
                .writeOptions(java.util.Map.of(GameOption.FILTER, 3));
        assertTrue(calls.contains(
                List.of("reg", "add", "HKCU\\Test", "/v", "MaxAnisotropy", "/t", "REG_DWORD", "/d", "16", "/f")));
    }

    @Test
    void keepsSteamArgumentsAndAddsSetup() throws IOException {
        GameCommand game = GameCommand.from(new String[] {"old.exe", "-x"}, Path.of("bo2.exe"));
        assertEquals(List.of("bo2.exe", "-x", "-setup"), game.withSetup(true));
    }
}
