package dev.cek32.bo2launcher;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static dev.cek32.bo2launcher.Textures.Part.LETTERS;
import static dev.cek32.bo2launcher.Textures.Part.TEXTURES;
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
        Files.createDirectories(temp.resolve("launcher/textures/cek32-letters"));
        game = Files.createDirectories(temp.resolve("game"));
        textures = new Textures(temp.resolve("launcher"), game);
    }

    @Test
    void leavesNothingBehind() throws IOException {
        assertTrue(textures.enabled().isEmpty());
        textures.enable(Set.of(TEXTURES));
        assertEquals(Set.of(TEXTURES), textures.enabled());
        String source = Files.readString(game.resolve("cek32-textures/source.txt")).strip();
        assertTrue(Files.exists(Path.of(source, "a.dds")));
        Files.writeString(game.resolve("cek32-textures/log.txt"), "written by the DLL");
        textures.enable(Set.of());
        assertFalse(Files.exists(game.resolve("d3d9.dll")));
        assertFalse(Files.exists(game.resolve("cek32-textures")));
    }

    @Test
    void eachPartHasItsOwnSwitch() throws IOException {
        for (Set<Textures.Part> parts : List.of(Set.of(LETTERS), Set.of(TEXTURES, LETTERS), Set.of(TEXTURES),
                Set.<Textures.Part>of())) {
            textures.enable(parts);
            assertEquals(parts, textures.enabled());
            assertEquals(!parts.isEmpty(), Files.exists(game.resolve("d3d9.dll")));
        }
    }

    @Test
    void replacesAnOlderVersionOfItsDll() throws IOException {
        Files.writeString(game.resolve("d3d9.dll"), "older, for cek32-textures");
        textures.enable(Set.of(TEXTURES));
        assertEquals("ours, for cek32-textures", Files.readString(game.resolve("d3d9.dll")));
    }

    @Test
    void recognisesTheVersionWithoutItsName() throws IOException {
        textures.enable(Set.of(LETTERS));
        Files.writeString(game.resolve("d3d9.dll"), "nameless");
        assertEquals(Set.of(LETTERS), textures.enabled());
        textures.enable(Set.of());
        assertFalse(Files.exists(game.resolve("d3d9.dll")));
    }

    @Test
    void neverTouchesSomeoneElsesDll() throws IOException {
        Files.writeString(game.resolve("d3d9.dll"), "another");
        assertTrue(textures.available().isEmpty());
        textures.enable(Set.of(TEXTURES));
        textures.enable(Set.of());
        assertEquals("another", Files.readString(game.resolve("d3d9.dll")));
    }

    @Test
    void unavailableWithoutBundledTextures() throws IOException {
        assertTrue(new Textures(temp.resolve("nothing"), game).available().isEmpty());
    }
}
