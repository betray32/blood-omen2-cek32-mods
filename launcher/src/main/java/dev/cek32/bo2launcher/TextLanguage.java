package dev.cek32.bo2launcher;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Switches the game's on-screen text between English and Spanish.
 *
 * <p>The Steam release already contains the official translations but always asks for "english".
 * {@code DATA/Code.big} starts with a list of symbol names that includes the languages, so swapping
 * the names "english" and "spanish" (same length) makes the game read the Spanish text. Voices are
 * not affected. Applying the original order undoes it.
 */
public final class TextLanguage {

    public static final String ENGLISH = "en";
    public static final String SPANISH = "es";

    private static final String ORIGINAL = "default\0english\0french\0italian\0german\0spanish\0";
    private static final String SWAPPED = "default\0spanish\0french\0italian\0german\0english\0";

    private final Path file;

    public TextLanguage(Path gameDir) {
        this.file = gameDir.resolve("DATA").resolve("Code.big");
    }

    /** False when the file is missing or is not the layout this patch knows. */
    public boolean isSupported() throws IOException {
        return Files.isRegularFile(file) && offset(read()) >= 0;
    }

    public void apply(String code) throws IOException {
        String content = read();
        int offset = offset(content);
        if (offset < 0) {
            throw new IOException("Unknown version of " + file + ", the language was not changed.");
        }
        String wanted = SPANISH.equals(code) ? SWAPPED : ORIGINAL;
        if (content.startsWith(wanted, offset)) {
            return;
        }
        try (RandomAccessFile out = new RandomAccessFile(file.toFile(), "rw")) {
            out.seek(offset);
            out.write(wanted.getBytes(StandardCharsets.ISO_8859_1));
        }
    }

    private String read() throws IOException {
        // ISO-8859-1 maps every byte to one char, so string offsets are file offsets.
        return Files.readString(file, StandardCharsets.ISO_8859_1);
    }

    private static int offset(String content) {
        int original = content.indexOf(ORIGINAL);
        return original >= 0 ? original : content.indexOf(SWAPPED);
    }
}
