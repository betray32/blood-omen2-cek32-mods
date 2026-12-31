package dev.cek32.bo2launcher;

import dev.cek32.bo2launcher.Controller.Button;
import dev.cek32.bo2launcher.Controller.Look;
import dev.cek32.bo2launcher.Controller.Move;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ButtonPromptsTest {

    private static final List<String> TEXTS = List.of("default", "english", "french", "level_hints", "jumping",
            "press jump to jump, or press jump twice", "between", "press \\x to jump, or press \\x twice");
    private static final Controller XBOX = new Controller(Look.XBOX, Map.of(Move.JUMP, Button.WEST));

    @TempDir Path game;
    Path level;
    ButtonPrompts prompts;

    @BeforeEach
    void setUp() throws IOException {
        level = Files.createDirectories(game.resolve("DATA")).resolve("sl01.big");
        Files.write(level, archive());
        prompts = new ButtonPrompts(game);
    }

    /** One hint in English (table 1) and French (table 2). */
    private static byte[] archive() {
        ByteBuffer out = ByteBuffer.allocate(1000).order(ByteOrder.LITTLE_ENDIAN);
        out.put(ascii("goefile\0")).putInt(0).putInt(1).put(ascii("symlist\0")).putInt(0).putInt(0).putInt(TEXTS.size());
        TEXTS.forEach(text -> out.put(ascii(text + "\0")));
        for (int language = 1; language <= 2; language++) {
            out.put(ascii("strtable")).putInt(0).putInt(0).putShort((short) 3).putShort((short) language);
            out.put(ascii("symlist\0")).putInt(0).putInt(0).putInt(2);
            out.putShort((short) 4).putShort((short) (language == 1 ? 5 : 7));
            out.put(ascii("default\0")).putInt(20).putInt(1).putInt(2);
            out.putShort((short) 7).putShort((short) 0).putShort((short) 1).putShort((short) -1);
        }
        return out.array();
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }

    private String content() throws IOException {
        return Files.readString(level, StandardCharsets.ISO_8859_1);
    }

    @Test
    void translatesWithThePlayersButton() throws IOException {
        prompts.apply("es", XBOX);
        assertTrue(content().contains("\0jumping\0pulsa \\q para saltar\0between\0#"));
        assertEquals(1000, Files.size(level));
    }

    @Test
    void englishAndWords() throws IOException {
        prompts.apply("en", XBOX);
        assertTrue(content().contains("press \\q to jump, or press \\q twice"));
        prompts.apply("es", null);
        assertTrue(content().contains("pulsa salto para saltar"));
    }

    @Test
    void theOriginalComesBackExactly() throws IOException {
        prompts.apply("es", XBOX);
        prompts.apply("en", null);
        prompts.restore();
        assertArrayEquals(archive(), Files.readAllBytes(level));
        assertEquals(List.of(level), Files.list(level.getParent()).toList());
    }

    @Test
    void appliesAgainAfterSteamRepairsTheFile() throws IOException {
        prompts.apply("es", XBOX);
        Files.write(level, archive());
        Files.setLastModifiedTime(level, java.nio.file.attribute.FileTime.fromMillis(1000));
        prompts.apply("es", XBOX);
        assertTrue(content().contains("pulsa \\q para saltar"));
    }

    @Test
    void aTableWithoutHintsIsLeftAlone() throws IOException {
        byte[] archive = archive();
        // The first row of each table no longer looks like one.
        for (int at = 0; at < archive.length - 8; at++) {
            if (archive[at] == 7 && archive[at + 1] == 0 && archive[at + 6] == -1 && archive[at + 7] == -1) {
                archive[at] = 0;
            }
        }
        Files.write(level, archive);
        prompts.apply("es", XBOX);
        assertArrayEquals(archive, Files.readAllBytes(level));
    }
}
