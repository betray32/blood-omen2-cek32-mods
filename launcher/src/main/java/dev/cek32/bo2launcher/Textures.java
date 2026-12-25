package dev.cek32.bo2launcher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Experimental texture replacement: a {@code d3d9.dll} that Re-vamped loads, and the folder of
 * textures it draws instead of the game's. Only adds files, and only removes its own.
 */
final class Textures {

    /** Each one is a folder of images and has its own switch. */
    enum Part {
        TEXTURES("cek32-textures"), LETTERS("cek32-letters");

        private final String folder;

        Part(String folder) {
            this.folder = folder;
        }
    }

    private static final String DLL = "d3d9.dll";
    private static final String FOLDER = "cek32-textures";
    private static final String SOURCE = "source.txt";
    /** Written by the DLL when present, to find out what the game loads. */
    private static final String LOG = "log.txt";

    private final Path bundled;
    private final Path game;

    Textures(Path launcherDir, Path gameDir) {
        this.bundled = launcherDir.resolve("textures");
        this.game = gameDir;
    }

    /** What can be switched on: nothing if another program's d3d9.dll is in the game folder. */
    Set<Part> available() throws IOException {
        Set<Part> parts = EnumSet.noneOf(Part.class);
        Path installed = game.resolve(DLL);
        if (Files.isRegularFile(bundled.resolve(DLL)) && (!Files.exists(installed) || isOurs())) {
            for (Part part : Part.values()) {
                if (Files.isDirectory(bundled.resolve(part.folder))) {
                    parts.add(part);
                }
            }
        }
        return parts;
    }

    Set<Part> enabled() throws IOException {
        Set<Part> parts = available();
        Path source = game.resolve(FOLDER).resolve(SOURCE);
        if (!Files.exists(game.resolve(DLL)) || !Files.isRegularFile(source)) {
            return EnumSet.noneOf(Part.class);
        }
        String folders = Files.readString(source);
        parts.removeIf(part -> !folders.contains(part.folder));
        return parts;
    }

    /** Leaves exactly these parts on. */
    void enable(Set<Part> wanted) throws IOException {
        Path installed = game.resolve(DLL);
        Set<Part> parts = available();
        parts.retainAll(wanted);
        Path folder = game.resolve(FOLDER);
        if (!parts.isEmpty()) {
            // The images stay in the launcher's folder; the game only gets a note of where that is.
            Files.createDirectories(folder);
            Files.write(folder.resolve(SOURCE), parts.stream()
                    .map(part -> bundled.resolve(part.folder).toAbsolutePath().toString()).toList());
            if (!Files.exists(installed) || Files.mismatch(bundled.resolve(DLL), installed) >= 0) {
                Files.copy(bundled.resolve(DLL), installed, StandardCopyOption.REPLACE_EXISTING);
            }
            return;
        }
        if (!Files.exists(installed) || !isOurs()) {
            return;
        }
        Files.delete(installed);
        for (String name : names(folder)) {
            if (name.endsWith(".dds") || name.equals(SOURCE) || name.equals(LOG)) {
                Files.delete(folder.resolve(name));
            }
        }
        if (Files.isDirectory(folder) && isEmpty(folder)) {
            Files.delete(folder);
        }
    }

    /** Our DLL has the name of its folder inside; one version did not, but the note beside it gives it away. */
    private boolean isOurs() throws IOException {
        return Files.readString(game.resolve(DLL), StandardCharsets.ISO_8859_1).contains(FOLDER)
                || Files.isRegularFile(game.resolve(FOLDER).resolve(SOURCE));
    }

    private static Set<String> names(Path folder) throws IOException {
        if (!Files.isDirectory(folder)) {
            return Set.of();
        }
        try (Stream<Path> found = Files.list(folder)) {
            return found.map(path -> path.getFileName().toString()).collect(Collectors.toSet());
        }
    }

    private static boolean isEmpty(Path folder) throws IOException {
        try (Stream<Path> found = Files.list(folder)) {
            return found.findAny().isEmpty();
        }
    }
}
