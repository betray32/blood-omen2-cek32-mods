package dev.cek32.bo2launcher;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LanguagePacksTest {

    @TempDir Path temp;
    Path gameFile;
    LanguagePacks packs;

    @BeforeEach
    void setUp() throws IOException {
        gameFile = write("game/DATA/Code.big", "original");
        write("languages/es/DATA/Code.big", "español");
        packs = new LanguagePacks(temp.resolve("languages"), temp.resolve("game"), temp.resolve("state"));
    }

    @Test
    void appliesAndRestores() throws IOException {
        packs.apply("es");
        packs.apply("es"); // twice must not back up the translation as original
        assertEquals("español", Files.readString(gameFile));
        packs.apply("en");
        assertEquals("original", Files.readString(gameFile));
    }

    @Test
    void leavesFilesChangedByOthers() throws IOException {
        packs.apply("es");
        Files.writeString(gameFile, "actualización de Steam");
        assertEquals(1, packs.apply("en").size());
        assertEquals("actualización de Steam", Files.readString(gameFile));
    }

    @Test
    void rollsBackWhenThePackDoesNotMatchTheGame() throws IOException {
        write("languages/es/DATA/zzz.big", "no existe en el juego");
        assertThrows(IOException.class, () -> packs.apply("es"));
        assertEquals("original", Files.readString(gameFile));
    }

    @Test
    void rejectsMissingPack() throws IOException {
        assertFalse(packs.isAvailable("fr"));
        assertThrows(IOException.class, () -> packs.apply("fr"));
        assertEquals(List.of(), packs.apply("en"));
    }

    private Path write(String relative, String content) throws IOException {
        Path file = temp.resolve(relative);
        Files.createDirectories(file.getParent());
        return Files.writeString(file, content);
    }
}
