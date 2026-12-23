package dev.cek32.bo2launcher;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

/**
 * Applies the "Faster Sucking" preset of Blood Omen 2 Retuner by suloku. The patch lists every
 * value with its original, so it needs no backup and an interrupted change can simply be repeated.
 */
public final class Retuner {

    private record Value(long offset, byte[] original, byte[] changed) {}

    private record Archive(Path file, long size, List<Value> values) {}

    private enum State { ORIGINAL, CHANGED, MIXED, UNKNOWN }

    private final Path patch;
    private final Path data;

    public Retuner(Path launcherDir, Path gameDir) {
        this.patch = launcherDir.resolve("retuner").resolve("faster-sucking.patch");
        this.data = gameDir.resolve("DATA");
    }

    /** False when any value is neither the original nor ours: another mod or game version. */
    public boolean isSupported() throws IOException {
        return state() != State.UNKNOWN;
    }

    public boolean isEnabled() throws IOException {
        return state() == State.CHANGED;
    }

    public void setEnabled(boolean enabled) throws IOException {
        State state = state();
        if (state == State.UNKNOWN) {
            throw new IOException("Faster blood drinking does not support these game files.");
        }
        if (state == (enabled ? State.CHANGED : State.ORIGINAL)) {
            return;
        }
        for (Archive archive : archives()) {
            try (RandomAccessFile file = new RandomAccessFile(archive.file().toFile(), "rw")) {
                for (Value value : archive.values()) {
                    file.seek(value.offset());
                    file.write(enabled ? value.changed() : value.original());
                }
            }
        }
    }

    private State state() throws IOException {
        if (!Files.isRegularFile(patch)) {
            return State.UNKNOWN;
        }
        boolean original = false;
        boolean changed = false;
        for (Archive archive : archives()) {
            if (!Files.isRegularFile(archive.file()) || Files.size(archive.file()) != archive.size()) {
                return State.UNKNOWN;
            }
            try (RandomAccessFile file = new RandomAccessFile(archive.file().toFile(), "r")) {
                for (Value value : archive.values()) {
                    byte[] current = new byte[value.original().length];
                    file.seek(value.offset());
                    file.readFully(current);
                    if (Arrays.equals(current, value.original())) {
                        original = true;
                    } else if (Arrays.equals(current, value.changed())) {
                        changed = true;
                    } else {
                        return State.UNKNOWN;
                    }
                }
            }
        }
        return original && changed ? State.MIXED : changed ? State.CHANGED : State.ORIGINAL;
    }

    /** Lines are "file name size", then "value offset original changed" in hex. */
    private List<Archive> archives() throws IOException {
        List<Archive> archives = new ArrayList<>();
        for (String line : Files.readAllLines(patch)) {
            String[] fields = line.strip().split(" ");
            if (fields[0].equals("file")) {
                archives.add(new Archive(data.resolve(fields[1]), Long.parseLong(fields[2]), new ArrayList<>()));
            } else if (fields[0].equals("value")) {
                archives.get(archives.size() - 1).values().add(new Value(Long.parseLong(fields[1], 16),
                        HexFormat.of().parseHex(fields[2]), HexFormat.of().parseHex(fields[3])));
            }
        }
        return archives;
    }
}
