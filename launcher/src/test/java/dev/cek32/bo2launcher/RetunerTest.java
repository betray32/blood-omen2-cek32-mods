package dev.cek32.bo2launcher;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class RetunerTest {

    @TempDir Path temp;
    Path archive;
    Retuner retuner;

    @BeforeEach
    void setUp() throws IOException {
        Path patch = Files.createDirectories(temp.resolve("launcher/retuner")).resolve("faster-sucking.patch");
        Files.writeString(patch, "file sl01.big 6\nvalue 1 6262 5858\nvalue 4 65 59\n");
        archive = Files.createDirectories(temp.resolve("game/DATA")).resolve("sl01.big");
        Files.writeString(archive, "abbdef");
        retuner = new Retuner(temp.resolve("launcher"), temp.resolve("game"));
    }

    @Test
    void changesAndRestoresTheValues() throws IOException {
        retuner.setEnabled(true);
        assertEquals("aXXdYf", Files.readString(archive));
        assertTrue(retuner.isEnabled());
        retuner.setEnabled(false);
        assertEquals("abbdef", Files.readString(archive));
    }

    @Test
    void finishesAnInterruptedChange() throws IOException {
        Files.writeString(archive, "aXXdef");
        assertTrue(retuner.isSupported());
        assertFalse(retuner.isEnabled());
        retuner.setEnabled(false);
        assertEquals("abbdef", Files.readString(archive));
    }

    @Test
    void leavesOtherVersionsAlone() throws IOException {
        Files.writeString(archive, "aZZdef");
        assertFalse(retuner.isSupported());
        assertThrows(IOException.class, () -> retuner.setEnabled(true));
        assertEquals("aZZdef", Files.readString(archive));
    }
}
