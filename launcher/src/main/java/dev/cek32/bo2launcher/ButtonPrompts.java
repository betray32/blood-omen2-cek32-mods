package dev.cek32.bo2launcher;

import dev.cek32.bo2launcher.Controller.Button;
import dev.cek32.bo2launcher.Controller.Look;
import dev.cek32.bo2launcher.Controller.Move;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The hints shown while playing ("press jump to jump"), in the chosen language and with the
 * player's own buttons. Every byte replaced is kept in {@code DATA/cek32-hints.bin}.
 */
final class ButtonPrompts {

    enum Style {
        /** The game's own hints, untouched. */
        ORIGINAL,
        /** The buttons of the controller in use, or words without one. */
        AUTOMATIC, XBOX, PLAYSTATION, WORDS;

        @Override
        public String toString() {
            return Strings.get("prompts." + name());
        }
    }

    private static final int VERSION = 1;

    private record Range(int offset, byte[] before, byte[] after) {}

    private record Changed(String file, long size, List<Range> ranges) {}

    private record State(String key, List<Changed> files) {}

    private final Path data;
    private final Path record;

    ButtonPrompts(Path gameDir) {
        this.data = gameDir.resolve("DATA");
        this.record = data.resolve("cek32-hints.bin");
    }

    boolean isSupported() {
        return Files.isRegularFile(data.resolve("sl01.big"));
    }

    /** @param controller null for words */
    void apply(String language, Controller controller) throws IOException {
        String wanted = VERSION + "|" + language + "|" + controller;
        State state = read();
        if (state.key().equals(wanted + times(state.files()))) {
            return;
        }
        restore();
        Map<Move, String> names = names(controller);
        List<Changed> changes = new ArrayList<>();
        for (Path file : archives()) {
            byte[] before = Files.readAllBytes(file);
            LevelHints.translate(level(file), before, language, names)
                    .ifPresent(after -> changes.add(changed(file, before, after)));
        }
        Path code = data.resolve("Code.big");
        if (controller != null && Files.isRegularFile(code)) {
            byte[] before = Files.readAllBytes(code);
            int font = ButtonIcons.find(before);
            if (font >= 0) {
                byte[] after = before.clone();
                ButtonIcons.draw(after, font + 128, controller.look(), controller.buttons().values());
                if (!Arrays.equals(before, after)) {
                    changes.add(changed(code, before, after));
                }
            }
        }
        // Written before the game is touched, so it can be put back even if this is interrupted.
        write(new State("", changes));
        for (Changed change : changes) {
            replace(change, true);
        }
        write(new State(wanted + times(changes), changes));
    }

    void restore() throws IOException {
        for (Changed change : read().files()) {
            replace(change, false);
        }
        Files.deleteIfExists(record);
    }

    private static Map<Move, String> names(Controller controller) {
        Map<Move, String> names = new EnumMap<>(Move.class);
        if (controller != null) {
            Map<Button, String> codes = ButtonIcons.codes(controller.buttons().values());
            controller.buttons().forEach((move, button) ->
                    Optional.ofNullable(codes.get(button)).ifPresent(code -> names.put(move, code)));
        }
        return names;
    }

    /** Ranges that hold neither the old nor the new bytes were changed by something else, and stay. */
    private void replace(Changed change, boolean forward) throws IOException {
        Path file = data.resolve(change.file());
        if (!Files.isRegularFile(file) || Files.size(file) != change.size()) {
            return;
        }
        try (RandomAccessFile out = new RandomAccessFile(file.toFile(), "rw")) {
            for (Range range : change.ranges()) {
                byte[] current = new byte[range.before().length];
                out.seek(range.offset());
                out.readFully(current);
                if (Arrays.equals(current, forward ? range.before() : range.after())) {
                    out.seek(range.offset());
                    out.write(forward ? range.after() : range.before());
                }
            }
        }
    }

    private static Changed changed(Path file, byte[] before, byte[] after) {
        List<Range> ranges = new ArrayList<>();
        int at = 0;
        while ((at = differs(before, after, at)) >= 0) {
            int end = at + 1;
            // Differences close to each other are kept as one.
            for (int next = end; next < Math.min(before.length, end + 64); next++) {
                if (before[next] != after[next]) {
                    end = next + 1;
                }
            }
            ranges.add(new Range(at, Arrays.copyOfRange(before, at, end), Arrays.copyOfRange(after, at, end)));
            at = end;
        }
        return new Changed(file.getFileName().toString(), before.length, ranges);
    }

    private static int differs(byte[] a, byte[] b, int from) {
        int found = Arrays.mismatch(a, from, a.length, b, from, b.length);
        return found < 0 ? -1 : from + found;
    }

    private List<Path> archives() throws IOException {
        try (Stream<Path> files = Files.list(data)) {
            return files.filter(f -> f.toString().toLowerCase().endsWith(".big"))
                    .filter(f -> !f.getFileName().toString().equalsIgnoreCase("Code.big")).sorted().toList();
        }
    }

    private static String level(Path file) {
        String name = file.getFileName().toString().toLowerCase();
        return name.substring(0, name.length() - ".big".length());
    }

    /** Notices files that Steam or the player put back. */
    private String times(List<Changed> files) throws IOException {
        StringBuilder times = new StringBuilder();
        for (Changed change : files) {
            Path file = data.resolve(change.file());
            times.append('|').append(Files.exists(file) ? Files.getLastModifiedTime(file).toMillis() : 0);
        }
        return times.toString();
    }

    private State read() throws IOException {
        if (!Files.isRegularFile(record)) {
            return new State("", List.of());
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(Files.readAllBytes(record)))) {
            String key = in.readUTF();
            List<Changed> files = new ArrayList<>();
            for (int left = in.readInt(); left > 0; left--) {
                String name = in.readUTF();
                long size = in.readLong();
                List<Range> ranges = new ArrayList<>();
                for (int count = in.readInt(); count > 0; count--) {
                    int offset = in.readInt();
                    int length = in.readInt();
                    ranges.add(new Range(offset, in.readNBytes(length), in.readNBytes(length)));
                }
                files.add(new Changed(name, size, ranges));
            }
            return new State(key, files);
        }
    }

    private void write(State state) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeUTF(state.key());
        out.writeInt(state.files().size());
        for (Changed change : state.files()) {
            out.writeUTF(change.file());
            out.writeLong(change.size());
            out.writeInt(change.ranges().size());
            for (Range range : change.ranges()) {
                out.writeInt(range.offset());
                out.writeInt(range.before().length);
                out.write(range.before());
                out.write(range.after());
            }
        }
        Path temporary = record.resolveSibling("cek32-hints.new");
        Files.write(temporary, bytes.toByteArray());
        Files.move(temporary, record, StandardCopyOption.REPLACE_EXISTING);
    }

    /** What the launcher needs to know to follow a choice of the player. */
    static void set(Path gameDir, CommandRunner runner, Style style, String language) throws IOException {
        ButtonPrompts prompts = new ButtonPrompts(gameDir);
        if (style == Style.ORIGINAL) {
            prompts.restore();
        } else if (prompts.isSupported()) {
            Look look = switch (style) {
                case XBOX -> Look.XBOX;
                case PLAYSTATION -> Look.PLAYSTATION;
                default -> null;
            };
            prompts.apply(language, style == Style.WORDS ? null : Controller.find(runner, gameDir, look));
        }
    }
}
