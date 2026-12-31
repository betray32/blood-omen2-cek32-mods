package dev.cek32.bo2launcher;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Dated copies of the folder where the game keeps its saves. */
final class SaveBackup {

    static final int KEPT = 20;
    private static final DateTimeFormatter NAME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH.mm.ss.SSS");
    private static final DateTimeFormatter EXPORT_NAME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH.mm.ss");
    /** Anything else in the folder is not a copy: an unfinished one, or something of the player's. */
    private static final Pattern COPY = Pattern.compile("\\d{4}-\\d\\d-\\d\\d \\d\\d\\.\\d\\d\\.\\d\\d\\.\\d{3}");
    private static final String PARTIAL = "partial";

    private final Path saves;
    private final Path copies;

    /** @param saves "Blood Omen 2" in the player's documents, where bo2.exe writes */
    SaveBackup(Path saves, Path copies) {
        this.saves = saves;
        this.copies = copies;
    }

    /** Newest first. */
    List<Path> list() throws IOException {
        if (!Files.isDirectory(copies)) {
            return List.of();
        }
        try (Stream<Path> found = Files.list(copies)) {
            return found.filter(copy -> Files.isDirectory(copy) && COPY.matcher(copy.getFileName().toString()).matches())
                    .sorted(Comparator.reverseOrder()).toList();
        }
    }

    /** When a copy was made, to the second: two alike could not be told apart in a list. */
    static String label(Path copy) {
        return copy.getFileName().toString().substring(0, 19).replace('.', ':');
    }

    /** Copies the saves, unless there are none or the newest copy already has them. */
    void backup() throws IOException {
        if (copySaves()) {
            List<Path> all = list();
            for (Path old : all.subList(Math.min(KEPT, all.size()), all.size())) {
                delete(old);
            }
        }
    }

    boolean hasSaves() throws IOException {
        return !files(saves).isEmpty();
    }

    /** Copies the current saves to a new dated folder inside the one given, and returns it. */
    Path export(Path folder) throws IOException {
        List<Path> files = files(saves);
        Path target = folder.resolve("Blood Omen 2 saves " + LocalDateTime.now().format(EXPORT_NAME));
        if (target.toAbsolutePath().startsWith(saves.toAbsolutePath())) {
            // The game reads that folder.
            throw new IOException(Strings.get("saves.export.inside"));
        }
        copy(saves, files, target);
        return target;
    }

    /** Puts a copy back. What is there now is copied first, so this can be undone too. */
    void restore(Path copy) throws IOException {
        copySaves();
        List<Path> wanted = files(copy);
        copy(copy, wanted, saves);
        for (Path file : files(saves)) {
            if (!wanted.contains(file)) {
                Files.delete(saves.resolve(file));
            }
        }
    }

    private boolean copySaves() throws IOException {
        List<Path> files = files(saves);
        List<Path> all = list();
        if (files.isEmpty() || !all.isEmpty() && same(files, all.get(0))) {
            return false;
        }
        // Renamed only once complete, so an interrupted copy is never offered.
        Path partial = copies.resolve(PARTIAL);
        delete(partial);
        copy(saves, files, partial);
        Files.move(partial, copies.resolve(LocalDateTime.now().format(NAME)));
        return true;
    }

    private boolean same(List<Path> files, Path copy) throws IOException {
        if (!files.equals(files(copy))) {
            return false;
        }
        for (Path file : files) {
            if (Files.mismatch(saves.resolve(file), copy.resolve(file)) >= 0) {
                return false;
            }
        }
        return true;
    }

    private static void copy(Path from, List<Path> files, Path to) throws IOException {
        for (Path file : files) {
            Path target = to.resolve(file);
            Files.createDirectories(target.getParent());
            Files.copy(from.resolve(file), target, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.COPY_ATTRIBUTES);
        }
    }

    /** Every file below a folder, relative to it. */
    private static List<Path> files(Path folder) throws IOException {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> found = Files.walk(folder)) {
            return found.filter(Files::isRegularFile).map(folder::relativize).sorted().toList();
        }
    }

    private static void delete(Path folder) throws IOException {
        if (!Files.exists(folder)) {
            return;
        }
        try (Stream<Path> found = Files.walk(folder)) {
            for (Path path : found.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }
}
