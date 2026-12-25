package dev.cek32.bo2launcher;

import java.io.IOException;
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
        Path ours = bundled.resolve("d3d9.dll");
        return Files.isRegularFile(ours)
                && (!Files.exists(game.resolve("d3d9.dll")) || Files.mismatch(ours, game.resolve("d3d9.dll")) < 0);
    }

    boolean isEnabled() throws IOException {
        return isSupported() && Files.exists(game.resolve("d3d9.dll"));
    }

    void setEnabled(boolean enabled) throws IOException {
        if (!isSupported() || !enabled && !isEnabled()) {
            return;
        }
        Path folder = game.resolve(FOLDER);
        Set<String> wanted = enabled ? names(bundled.resolve(FOLDER)) : Set.of();
        if (!enabled) {
            Files.delete(game.resolve("d3d9.dll"));
        }
        // The folder is ours, so whatever an earlier set of textures left in it goes too.
        for (String name : names(folder)) {
            if (!wanted.contains(name) && (name.endsWith(".dds") || name.equals(LOG))) {
                Files.delete(folder.resolve(name));
            }
        }
        if (!enabled) {
            if (Files.isDirectory(folder) && isEmpty(folder)) {
                Files.delete(folder);
            }
            return;
        }
        Files.createDirectories(folder);
        for (String name : wanted) {
            Path from = bundled.resolve(FOLDER).resolve(name);
            Path to = folder.resolve(name);
            if (!Files.exists(to) || Files.size(from) != Files.size(to)
                    || !Files.getLastModifiedTime(from).equals(Files.getLastModifiedTime(to))) {
                Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
            }
        }
        if (!isEnabled()) {
            Files.copy(bundled.resolve("d3d9.dll"), game.resolve("d3d9.dll"));
        }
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
