package dev.cek32.bo2launcher;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class RevampedTest {

    @TempDir Path temp;
    Path installed;
    Revamped revamped;

    @BeforeEach
    void setUp() throws IOException {
        Path bundled = Files.createDirectories(temp.resolve("launcher/revamped"));
        Files.writeString(bundled.resolve("d3d8.dll"), "patch");
        Files.writeString(bundled.resolve("license.txt"), "license");
        installed = Files.createDirectories(temp.resolve("game")).resolve("d3d8.dll");
        revamped = new Revamped(temp.resolve("launcher"), temp.resolve("game"));
    }

    @Test
    void installsAndRemovesItsOwnFile() throws IOException {
        revamped.setEnabled(true);
        assertEquals("patch", Files.readString(installed));
        assertTrue(Files.exists(installed.resolveSibling("re-vamped-license.txt")));
        revamped.setEnabled(false);
        assertFalse(Files.exists(installed));
    }

    @Test
    void neverTouchesSomeoneElsesDll() throws IOException {
        Files.writeString(installed, "another wrapper");
        assertFalse(revamped.canToggle());
        revamped.setEnabled(false);
        assertEquals("another wrapper", Files.readString(installed));
    }
}
