package dev.cek32.bo2launcher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Experimental texture replacement: a {@code d3d9.dll} that Re-vamped loads, and the folder of
 * textures it draws instead of the game's. Only adds files, and only removes its own.
 */
final class Textures {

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

    /** False without textures in the launcher, or if another program's d3d9.dll is in the game folder. */
    boolean isSupported() throws IOException {
        Path installed = game.resolve("d3d9.dll");
        return Files.isRegularFile(bundled.resolve("d3d9.dll")) && (!Files.exists(installed) || isOurs(installed));
    }

    boolean isEnabled() throws IOException {
        return isSupported() && Files.exists(game.resolve("d3d9.dll"));
    }

    void setEnabled(boolean enabled) throws IOException {
        if (!isSupported() || !enabled && !isEnabled()) {
            return;
        }
        Path folder = game.resolve(FOLDER);
        if (enabled) {
            // The textures stay in the launcher's folder; the game only gets a note of where that is.
            Files.createDirectories(folder);
            Files.writeString(folder.resolve(SOURCE), bundled.resolve(FOLDER).toAbsolutePath().toString());
            if (!isEnabled() || Files.mismatch(bundled.resolve("d3d9.dll"), game.resolve("d3d9.dll")) >= 0) {
                Files.copy(bundled.resolve("d3d9.dll"), game.resolve("d3d9.dll"), StandardCopyOption.REPLACE_EXISTING);
            }
            return;
        }
        Files.delete(game.resolve("d3d9.dll"));
        for (String name : names(folder)) {
            if (name.endsWith(".dds") || name.equals(SOURCE) || name.equals(LOG)) {
                Files.delete(folder.resolve(name));
            }
        }
        if (Files.isDirectory(folder) && isEmpty(folder)) {
            Files.delete(folder);
        }
    }

    /** Any version of our DLL has the name of its folder inside. */
    private static boolean isOurs(Path dll) throws IOException {
        return Files.readString(dll, StandardCharsets.ISO_8859_1).contains(FOLDER);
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
