package dev.cek32.bo2launcher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class IntroVideosTest {

    private static final String ORIGINAL =
            "PlayMovie=1\r\nLogoMovie1=\"movies\\eidos\"\r\nLogoMovie2=\"movies\\crystal\"\r\nIntroMovie1=\"x\"\r\n";

    @TempDir Path temp;

    @Test
    void hidesOnlyTheLogosAndRestoresThem() throws IOException {
        Path file = temp.resolve("DATA/game.erg");
        Files.createDirectories(file.getParent());
        Files.writeString(file, ORIGINAL);
        IntroVideos videos = new IntroVideos(temp);
        videos.setSkipped(true);
        assertTrue(videos.isSkipped());
        assertEquals(ORIGINAL.replace("LogoMovie", "XogoMovie"), Files.readString(file));
        videos.setSkipped(false);
        assertEquals(ORIGINAL, Files.readString(file));
    }
}
