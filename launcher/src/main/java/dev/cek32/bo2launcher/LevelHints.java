package dev.cek32.bo2launcher;

import dev.cek32.bo2launcher.Controller.Move;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rewrites the hints of one level archive without changing its size. An archive starts with the
 * list of all its texts; the hints are tables, one per language, that refer to texts by number.
 * The other languages' texts are never shown, so their room is used for longer ones.
 */
final class LevelHints {

    private static final byte[] TEXTS = ascii("symlist\0");
    private static final byte[] TABLE = ascii("strtable");
    private static final byte[] ROWS = ascii("default\0");
    private static final int ENGLISH = 1;

    private static final Map<String, Move> WORDS = Map.of("jump", Move.JUMP, "bloodsuck", Move.BLOODSUCK,
            "use dark gift", Move.GIFT, "action", Move.ACTION, "square", Move.ACTION,
            "dark gift menu", Move.MENU, "autoface", Move.AUTOFACE, "block", Move.BLOCK);
    private static final Map<String, Move> CODES = Map.of("x", Move.JUMP, "g", Move.BLOODSUCK, "c", Move.GIFT,
            "q", Move.ACTION, "2", Move.MENU, "3", Move.AUTOFACE, "1", Move.BLOCK);
    private static final Pattern WORD = Pattern.compile("\\b(press(?:ing)?|hold)((?: |@n@c)+)"
            + "(dark gift menu|use dark gift|bloodsuck|autoface|action|square|block|jump)\\b");
    private static final Pattern CODE = Pattern.compile("\\\\([xgcq123])");
    private static final Pattern TOKEN = Pattern.compile("\\{(\\w+)}");

    /** Positions in the archive of the numbers of a table, and which ones are the name and text of each hint. */
    private record Table(int language, int numbers, List<int[]> rows) {}

    private LevelHints() {}

    /**
     * @param names what to show for each move instead of its name
     * @return the new archive, or nothing if it has no hints
     */
    static Optional<byte[]> translate(String level, byte[] archive, String language, Map<Move, String> names)
            throws IOException {
        ByteBuffer data = ByteBuffer.wrap(archive).order(ByteOrder.LITTLE_ENDIAN);
        int list = indexOf(archive, TEXTS, 0, Math.min(archive.length, 256));
        if (list < 0) {
            return Optional.empty();
        }
        int[] starts = new int[data.getInt(list + 16) + 1];
        starts[0] = list + 20;
        for (int i = 1; i < starts.length; i++) {
            int end = starts[i - 1];
            while (archive[end] != 0) {
                end++;
            }
            starts[i] = end + 1;
        }
        List<Table> tables = tables(archive, data, starts);
        if (tables.isEmpty()) {
            return Optional.empty();
        }

        Table english = tables.stream().filter(t -> t.language() == ENGLISH).findFirst().orElse(tables.get(0));
        Map<String, String> wanted = new LinkedHashMap<>();
        for (int[] row : english.rows()) {
            String key = text(archive, starts, number(data, english, row[0]));
            String original = text(archive, starts, number(data, english, row[1]));
            wanted.put(key, hint(level, key, original, language, names));
        }
        Set<Integer> free = new HashSet<>();
        for (Table table : tables) {
            table.rows().forEach(row -> free.add(number(data, table, row[1])));
        }

        byte[] result = archive.clone();
        Map<String, Integer> places = write(level, result, starts, free, new ArrayList<>(new HashSet<>(wanted.values())));
        ByteBuffer out = ByteBuffer.wrap(result).order(ByteOrder.LITTLE_ENDIAN);
        for (Table table : tables) {
            for (int[] row : table.rows()) {
                String hint = wanted.get(text(archive, starts, number(data, table, row[0])));
                if (hint != null) {
                    out.putShort(table.numbers() + 2 * row[1], places.get(hint).shortValue());
                }
            }
        }
        return Optional.of(result);
    }

    /** Puts the hints in the first free places; the texts between them keep their numbers but move. */
    private static Map<String, Integer> write(String level, byte[] result, int[] starts, Set<Integer> free,
                                              List<String> hints) throws IOException {
        hints.sort(null);
        List<Integer> order = free.stream().sorted().toList();
        int first = order.get(0);
        int last = order.get(order.size() - 1);
        int room = 0;
        for (int place : order) {
            room += starts[place + 1] - starts[place];
        }
        Map<Integer, byte[]> texts = new HashMap<>();
        Map<String, Integer> places = new HashMap<>();
        for (int i = 0; i < order.size(); i++) {
            // Unused places need a text of their own, as short as possible.
            String text = i < hints.size() ? hints.get(i) : "#" + i;
            texts.put(order.get(i), text.getBytes(StandardCharsets.ISO_8859_1));
            room -= text.length() + 1;
            if (i < hints.size()) {
                places.put(text, order.get(i));
            }
        }
        if (room < 0) {
            throw new IOException("The hints of " + level + " are " + -room + " letters too long.");
        }
        // The archive cannot change size: the rest is filled in an unused text, or with spaces around a hint's last line.
        String filler = new String(texts.get(last), StandardCharsets.ISO_8859_1);
        if (order.size() > hints.size()) {
            filler += "#".repeat(room);
        } else {
            if (!filler.contains("@c") && room >= 2) {
                filler = "@c" + filler;
                room -= 2;
            }
            int line = filler.lastIndexOf("@c") + 2;
            filler = line < 2 ? filler + " ".repeat(room)
                    : filler.substring(0, line) + " ".repeat(room / 2) + filler.substring(line) + " ".repeat(room - room / 2);
        }
        texts.put(last, filler.getBytes(StandardCharsets.ISO_8859_1));

        byte[] old = result.clone();
        int at = starts[first];
        for (int i = first; i <= last; i++) {
            byte[] text = texts.get(i);
            int from = text == null ? starts[i] : 0;
            int length = text == null ? starts[i + 1] - starts[i] - 1 : text.length;
            System.arraycopy(text == null ? old : text, from, result, at, length);
            result[at + length] = 0;
            at += length + 1;
        }
        return places;
    }

    static String hint(String level, String key, String original, String language, Map<Move, String> names)
            throws IOException {
        boolean spanish = TextLanguage.SPANISH.equals(language);
        Properties own = spanish ? Own.SPANISH : Own.ENGLISH;
        String hint = own.getProperty(level + "." + key, own.getProperty(key));
        if (hint == null && spanish) {
            return original;
        }
        if (hint == null) {
            hint = original;
            hint = CODE.matcher(hint).replaceAll(m -> token(CODES.get(m.group(1))));
            hint = WORD.matcher(hint).replaceAll(m -> m.group(1) + m.group(2) + token(WORDS.get(m.group(3))));
        }
        String text = new String(Subtitles.encodeText(TOKEN.matcher(hint).replaceAll("\0$1\0")),
                StandardCharsets.ISO_8859_1);
        Matcher tokens = Pattern.compile("\0(\\w+)\0").matcher(text);
        StringBuilder out = new StringBuilder();
        while (tokens.find()) {
            Move move = Move.valueOf(tokens.group(1).toUpperCase(Locale.ROOT));
            String name = names.get(move);
            if (name == null) {
                name = new String(Subtitles.encodeText(word(move, language)), StandardCharsets.ISO_8859_1);
            }
            tokens.appendReplacement(out, Matcher.quoteReplacement(name));
        }
        return tokens.appendTail(out).toString();
    }

    private static String token(Move move) {
        return "{" + move.name().toLowerCase(Locale.ROOT) + "}";
    }

    /** What the game's own controls page calls it. */
    private static String word(Move move, String language) {
        boolean spanish = TextLanguage.SPANISH.equals(language);
        return switch (move) {
            case JUMP -> spanish ? "salto" : "jump";
            case BLOODSUCK -> spanish ? "chupar sangre" : "bloodsuck";
            case GIFT -> spanish ? "usar dote oscura" : "use dark gift";
            case ACTION -> spanish ? "acción" : "action";
            case MENU -> spanish ? "menú de dotes" : "dark gift menu";
            case AUTOFACE -> spanish ? "encarar" : "autoface";
            case BLOCK -> spanish ? "bloqueo" : "block";
        };
    }

    private static final class Own {
        static final Properties SPANISH = Strings.loadFile("hints_es.properties");
        static final Properties ENGLISH = Strings.loadFile("hints_en.properties");
    }

    private static List<Table> tables(byte[] archive, ByteBuffer data, int[] starts) {
        List<Table> tables = new ArrayList<>();
        int texts = starts.length - 1;
        for (int at = starts[texts]; (at = indexOf(archive, TABLE, at, archive.length)) >= 0; at += TABLE.length) {
            if (at + 40 > archive.length || indexOf(archive, TEXTS, at + 20, at + 28) < 0) {
                continue;
            }
            int name = Short.toUnsignedInt(data.getShort(at + 16));
            int count = data.getInt(at + 36);
            int numbers = at + 40;
            if (name >= texts || count <= 0 || count > texts || !text(archive, starts, name).endsWith("_hints")) {
                continue;
            }
            int rows = indexOf(archive, ROWS, numbers + 2 * count, numbers + 2 * count + 64);
            List<int[]> found = new ArrayList<>();
            // Each row is 7, the place of its name, the place of its text, -1.
            for (int row = rows + 20; rows >= 0 && data.getShort(row) == 7 && data.getShort(row + 6) == -1; row += 8) {
                found.add(new int[] {data.getShort(row + 2), data.getShort(row + 4)});
            }
            if (!found.isEmpty()) {
                tables.add(new Table(Short.toUnsignedInt(data.getShort(at + 18)), numbers, found));
            }
        }
        return tables;
    }

    private static int number(ByteBuffer data, Table table, int place) {
        return Short.toUnsignedInt(data.getShort(table.numbers() + 2 * place));
    }

    private static String text(byte[] archive, int[] starts, int number) {
        return new String(archive, starts[number], starts[number + 1] - starts[number] - 1, StandardCharsets.ISO_8859_1);
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }

    private static int indexOf(byte[] data, byte[] wanted, int from, int to) {
        int last = Math.min(to, data.length) - wanted.length;
        for (int at = from; at <= last; at++) {
            int same = 0;
            while (same < wanted.length && data[at + same] == wanted[same]) {
                same++;
            }
            if (same == wanted.length) {
                return at;
            }
        }
        return -1;
    }
}
