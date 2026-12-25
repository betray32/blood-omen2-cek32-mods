package dev.cek32.bo2launcher;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TexturesTest {

    @TempDir Path temp;
    Path game;
    Textures textures;

    @BeforeEach
    void setUp() throws IOException {
        Path folder = Files.createDirectories(temp.resolve("launcher/textures/cek32-textures"));
        Files.writeString(folder.resolveSibling("d3d9.dll"), "ours, for cek32-textures");
        Files.writeString(folder.resolve("a.dds"), "texture");
        game = Files.createDirectories(temp.resolve("game"));
        textures = new Textures(temp.resolve("launcher"), game);
    }

    @Test
    void leavesNothingBehind() throws IOException {
        assertFalse(textures.isEnabled());
        textures.setEnabled(true);
        assertTrue(textures.isEnabled());
        String source = Files.readString(game.resolve("cek32-textures/source.txt"));
        assertTrue(Files.exists(Path.of(source, "a.dds")));
        Files.writeString(game.resolve("cek32-textures/log.txt"), "written by the DLL");
        textures.setEnabled(false);
        assertFalse(Files.exists(game.resolve("d3d9.dll")));
        assertFalse(Files.exists(game.resolve("cek32-textures")));
    }

    @Test
    void replacesAnOlderVersionOfItsDll() throws IOException {
        Files.writeString(game.resolve("d3d9.dll"), "older, for cek32-textures");
        textures.setEnabled(true);
        assertEquals("ours, for cek32-textures", Files.readString(game.resolve("d3d9.dll")));
    }

    @Test
    void neverTouchesSomeoneElsesDll() throws IOException {
        Files.writeString(game.resolve("d3d9.dll"), "another");
        assertFalse(textures.isSupported());
        textures.setEnabled(true);
        textures.setEnabled(false);
        assertEquals("another", Files.readString(game.resolve("d3d9.dll")));
    }

    @Test
    void unavailableWithoutBundledTextures() throws IOException {
        assertFalse(new Textures(temp.resolve("nothing"), game).isSupported());
    }
}
