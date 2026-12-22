package dev.cek32.bo2launcher;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads and writes the video mode Blood Omen 2 keeps in the Windows registry. */
public final class RegistryVideoSettings {

    public static final String ROOT = "HKCU\\Software\\Crystal Dynamics\\Blood Omen 2";

    private final CommandRunner runner;
    private final String root;

    public RegistryVideoSettings(CommandRunner runner) {
        this(runner, ROOT);
    }

    RegistryVideoSettings(CommandRunner runner, String root) {
        this.runner = runner;
        this.root = root;
    }

    public Optional<Resolution> read() throws IOException {
        String key = settingsKey();
        Optional<Integer> width = readDword(key, "ScreenWidth");
        Optional<Integer> height = readDword(key, "ScreenHeight");
        return width.flatMap(w -> height.map(h -> new Resolution(w, h)));
    }

    public void write(DisplayMode mode) throws IOException {
        String key = settingsKey();
        writeDword(key, "ModeID", mode.index());
        writeDword(key, "ScreenWidth", mode.width());
        writeDword(key, "ScreenHeight", mode.height());
        writeDword(key, "RefreshRate", mode.refreshRate());
        writeDword(key, "ScreenDepth", mode.format());
    }

    /** Shows the extra options of the original setup dialog (documented on PCGamingWiki). */
    public void enableExtendedDialog() throws IOException {
        writeDword(settingsKey(), "ExtendedDialog", 1);
    }

    /** Exports the original values once; later runs never overwrite that copy. */
    public void backupOnce(Path file) throws IOException {
        if (Files.exists(file) || runner.run(List.of("reg", "query", root)).exitCode() != 0) {
            return;
        }
        Files.createDirectories(file.toAbsolutePath().getParent());
        check(runner.run(List.of("reg", "export", root, file.toString(), "/y")));
    }

    /** The key that already holds ScreenWidth: the root, or a subkey of it. */
    String settingsKey() throws IOException {
        CommandRunner.Result result = runner.run(List.of("reg", "query", root, "/s"));
        String current = null;
        for (String line : result.output().split("\\R")) {
            if (line.startsWith("HKEY_")) {
                current = line.strip();
            } else if (current != null && line.strip().startsWith("ScreenWidth")) {
                return current;
            }
        }
        return root;
    }

    private Optional<Integer> readDword(String key, String name) throws IOException {
        CommandRunner.Result result = runner.run(List.of("reg", "query", key, "/v", name));
        Matcher matcher = Pattern.compile(name + "\\s+REG_DWORD\\s+0x([0-9a-fA-F]+)")
                .matcher(result.output());
        return matcher.find()
                ? Optional.of(Integer.parseUnsignedInt(matcher.group(1), 16))
                : Optional.empty();
    }

    private void writeDword(String key, String name, int value) throws IOException {
        check(runner.run(List.of("reg", "add", key, "/v", name,
                "/t", "REG_DWORD", "/d", Integer.toString(value), "/f")));
    }

    private static void check(CommandRunner.Result result) throws IOException {
        if (result.exitCode() != 0) {
            throw new IOException("reg.exe failed: " + result.output().strip());
        }
    }
}
