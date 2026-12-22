package dev.cek32.bo2launcher;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

/**
 * Applies text packs on top of the game and restores the originals.
 * A pack is {@code languages/<code>/DATA/...}, mirroring the game folder.
 */
public final class LanguagePacks {

    public static final String ORIGINAL = "en";

    private final Path packsDir;
    private final Path gameDir;
    private final Path backupDir;
    private final Path manifest;

    public LanguagePacks(Path packsDir, Path gameDir, Path stateDir) {
        this.packsDir = packsDir;
        this.gameDir = gameDir;
        this.backupDir = stateDir.resolve("originals");
        this.manifest = stateDir.resolve("installed.properties");
    }

    public boolean isAvailable(String code) throws IOException {
        return ORIGINAL.equals(code) || !packFiles(code).isEmpty();
    }

    /**
     * Restores the originals and then copies the selected pack.
     *
     * @return files that someone else changed after we installed them, and were left alone
     */
    public List<String> apply(String code) throws IOException {
        if (!isAvailable(code)) {
            throw new IOException("No hay paquete de idioma para: " + code);
        }
        List<String> skipped = restore();
        if (ORIGINAL.equals(code)) {
            return skipped;
        }
        Path pack = packsDir.resolve(code);
        Properties installed = new Properties();
        try {
            for (Path source : packFiles(code)) {
                Path relative = pack.relativize(source);
                Path target = gameDir.resolve(relative);
                if (!Files.isRegularFile(target)) {
                    throw new IOException("El juego no tiene el archivo " + relative);
                }
                Path backup = backupDir.resolve(relative);
                Files.createDirectories(backup.getParent());
                Files.copy(target, backup, StandardCopyOption.REPLACE_EXISTING);
                // Record before overwriting, so an interrupted copy can still be undone.
                installed.setProperty(relative.toString(), sha256(source) + " " + sha256(backup));
                save(installed);
                Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            restore();
            throw e;
        }
        return skipped;
    }

    private List<String> restore() throws IOException {
        List<String> skipped = new ArrayList<>();
        if (!Files.exists(manifest)) {
            return skipped;
        }
        Properties installed = new Properties();
        try (Reader reader = Files.newBufferedReader(manifest, StandardCharsets.UTF_8)) {
            installed.load(reader);
        }
        for (String relative : installed.stringPropertyNames()) {
            String[] hashes = installed.getProperty(relative).split(" ");
            Path target = gameDir.resolve(relative);
            String current = Files.exists(target) ? sha256(target) : "";
            if (current.equals(hashes[0])) {
                Files.copy(backupDir.resolve(relative), target, StandardCopyOption.REPLACE_EXISTING);
            } else if (!current.equals(hashes[1])) {
                skipped.add(relative); // e.g. a Steam update or another mod
            }
        }
        Files.delete(manifest);
        return skipped;
    }

    private List<Path> packFiles(String code) throws IOException {
        Path pack = packsDir.resolve(code);
        if (!Files.isDirectory(pack)) {
            return List.of();
        }
        try (Stream<Path> files = Files.walk(pack)) {
            return files.filter(Files::isRegularFile).sorted().toList();
        }
    }

    private void save(Properties installed) throws IOException {
        Files.createDirectories(manifest.getParent());
        try (Writer writer = Files.newBufferedWriter(manifest, StandardCharsets.UTF_8)) {
            installed.store(writer, "archivo=hashInstalado hashOriginal");
        }
    }

    private static String sha256(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[64 * 1024];
            for (int read; (read = in.read(buffer)) > 0; ) {
                digest.update(buffer, 0, read);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
