package dev.cek32.bo2launcher;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Switches on the caption system hidden in the PC game, using the patch by Grupa Polonizacyjna
 * Nosgothica (MIT), and installs the caption texts. Only the exact known {@code bo2.exe} is
 * patched; the original is kept next to it and put back when subtitles are turned off.
 */
public final class Subtitles {

    static final String SUPPORTED_EXE = "4abee85a1da1b2c2ae9764a53cc34a8f6ec3f496e5ce6fd8a918af79bf0f9ade";

    // The game font has no upper case: it draws accented letters at the codes A-Z.
    private static final String ACCENTED = "çüéâäàßêëèïîìôöòûùáíóúñ¿¡";
    private static final String CODES = "ABCDEFGHIJKLMNOPQRTUVWXYZ";
    private static final String PLAIN = "abcdefghijklmnopqrstuvwxyz0123456789 !%'()+,-./:;?";

    // Caption settings in DATA/Code.big: maxTime, lineBottom, leftIndent, rightIndent, label gap.
    // lineBottom is the screen height of the last line, from -1 (bottom edge) to 1 (top). At the
    // game's own -0.9 the black cinematic bar cuts through captions of more than one line.
    private static final float GAME_HEIGHT = -0.9f;
    private static final float RAISED_HEIGHT = -0.8f;

    private record Range(int offset, byte[] bytes) {}

    private final Path source;
    private final Path exe;
    private final Path backup;
    private final Path texts;
    private final Path settings;
    private final String supportedExe;

    public Subtitles(Path launcherDir, Path gameDir) {
        this(launcherDir, gameDir, SUPPORTED_EXE);
    }

    Subtitles(Path launcherDir, Path gameDir, String supportedExe) {
        this.source = launcherDir.resolve("subtitles");
        this.exe = gameDir.resolve("bo2.exe");
        this.backup = gameDir.resolve("bo2.exe.original");
        this.texts = gameDir.resolve("DATA").resolve("texts");
        this.settings = gameDir.resolve("DATA").resolve("Code.big");
        this.supportedExe = supportedExe;
    }

    public boolean isSupported() throws IOException {
        return Files.isRegularFile(source.resolve("bo2pl.patch")) && Files.isRegularFile(exe)
                && (isOriginal(exe) || isEnabled() && isOriginal(backup));
    }

    public boolean isEnabled() throws IOException {
        if (!Files.isRegularFile(source.resolve("bo2pl.patch")) || !Files.isRegularFile(exe)) {
            return false;
        }
        byte[] data = Files.readAllBytes(exe);
        return ranges().stream().allMatch(r -> r.offset() + r.bytes().length <= data.length
                && Arrays.equals(data, r.offset(), r.offset() + r.bytes().length, r.bytes(), 0, r.bytes().length));
    }

    public void enable(String language, int captionSize) throws IOException {
        if (!isSupported()) {
            throw new IOException("Subtitles do not support this version of bo2.exe.");
        }
        removeTexts();
        Files.createDirectories(texts);
        for (Path file : packFiles(language)) {
            Files.write(texts.resolve(file.getFileName()), encode(Files.readString(file)));
        }
        setHeight(RAISED_HEIGHT);
        // Always built from the untouched game, so an older patch of the launcher is brought up to date.
        byte[] current = Files.readAllBytes(exe);
        boolean untouched = isOriginal(exe);
        byte[] data = untouched ? current.clone() : Files.readAllBytes(backup);
        for (Range range : ranges()) {
            System.arraycopy(range.bytes(), 0, data, range.offset(), range.bytes().length);
        }
        data = CaptionSize.apply(data, captionSize);
        if (Arrays.equals(data, current)) {
            return;
        }
        if (untouched) {
            Files.copy(exe, backup, StandardCopyOption.REPLACE_EXISTING);
        }
        replaceExe(data);
    }

    public void disable() throws IOException {
        setHeight(GAME_HEIGHT);
        if (!isEnabled()) {
            return;
        }
        if (!isOriginal(backup)) {
            throw new IOException("The original bo2.exe is missing. Use Steam's \"Verify integrity of game files\".");
        }
        replaceExe(Files.readAllBytes(backup));
        Files.delete(backup);
        removeTexts();
    }

    /** Changes only the caption height, and only where the surrounding settings are the known ones. */
    private void setHeight(float height) throws IOException {
        if (!Files.isRegularFile(settings)) {
            return;
        }
        // ISO-8859-1 maps every byte to one char, so string offsets are file offsets.
        String content = Files.readString(settings, StandardCharsets.ISO_8859_1);
        for (float current : new float[] {GAME_HEIGHT, RAISED_HEIGHT}) {
            int offset = content.indexOf(captionSettings(current));
            if (offset >= 0) {
                if (current != height) {
                    try (RandomAccessFile out = new RandomAccessFile(settings.toFile(), "rw")) {
                        out.seek(offset);
                        out.write(captionSettings(height).getBytes(StandardCharsets.ISO_8859_1));
                    }
                }
                return;
            }
        }
    }

    static String captionSettings(float height) {
        ByteBuffer bytes = ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN);
        bytes.putFloat(10f).putFloat(height).putFloat(0.075f).putFloat(0.075f).putFloat(0.05f);
        return new String(bytes.array(), StandardCharsets.ISO_8859_1);
    }

    /** Converts UTF-8 caption files to the game's codes. Keys, quotes and line breaks are kept. */
    static byte[] encode(String text) throws IOException {
        StringBuilder out = new StringBuilder();
        for (char c : text.replace("\r", "").toLowerCase(Locale.ROOT).toCharArray()) {
            int accent = ACCENTED.indexOf(c);
            if (accent >= 0) {
                out.append(CODES.charAt(accent));
            } else if (c == '\n') {
                out.append("\r\n");
            } else if (PLAIN.indexOf(c) >= 0 || c == '_' || c == '"') {
                out.append(c);
            } else {
                throw new IOException("The game font cannot draw '" + c + "'");
            }
        }
        return out.toString().getBytes(StandardCharsets.US_ASCII);
    }

    /** The same for a text inside the game's archives, where @, \\ and 0 have a meaning. */
    static byte[] encodeText(String text) throws IOException {
        StringBuilder out = new StringBuilder();
        for (char c : text.toLowerCase(Locale.ROOT).toCharArray()) {
            int accent = ACCENTED.indexOf(c);
            if (accent < 0 && PLAIN.indexOf(c) < 0 && "@\\\0".indexOf(c) < 0) {
                throw new IOException("The game font cannot draw '" + c + "'");
            }
            out.append(accent >= 0 ? CODES.charAt(accent) : c);
        }
        return out.toString().getBytes(StandardCharsets.US_ASCII);
    }

    /** Writes beside the game first, so an interrupted write cannot leave a broken bo2.exe. */
    private void replaceExe(byte[] data) throws IOException {
        Path temporary = exe.resolveSibling("bo2.exe.new");
        Files.write(temporary, data);
        Files.move(temporary, exe, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /** Removes only the files this launcher installs. */
    private void removeTexts() throws IOException {
        for (String language : List.of(TextLanguage.ENGLISH, TextLanguage.SPANISH)) {
            for (Path file : packFiles(language)) {
                Files.deleteIfExists(texts.resolve(file.getFileName()));
            }
        }
    }

    /** The pack's caption files; one in local/, made from the player's own game, replaces its namesake. */
    private List<Path> packFiles(String language) throws IOException {
        Map<String, Path> byName = new TreeMap<>();
        for (Path folder : List.of(source.resolve(language), source.resolve("local").resolve(language))) {
            if (Files.isDirectory(folder)) {
                try (Stream<Path> files = Files.list(folder)) {
                    files.filter(f -> f.toString().endsWith(".cnv"))
                            .forEach(f -> byName.put(f.getFileName().toString(), f));
                }
            }
        }
        return List.copyOf(byName.values());
    }

    /** Lines are "range offsetHex length crcOfOriginal newBytesHex". */
    private List<Range> ranges() throws IOException {
        List<Range> ranges = new ArrayList<>();
        for (String line : Files.readAllLines(source.resolve("bo2pl.patch"))) {
            String[] fields = line.strip().split(" ");
            if (fields[0].equals("range")) {
                ranges.add(new Range(Integer.parseInt(fields[1], 16), HexFormat.of().parseHex(fields[4])));
            }
        }
        if (ranges.isEmpty()) {
            throw new IOException("The subtitle patch is empty.");
        }
        return ranges;
    }

    private boolean isOriginal(Path file) throws IOException {
        return Files.isRegularFile(file) && sha256(Files.readAllBytes(file)).equals(supportedExe);
    }

    static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
