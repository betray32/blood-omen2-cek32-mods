package dev.cek32.bo2launcher;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class SubtitlesTest {

    private static final byte[] ORIGINAL = "0123456789".getBytes(StandardCharsets.US_ASCII);

    @TempDir Path temp;
    Path exe;
    Path text;
    Subtitles subtitles;

    @BeforeEach
    void setUp() throws IOException {
        Path source = temp.resolve("launcher/subtitles");
        Files.createDirectories(source.resolve("es"));
        Files.writeString(source.resolve("bo2pl.patch"), "BO2PL-PATCH 1\nrange 2 2 0 4142\n");
        Files.writeString(source.resolve("es/sl02.cnv"), "key_01 \"kain\"\n¿así?\n");
        exe = Files.createDirectories(temp.resolve("game")).resolve("bo2.exe");
        text = temp.resolve("game/DATA/texts/sl02.cnv");
        Files.write(exe, ORIGINAL);
        subtitles = new Subtitles(temp.resolve("launcher"), temp.resolve("game"), Subtitles.sha256(ORIGINAL));
    }

    @Test
    void patchesAndRestoresTheGame() throws IOException {
        subtitles.enable("es", CaptionSize.DEFAULT);
        subtitles.enable("es", CaptionSize.DEFAULT);
        assertEquals("01AB456789", Files.readString(exe));
        assertEquals("key_01 \"kain\"\r\nYasU?\r\n", Files.readString(text));
        assertTrue(subtitles.isSupported());
        subtitles.disable();
        assertArrayEquals(ORIGINAL, Files.readAllBytes(exe));
        assertFalse(Files.exists(text));
    }

    @Test
    void raisesTheCaptionsAboveTheCinematicBar() throws IOException {
        Path settings = Files.createDirectories(temp.resolve("game/DATA")).resolve("Code.big");
        String original = "before" + Subtitles.captionSettings(-0.9f) + "after";
        Files.writeString(settings, original, StandardCharsets.ISO_8859_1);
        subtitles.enable("es", CaptionSize.DEFAULT);
        assertEquals("before" + Subtitles.captionSettings(-0.8f) + "after",
                Files.readString(settings, StandardCharsets.ISO_8859_1));
        subtitles.disable();
        assertEquals(original, Files.readString(settings, StandardCharsets.ISO_8859_1));
    }

    @Test
    void refusesAnUnknownExecutable() throws IOException {
        Files.writeString(exe, "another version");
        assertFalse(subtitles.isSupported());
        assertThrows(IOException.class, () -> subtitles.enable("es", CaptionSize.DEFAULT));
        assertEquals("another version", Files.readString(exe));
    }

    @Test
    void shippedTextsAreValidAndMatchBetweenLanguages() throws IOException {
        assertEquals(keys("en"), keys("es"));
    }

    private static List<String> keys(String language) throws IOException {
        try (Stream<Path> files = Files.list(Path.of("../subtitles", language))) {
            return files.sorted().flatMap(file -> {
                try {
                    String content = Files.readString(file).replace("\r", "");
                    Subtitles.encode(content);
                    return Stream.of(content.strip().split("\n\n")).map(record -> {
                        String[] lines = record.split("\n");
                        assertTrue(lines[0].matches("[a-z0-9_]+ \"[^\"]+\""), lines[0]);
                        assertTrue(lines.length > 1, lines[0]);
                        for (String line : lines) {
                            assertTrue(line.length() >= 3 && line.length() < 500, line);
                        }
                        return file.getFileName() + ":" + lines[0].split(" ")[0];
                    });
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }).toList();
        }
    }
}
