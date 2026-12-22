package dev.cek32.bo2launcher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TextLanguageTest {

    private static final String BEFORE = "goefile\0\u00ffdefault\0english\0french\0italian\0german\0spanish\0tail";

    @TempDir Path temp;

    @Test
    void swapsTheNamesAndRestoresThem() throws IOException {
        Path file = write(BEFORE);
        TextLanguage language = new TextLanguage(temp);
        language.apply("es");
        language.apply("es");
        assertEquals("goefile\0\u00ffdefault\0spanish\0french\0italian\0german\0english\0tail", read(file));
        language.apply("en");
        assertEquals(BEFORE, read(file));
    }

    @Test
    void leavesUnknownFilesAlone() throws IOException {
        Path file = write("something else");
        TextLanguage language = new TextLanguage(temp);
        assertFalse(language.isSupported());
        assertThrows(IOException.class, () -> language.apply("es"));
        assertEquals("something else", read(file));
    }

    private Path write(String content) throws IOException {
        Path file = temp.resolve("DATA/Code.big");
        Files.createDirectories(file.getParent());
        return Files.writeString(file, content, java.nio.charset.StandardCharsets.ISO_8859_1);
    }

    private static String read(Path file) throws IOException {
        return Files.readString(file, java.nio.charset.StandardCharsets.ISO_8859_1);
    }
}
